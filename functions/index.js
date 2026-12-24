const functions = require("firebase-functions/v1");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-ixzt-ed82b6d6-d029-425b-a64c-785477b25ada";
const OWNER_EMAIL = "xaztanvardigo@gmail.com";
const OFFICIAL_COMMUNITY_IDS = ["ixzt_komunitas_official", "ixzt_official_channel"];

function getNamedDb() {
  return getFirestore(admin.app(), DATABASE_ID);
}

/**
 * Triggered when a new Firebase Auth account is created.
 * 1. Permanently grants Owner / Developer privileges when verified email == xaztanvardigo@gmail.com.
 * 2. Ensures new users are automatically added to official iXZT community rooms if they exist.
 */
exports.handleOwnerPrivilege = functions.auth.user().onCreate(async (user) => {
  const db = getNamedDb();
  const uid = user.uid;
  const email = (user.email || "").trim().toLowerCase();
  const isOwner = email === OWNER_EMAIL && user.emailVerified === true;
  const now = FieldValue.serverTimestamp();

  if (isOwner) {
    await db.collection("users").doc(uid).set(
      {
        userId: uid,
        email,
        role: "permanent_developer",
        developer: true,
        developerModeActive: true,
        verified: true,
        verifiedBadgeType: "BLUE",
        vipGranted: true,
        updatedAt: now,
      },
      { merge: true }
    );

    await db.collection("public_directory").doc(uid).set(
      {
        userId: uid,
        developer: true,
        developerModeActive: true,
        verified: true,
        verifiedBadgeType: "BLUE",
        vipGranted: true,
        updatedAt: now,
      },
      { merge: true }
    );
  }

  for (const roomId of OFFICIAL_COMMUNITY_IDS) {
    const roomRef = db.collection("chats").doc(roomId);
    const snap = await roomRef.get();
    if (snap.exists) {
      await roomRef.update({
        memberUids: FieldValue.arrayUnion(uid),
        updatedAt: now,
      });
    }
  }
});

/**
 * Triggered when a Firebase Auth user account is deleted.
 * Performs full cascade deletion across Firestore subcollections, collections,
 * atomic username reservations, chat memberships, and Storage media prefixes.
 */
exports.cascadeDeleteUserData = functions.auth.user().onDelete(async (user) => {
  const db = getNamedDb();
  const uid = user.uid;

  // 1. Delete user subcollections and primary private/public docs
  const userRef = db.collection("users").doc(uid);
  await db.recursiveDelete(userRef);
  await db.collection("public_directory").doc(uid).delete().catch(() => {});

  // 2. Release atomic @username locks owned by this user
  const usernamesSnap = await db.collection("usernames").where("uid", "==", uid).get();
  const batchDelete = async (docs) => {
    for (let i = 0; i < docs.length; i += 400) {
      const batch = db.batch();
      docs.slice(i, i + 400).forEach((d) => batch.delete(d.ref));
      await batch.commit();
    }
  };
  await batchDelete(usernamesSnap.docs);

  // 3. Delete active/inactive stories authored by user
  const storiesSnap = await db.collection("stories").where("authorUid", "==", uid).get();
  await batchDelete(storiesSnap.docs);

  // 4. Delete incoming/outgoing contact requests
  const reqFromSnap = await db.collection("contact_requests").where("fromUid", "==", uid).get();
  const reqToSnap = await db.collection("contact_requests").where("toUid", "==", uid).get();
  await batchDelete([...reqFromSnap.docs, ...reqToSnap.docs]);

  // 5. Delete call signaling sessions where user participated
  const callsSnap = await db.collection("calls").where("participantUids", "array-contains", uid).get();
  await batchDelete(callsSnap.docs);

  // 6. Remove user from group/channel member lists or clean up SAVED/DIRECT rooms
  const chatsSnap = await db.collection("chats").where("memberUids", "array-contains", uid).get();
  for (const doc of chatsSnap.docs) {
    const data = doc.data() || {};
    const isPersonalVault = data.chatType === "SAVED" && data.ownerId === uid;
    if (isPersonalVault) {
      await db.recursiveDelete(doc.ref);
    } else {
      await doc.ref.update({
        memberUids: FieldValue.arrayRemove(uid),
        adminUids: FieldValue.arrayRemove(uid),
        moderatorUids: FieldValue.arrayRemove(uid),
        updatedAt: FieldValue.serverTimestamp(),
      }).catch(() => {});
    }
  }

  // 7. Purge Storage media prefixes owned by user
  try {
    const bucket = admin.storage().bucket();
    await bucket.deleteFiles({ prefix: `users/${uid}/` });
    await bucket.deleteFiles({ prefix: `stories/${uid}/` });
  } catch (err) {
    console.warn("Storage cleanup skipped or bucket unavailable:", err && err.message ? err.message : "unknown");
  }

  // 8. Delete the user's bug reports (they contain uid + device metadata)
  try {
    const reports = await db.collection("bug_reports").where("uid", "==", uid).get();
    const batch = db.batch();
    reports.docs.forEach((d) => batch.delete(d.ref));
    await batch.commit();
  } catch (err) {
    console.warn("Bug report cleanup skipped:", err && err.message ? err.message : "unknown");
  }
});

