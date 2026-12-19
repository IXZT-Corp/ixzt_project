const functions = require("firebase-functions/v1");
const admin = require("firebase-admin");
const { getFirestore, FieldValue } = require("firebase-admin/firestore");
const { onCall } = require("firebase-functions/v2/https");

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-ixzt-ed82b6d6-d029-425b-a64c-785477b25ada";
const OWNER_EMAIL = "xaztanvardigo@gmail.com";
const OFFICIAL_COMMUNITY_IDS = ["ixzt_komunitas_official", "ixzt_official_channel"];

// Rate limiting store for view-once media access (per-uid sliding window)
const VIEW_ONCE_RATE_LIMIT = {};
const VIEW_ONCE_MAX_REQUESTS = 30;
const VIEW_ONCE_WINDOW_MS = 60000; // 1 menit

const isValidId = (id) => {
  return typeof id === "string" && id.length >= 1 && id.length <= 128 && /^[a-zA-Z0-9_\-]+$/.test(id);
};

const checkRateLimit = (uid) => {
  const now = Date.now();
  const windowStart = now - VIEW_ONCE_WINDOW_MS;
  if (!VIEW_ONCE_RATE_LIMIT[uid]) {
    VIEW_ONCE_RATE_LIMIT[uid] = [];
  }
  // Hapus entri di luar window
  VIEW_ONCE_RATE_LIMIT[uid] = VIEW_ONCE_RATE_LIMIT[uid].filter((ts) => ts > windowStart);
  if (VIEW_ONCE_RATE_LIMIT[uid].length >= VIEW_ONCE_MAX_REQUESTS) {
    return false;
  }
  VIEW_ONCE_RATE_LIMIT[uid].push(now);
  return true;
};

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
});

/**
 * View Once Atomic Access (IXZT-SEC-006).
 * Server-enforced single-view access to view-once media via a Firestore transaction.
 * Only the first caller receives the media data; subsequent callers get an empty result.
 * The client never deletes mediaDataBase64 itself — the server does it atomically.
 */
exports.getViewOnceMedia = onCall(async (request) => {
  if (!request.auth) {
    throw new functions.https.HttpsError("unauthenticated", "Pengguna harus masuk terlebih dahulu.");
  }

  const { chatId, messageId } = request.data || {};
  if (!isValidId(chatId)) {
    throw new functions.https.HttpsError("invalid-argument", "chatId tidak valid.");
  }
  if (!isValidId(messageId)) {
    throw new functions.https.HttpsError("invalid-argument", "messageId tidak valid.");
  }

  const uid = request.auth.uid;

  // Rate limit per pengguna
  if (!checkRateLimit(uid)) {
    throw new functions.https.HttpsError("resource-exhausted", "Terlalu banyak permintaan akses media. Silakan coba lagi nanti.");
  }

  const db = getNamedDb();
  const msgRef = db.collection("chats").doc(chatId).collection("messages").doc(messageId);

  try {
    const result = await db.runTransaction(async (tx) => {
      const snap = await tx.get(msgRef);
      if (!snap.exists) {
        throw new functions.https.HttpsError("not-found", "Pesan tidak ditemukan.");
      }

      const data = snap.data() || {};

      if (data.viewOnce !== true) {
        throw new functions.https.HttpsError("invalid-argument", "Pesan ini bukan jenis view-once.");
      }

      const memberUids = data.memberUids || [];
      if (!memberUids.includes(uid)) {
        throw new functions.https.HttpsError("permission-denied", "Anda bukan anggota obrolan ini.");
      }

      const viewedByUids = data.viewedByUids || [];
      const alreadyViewed = viewedByUids.includes(uid);

      if (alreadyViewed) {
        return { mediaDataBase64: "", status: "already_opened", viewOnceOpened: data.viewOnceOpened || false };
      }

      const currentMedia = data.mediaDataBase64 || "";
      if (!currentMedia) {
        return { mediaDataBase64: "", status: "already_opened", viewOnceOpened: data.viewOnceOpened || false };
      }

      tx.update(msgRef, {
        mediaDataBase64: "",
        viewOnceOpened: true,
        viewedByUids: FieldValue.arrayUnion(uid),
        updatedAt: FieldValue.serverTimestamp(),
      });

      return { mediaDataBase64: currentMedia, status: "granted", viewOnceOpened: true };
    });

    return result;
  } catch (err) {
    if (err instanceof functions.https.HttpsError) {
      throw err;
    }
    console.error("getViewOnceMedia error:", err);
    throw new functions.https.HttpsError("internal", "Gagal mengakses media view-once.");
  }
});
