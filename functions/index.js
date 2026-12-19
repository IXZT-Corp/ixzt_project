const functions = require("firebase-functions/v1");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-ixzt-ed82b6d6-d029-425b-a64c-785477b25ada";
const OWNER_EMAIL = "xaztanvardigo@gmail.com";
const OFFICIAL_COMMUNITY_IDS = ["ixzt_komunitas_official", "ixzt_official_channel"];

// Rate limiting configuration (IXZT-SEC-008)
const RATE_LIMIT_COLLECTION = "rate_limits";
const RATE_LIMIT_WINDOW_MS = 60_000; // 1 menit window
const RATE_LIMIT_MAX_WRITES = 60; // maks 60 write per user per menit
const RATE_LIMIT_MAX_MESSAGES = 20; // maks 20 pesan per user per menit
const RATE_LIMIT_MAX_SEARCH = 30; // maks 30 pencarian per user per menit

// In-memory rate limit store (fallback for Cloud Functions; production should use Redis/Firestore)
const rateLimitStore = {};

function getWindowKey(uid, action, now) {
  const windowStart = Math.floor(now / RATE_LIMIT_WINDOW_MS) * RATE_LIMIT_WINDOW_MS;
  return `${uid}:${action}:${windowStart}`;
}

function checkRateLimit(uid, action, maxRequests) {
  const now = Date.now();
  const key = getWindowKey(uid, action, now);
  if (!rateLimitStore[key]) {
    rateLimitStore[key] = { count: 0, resetAt: now + RATE_LIMIT_WINDOW_MS };
  }
  const entry = rateLimitStore[key];
  if (now > entry.resetAt) {
    entry.count = 0;
    entry.resetAt = now + RATE_LIMIT_WINDOW_MS;
  }
  entry.count++;
  if (entry.count > maxRequests) {
    return { allowed: false, resetAt: entry.resetAt };
  }
  return { allowed: true, remaining: maxRequests - entry.count };
}

function getNamedDb() {
  return getFirestore(admin.app(), DATABASE_ID);
}

/**
 * Server-side rate limit check for callable Cloud Functions (IXZT-SEC-008).
 * Memeriksa batas frekuensi permintaan per pengguna per aksi.
 * Melempar HttpsError jika melebihi batas.
 */
function enforceRateLimit(uid, action) {
  const limits = {
    message: RATE_LIMIT_MAX_MESSAGES,
    search: RATE_LIMIT_MAX_SEARCH,
    write: RATE_LIMIT_MAX_WRITES,
  };
  const maxRequests = limits[action] ?? RATE_LIMIT_MAX_WRITES;
  const result = checkRateLimit(uid, action, maxRequests);
  if (!result.allowed) {
    const waitSeconds = Math.ceil((result.resetAt - Date.now()) / 1000);
    throw new functions.https.HttpsError(
      "resource-exhausted",
      `Terlalu banyak permintaan ${action}. Silakan coba lagi dalam ${waitSeconds} detik.`
    );
  }
  return result;
}

/**
 * Callable Cloud Function untuk rate limiting server-side (IXZT-SEC-008).
 * Klien memanggil fungsi ini sebelum melakukan tindakan yang terbatas rate.
 * Menggunakan Firestore transaction untuk atomicity di seluruh instance function.
 * Mengembalikan { allowed, remaining, resetAt } atau melempar HttpsError jika ditolak.
 */