// ---------------------------------------------------------------------------
// Report Bug (beta): HTTPS submit -> PENDING doc -> scheduled worker -> GitHub
// ---------------------------------------------------------------------------
const { defineSecret, defineString } = require("firebase-functions/params");
const crypto = require("crypto");

const GITHUB_TOKEN = defineSecret("GITHUB_TOKEN"); // secret, issues write scope
const GITHUB_REPO = defineString("GITHUB_REPO"); // required param, "owner/repo"
const BUG_REPORTS = "bug_reports";

const USER_RATE_MAX = 5; // per uid per window
const IP_RATE_MAX = 10; // per hashed ip per window
const RATE_WINDOW_MS = 15 * 60 * 1000;
const DEDUPE_WINDOW_MS = 24 * 60 * 60 * 1000;
const MAX_ATTEMPTS = 5;
const LEASE_MS = 5 * 60 * 1000; // claim lease while calling GitHub
// These labels must already exist in the target repo, or GitHub answers 422.
const GITHUB_LABELS = ["bug", "beta"];

function sha256Hex(value) {
  return crypto.createHash("sha256").update(value, "utf8").digest("hex");
}

function normalizeForHash(text) {
  return String(text || "").toLowerCase().replace(/\s+/g, " ").trim();
}

/**
 * Strict payload validation. Unknown keys are rejected so the schema can never
 * drift silently; over-long values are rejected rather than truncated.
 */
function validatePayload(body) {
  const bad = (field) => ({ error: "INVALID_PAYLOAD", field: field || null });
  // Trust boundary: strip control characters the client should have removed.
  const strip = (s) => s.replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, "");
  if (!body || typeof body !== "object" || Array.isArray(body)) return bad();
  const allowed = [
    "title", "description", "steps", "expected", "actual",
    "screenshotUrl", "appVersion", "deviceModel",
  ];
  if (Object.keys(body).some((k) => !allowed.includes(k))) return bad();

  const out = {};
  if (typeof body.title !== "string" || typeof body.description !== "string") return bad();
  out.title = strip(body.title).trim();
  out.description = strip(body.description).trim();
  if (out.title.length < 5 || out.title.length > 200) return bad("title");
  if (out.description.length < 10 || out.description.length > 5000) return bad("description");

  for (const key of ["steps", "expected", "actual"]) {
    const value = body[key];
    if (value === undefined || value === null) { out[key] = null; continue; }
    if (typeof value !== "string") return bad(key);
    const cleaned = strip(value);
    if (cleaned.length > 4000) return bad(key);
    out[key] = cleaned.trim() || null;
  }
  for (const key of ["appVersion", "deviceModel"]) {
    const value = body[key];
    if (value === undefined || value === null) { out[key] = null; continue; }
    if (typeof value !== "string" || value.length > 64) return bad(key);
    out[key] = value.trim().slice(0, 64) || null;
  }

  out.screenshotUrl = null;
  if (body.screenshotUrl !== undefined && body.screenshotUrl !== null) {
    if (typeof body.screenshotUrl !== "string" || body.screenshotUrl.length > 512) return bad("screenshotUrl");
    let parsed;
    try {
      parsed = new URL(body.screenshotUrl);
    } catch (e) {
      return bad("screenshotUrl");
    }
    // Only Firebase download URLs are accepted — no arbitrary URLs in issues.
    if (parsed.protocol !== "https:" || parsed.hostname !== "firebasestorage.googleapis.com") {
      return bad("screenshotUrl");
    }
    out.screenshotUrl = parsed.toString();
  }
  return { ok: out };
}

/** Count reports by a single-field equality filter (no composite index needed). */
async function recentCount(db, field, value, windowMs, now) {
  const snap = await db.collection(BUG_REPORTS).where(field, "==", value).limit(30).get();
  let count = 0;
  for (const doc of snap.docs) {
    const createdAt = doc.data().createdAt;
    if (createdAt && createdAt.toMillis() > now - windowMs) count++;
  }
  return count;
}

exports.reportBug = functions.https.onRequest(async (req, res) => {
  if (req.method !== "POST") {
    res.status(405).json({ error: "METHOD_NOT_ALLOWED" });
    return;
  }
  const authHeader = req.get("authorization") || "";
  const idToken = authHeader.startsWith("Bearer ") ? authHeader.slice(7) : "";
  if (!idToken) {
    res.status(401).json({ error: "UNAUTHENTICATED" });
    return;
  }
  let uid;
  try {
    uid = (await admin.auth().verifyIdToken(idToken)).uid;
  } catch (err) {
    // Never log the token or the underlying verification error.
    res.status(401).json({ error: "UNAUTHENTICATED" });
    return;
  }

  const checked = validatePayload(req.body);
  if (!checked.ok) {
    res.status(400).json(checked);
    return;
  }
  const payload = checked.ok;

  const db = getNamedDb();
  const now = Date.now();
  // Raw IP is never stored — only a salted hash for abuse rate limiting.
  const ipRaw = String(req.ip || "");
  const ipHash = ipRaw ? sha256Hex("ixzt-report-ip:" + ipRaw) : null;
  const dedupeHash = sha256Hex(
    normalizeForHash(payload.title) + "\n" + normalizeForHash(payload.steps || "")
  );

  try {
    const [userRecent, ipRecent, dupSnap] = await Promise.all([
      recentCount(db, "uid", uid, RATE_WINDOW_MS, now),
      ipHash ? recentCount(db, "ipHash", ipHash, RATE_WINDOW_MS, now) : Promise.resolve(0),
      db.collection(BUG_REPORTS).where("dedupeHash", "==", dedupeHash).limit(10).get(),
    ]);
    if (userRecent >= USER_RATE_MAX || ipRecent >= IP_RATE_MAX) {
      res.status(429).json({ error: "RATE_LIMITED" });
      return;
    }

    // Same normalized title+steps within 24h: return the existing report
    // instead of creating a second one (idempotent for double-taps too).
    const duplicate = dupSnap.docs.find((doc) => {
      const createdAt = doc.data().createdAt;
      return createdAt && createdAt.toMillis() > now - DEDUPE_WINDOW_MS;
    });
    if (duplicate) {
      const data = duplicate.data();
      res.status(200).json({
        reportId: duplicate.id,
        status: data.status,
        issueNumber: data.issueNumber || null,
        htmlUrl: data.htmlUrl || null,
        duplicate: true,
      });
      return;
    }

    const ref = db.collection(BUG_REPORTS).doc();
    await ref.set({
      uid,
      title: payload.title,
      description: payload.description,
      steps: payload.steps,
      expected: payload.expected,
      actual: payload.actual,
      screenshotUrl: payload.screenshotUrl,
      appVersion: payload.appVersion,
      deviceModel: payload.deviceModel,
      dedupeHash,
      ipHash,
      status: "PENDING",
      attempts: 0,
      nextAttemptAt: admin.firestore.Timestamp.fromMillis(now),
      issueNumber: null,
      htmlUrl: null,
      errorCode: null,
      createdAt: admin.firestore.FieldValue.serverTimestamp(),
      updatedAt: admin.firestore.FieldValue.serverTimestamp(),
    });
    res.status(202).json({ reportId: ref.id, status: "PENDING", duplicate: false });
  } catch (err) {
    console.error("reportBug failed:", err && err.code ? err.code : "unknown");
    res.status(500).json({ error: "INTERNAL" });
  }
});

function githubBackoffMs(attempt, githubResponse) {
  const base = Math.min(30000 * Math.pow(2, attempt), 15 * 60 * 1000);
  const reset = githubResponse.headers.get("x-ratelimit-reset"); // epoch seconds
  if (reset) {
    const untilReset = Number(reset) * 1000 - Date.now();
    if (untilReset > 0) return Math.min(Math.max(base, untilReset), 60 * 60 * 1000);
  }
  return base;
}

/**
 * Keeps arbitrary @handles in user text from notifying real GitHub users
 * through the bot's issue (zero-width space after @, renders identically).
 */
function escapeMentions(text) {
  return String(text || "").replace(/@/g, "@\u200B");
}

function buildIssueBody(data, reportId) {
  const section = (heading, text) => (text ? `### ${heading}\n\n${escapeMentions(text)}\n\n` : "");
  const meta = [
    `Metadata: iXZT ${data.appVersion || "?"}`,
    data.deviceModel || "?",
    `reportId: ${reportId}`,
  ].join(" • ");
  return [
    section("Deskripsi", data.description),
    section("Langkah Reproduksi", data.steps),
    section("Expected Result", data.expected),
    section("Actual Result", data.actual),
    data.screenshotUrl ? `Screenshot: ${data.screenshotUrl}\n\n` : "",
    `---\n\n${meta}\n`,
  ].join("");
}