exports.checkAndRecordRateLimit = onCall(async (request) => {
  if (!request.auth) {
    throw new functions.https.HttpsError("unauthenticated", "Pengguna harus masuk terlebih dahulu.");
  }

  const { action } = request.data || {};
  if (!action || typeof action !== "string") {
    throw new functions.https.HttpsError("invalid-argument", "Parameter 'action' wajib diisi.");
  }

  const uid = request.auth.uid;
  const db = getNamedDb();
  const now = Date.now();
  const windowStart = Math.floor(now / RATE_LIMIT_WINDOW_MS) * RATE_LIMIT_WINDOW_MS;
  const resetAt = windowStart + RATE_LIMIT_WINDOW_MS;

  const limits = {
    message: RATE_LIMIT_MAX_MESSAGES,
    search: RATE_LIMIT_MAX_SEARCH,
    write: RATE_LIMIT_MAX_WRITES,
  };
  const maxRequests = limits[action] ?? RATE_LIMIT_MAX_WRITES;

  const rateLimitRef = db.collection(RATE_LIMIT_COLLECTION).doc(uid);

  try {
    const result = await db.runTransaction(async (tx) => {
      const snap = await tx.get(rateLimitRef);
      let writeCount = 0;
      let messageCount = 0;
      let searchCount = 0;
      let docWindowStart = windowStart;
      let docResetAt = resetAt;

      if (snap.exists) {
        const data = snap.data() || {};
        // Jika window baru, reset counter
        if (data.windowStart && data.windowStart.toMillis && data.windowStart.toMillis() > windowStart - 1) {
          docWindowStart = data.windowStart.toMillis();
          docResetAt = data.resetAt ? data.resetAt.toMillis() : resetAt;
          writeCount = data.writeCount || 0;
          messageCount = data.messageCount || 0;
          searchCount = data.searchCount || 0;
        }
      }

      // Increment counter untuk action yang diminta
      if (action === "message") messageCount++;
      else if (action === "search") searchCount++;
      else writeCount++;

      // Cek limit
      const currentCount = action === "message" ? messageCount : (action === "search" ? searchCount : writeCount);
      if (currentCount > maxRequests) {
        throw new functions.https.HttpsError(
          "resource-exhausted",
          `Terlalu banyak permintaan ${action}. Silakan coba lagi dalam ${Math.ceil((docResetAt - now) / 1000)} detik.`
        );
      }

      // Tulis atau update dokumen rate limit
      if (!snap.exists) {
        tx.create(rateLimitRef, {
          uid,
          windowStart,
          resetAt,
          writeCount,
          messageCount,
          searchCount,
          createdAt: FieldValue.serverTimestamp(),
          updatedAt: FieldValue.serverTimestamp(),
        });
      } else {
        tx.update(rateLimitRef, {
          writeCount,
          messageCount,
          searchCount,
          updatedAt: FieldValue.serverTimestamp(),
        });
      }

      return { allowed: true, remaining: maxRequests - currentCount, resetAt: docResetAt };
    });

    logQuotaUsage("rate_limit_check", uid, { action, allowed: true });
    return result;
  } catch (err) {
    if (err instanceof functions.https.HttpsError) {
      logQuotaUsage("rate_limit_rejected", uid, { action, reason: err.message });
      throw err;
    }
    console.error("checkAndRecordRateLimit error:", err);
    throw new functions.https.HttpsError("internal", "Gagal memeriksa rate limit.");
  }
});

/**
 * Log usage untuk monitoring kuota Firestore (IXZT-SEC-008).
 * Dipanggil di awal setiap trigger Cloud Functions.
 */
function logQuotaUsage(eventType, uid, detail = {}) {
  const db = getNamedDb();
  const logEntry = {
    eventType,
    uid: uid || "system",
    timestamp: FieldValue.serverTimestamp(),
    ...detail,
  };
  db.collection("api_quota_logs").add(logEntry).catch(() => {});
}

/**
 * Triggered when a new Firebase Auth account is created.
 * 1. Permanently grants Owner / Developer privileges when verified email == xaztanvardigo@gmail.com.
 * 2. Ensures new users are automatically added to official iXZT community rooms if they exist.
 */
exports.handleOwnerPrivilege = functions.auth.user().onCreate(async (user) => {
  const uid = user.uid;
  logQuotaUsage("auth_user_created", uid, { email: user.email, emailVerified: user.emailVerified });
  const db = getNamedDb();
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
  const uid = user.uid;
  logQuotaUsage("auth_user_deleted", uid);
  const db = getNamedDb();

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
});