async function callGitHub(token, repo, title, body) {
  return fetch(`https://api.github.com/repos/${repo}/issues`, {
    method: "POST",
    headers: {
      authorization: `Bearer ${token}`,
      accept: "application/vnd.github+json",
      "content-type": "application/json",
      "x-github-api-version": "2022-11-28",
      "user-agent": "ixzt-bug-reporter",
    },
    body: JSON.stringify({ title: escapeMentions(title), body, labels: GITHUB_LABELS }),
  });
}

/**
 * Scheduled worker: claims due PENDING reports transactionally (lease via
 * nextAttemptAt) and creates the GitHub issue. A crashed worker simply lets
 * the lease expire and the next run retries — safe to run every minute.
 *
 * shortcut: if the process dies between GitHub's 201 and the CREATED write,
 * the retry can create a duplicate issue (GitHub's issues API has no
 * idempotency key). Upgrade path: search for the `reportId:` marker with
 * GET /search/issues before creating when attempts > 0.
 */
exports.processBugReports = functions
  .runWith({ secrets: [GITHUB_TOKEN], timeoutSeconds: 120 })
  .pubsub.schedule("every 1 minutes")
  .onRun(async () => {
    const repo = GITHUB_REPO.value();
    if (!repo || !repo.includes("/")) {
      console.error("processBugReports: GITHUB_REPO param is not configured");
      return null;
    }
    const token = GITHUB_TOKEN.value();
    const db = getNamedDb();
    const now = Date.now();

    const snap = await db.collection(BUG_REPORTS).where("status", "==", "PENDING").limit(20).get();
    const due = snap.docs.filter((doc) => {
      const next = doc.data().nextAttemptAt;
      return !next || next.toMillis() <= now;
    });

    for (const doc of due.slice(0, 5)) {
      const data = doc.data();
      const attempt = data.attempts || 0;
      if (attempt >= MAX_ATTEMPTS) {
        await doc.ref.update({
          status: "FAILED",
          errorCode: "MAX_ATTEMPTS",
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
        continue;
      }

      const claimed = await db.runTransaction(async (tx) => {
        const fresh = await tx.get(doc.ref);
        const current = fresh.data();
        if (current.status !== "PENDING") return false;
        const next = current.nextAttemptAt ? current.nextAttemptAt.toMillis() : 0;
        if (next > now) return false;
        tx.update(doc.ref, {
          attempts: (current.attempts || 0) + 1,
          nextAttemptAt: admin.firestore.Timestamp.fromMillis(now + LEASE_MS),
          updatedAt: admin.firestore.FieldValue.serverTimestamp(),
        });
        return true;
      });
      if (!claimed) continue;

      // No payload content and no token in these logs.
      let outcome;
      try {
        const github = await callGitHub(token, repo, data.title, buildIssueBody(data, doc.id));
        if (github.ok) {
          const json = await github.json();
          outcome = { code: "CREATED", issueNumber: json.number, htmlUrl: json.html_url };
        } else if (github.status === 401 || github.status === 404 || github.status === 422) {
          // Permanent: bad token, bad repo, or invalid payload/labels.
          outcome = {
            code: github.status === 401 ? "GITHUB_AUTH"
              : github.status === 404 ? "GITHUB_REPO" : "GITHUB_VALIDATION",
            retryable: false,
          };
        } else if (github.status === 403 || github.status === 429) {
          outcome = { code: "GITHUB_RATE_LIMIT", retryable: true, backoffMs: githubBackoffMs(attempt + 1, github) };
        } else {
          outcome = { code: "GITHUB_SERVER", retryable: true };
        }
      } catch (err) {
        outcome = { code: "NETWORK", retryable: true };
      }

      const attemptsUsed = attempt + 1;
      const stamped = { updatedAt: admin.firestore.FieldValue.serverTimestamp() };
      if (outcome.code === "CREATED") {
        await doc.ref.update({
          ...stamped,
          status: "CREATED",
          issueNumber: outcome.issueNumber,
          htmlUrl: outcome.htmlUrl,
          errorCode: null,
          nextAttemptAt: null,
        });
      } else if (outcome.retryable && attemptsUsed < MAX_ATTEMPTS) {
        const backoff = outcome.backoffMs || Math.min(30000 * Math.pow(2, attemptsUsed), 15 * 60 * 1000);
        await doc.ref.update({
          ...stamped,
          errorCode: outcome.code,
          nextAttemptAt: admin.firestore.Timestamp.fromMillis(now + backoff),
        });
      } else {
        await doc.ref.update({ ...stamped, status: "FAILED", errorCode: outcome.code });
      }
      console.log("processBugReports", doc.id, "attempt", attemptsUsed, "->", outcome.code);
    }
    return null;
  });
