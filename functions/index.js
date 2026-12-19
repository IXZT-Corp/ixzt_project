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

  // 6. Clean up personal SAVED/AI_SPACE rooms owned by this user, remove user from shared rooms,
  //    and delete messages authored by the user in shared rooms.
  const chatsSnap = await db.collection("chats").where("memberUids", "array-contains", uid).get();
  for (const doc of chatsSnap.docs) {
    const data = doc.data() || {};
    const isPersonal = (data.chatType === "SAVED" || data.chatType === "AI_SPACE") && data.ownerId === uid;
    if (isPersonal) {
      await db.recursiveDelete(doc.ref);
    } else {
      await doc.ref.update({
        memberUids: FieldValue.arrayRemove(uid),
        adminUids: FieldValue.arrayRemove(uid),
        moderatorUids: FieldValue.arrayRemove(uid),
        updatedAt: FieldValue.serverTimestamp(),
      }).catch(() => {});
      const ownMsgs = await doc.ref.collection("messages").where("authorUid", "==", uid).get();
      for (const m of ownMsgs.docs) {
        await m.ref.delete();
      }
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

// ---------------------------------------------------------------------------
// IXZT-SEC-006: View Once Atomic Access
//
// Callable function yang dipanggil Android saat user membuka pesan view-once.
// Menggunakan Firestore transaction untuk menjamin atomicitas:
//   - Hanya pesan dengan viewOnce == true yang layak
//   - Hanya ketika viewOnceOpened belum true
//   - Hanya ketika uid pemanggil belum ada di viewedByUids
//
// Transaction secara atomic menyetel viewOnceOpened = true, menambahkan uid
// ke viewedByUids, dan menghapus mediaDataBase64. Pesaing konkurensi: hanya
// pemanggilan pertama yang berhasil; siswa mendapatkan granted:false.
// ---------------------------------------------------------------------------
exports.grantViewOnceAccess = functions.https.onCall(async (request) => {
  const uid = request.auth && request.auth.uid;
  if (!uid) {
    return { error: "unauthenticated", message: "Harus terautentikasi." };
  }
  const data = request.data || {};
  const chatId = data.chatId;
  const messageId = data.messageId;
  if (!chatId || !messageId) {
    return { error: "invalid-argument", message: "chatId dan messageId diperlukan." };
  }

  const db = getNamedDb();
  const messageRef = db
    .collection("chats")
    .doc(chatId)
    .collection("messages")
    .doc(messageId);

  try {
    await db.runTransaction(async (tx) => {
      const snap = await tx.get(messageRef);
      if (!snap.exists) {
        throw new Error("Pesan tidak ditemukan: " + messageId);
      }
      const msg = snap.data() || {};
      if (msg.viewOnce !== true) {
        throw new Error("Pesan bukan view-once.");
      }
      if (msg.viewOnceOpened === true) {
        throw new Error("Pesan sudah dibuka (viewOnceOpened sudah true).");
      }
      if (Array.isArray(msg.viewedByUids) && msg.viewedByUids.includes(uid)) {
        throw new Error("UID sudah tercatat sebagai sudah dilihat.");
      }
      tx.update(messageRef, {
        viewOnceOpened: true,
        viewedByUids: admin.firestore.FieldValue.arrayUnion(uid),
        mediaDataBase64: "",
        updatedAt: admin.firestore.FieldValue.serverTimestamp(),
      });
    });
    return { granted: true };
  } catch (err) {
    const msg = String(err.message || err || "").toLowerCase();
    const deniedKeywords = ["sudah dibuka", "tidak ditemukan", "bukan view-once", "sudah tercatat", "transaction.aborted"];
    if (deniedKeywords.some((k) => msg.includes(k))) {
      return { granted: false, reason: err.message || "Pesan sudah dibuka oleh sesi lain." };
    }
    throw err;
  }
});

// ---------------------------------------------------------------------------
// IXZT-SEC-005: Atomic username reservation (server-side validation)
// Callable function: client calls it to atomically claim a username,
// releasing the old username lock and updating profile/public_directory.
// The transaction guarantees uniqueness: only one user can claim a given
// username; if the lock already exists and belongs to another uid,
// the function returns granted:false.
// ---------------------------------------------------------------------------
exports.claimUsername = functions.https.onCall(async (request) => {
  const uid = request.auth && request.auth.uid;
  if (!uid) {
    return { error: "unauthenticated", message: "Harus terautentikasi." };
  }
  const data = request.data || {};
  const newUsername = data.newUsername;
  const previousUsername = data.previousUsername || "";
  const otherFields = data.otherFields || {};

  if (!newUsername || typeof newUsername !== "string") {
    return { error: "invalid-argument", message: "newUsername diperlukan." };
  }

  const db = getNamedDb();

  // Validate newUsername format: 3-24 chars of [a-z0-9._]
  if (!/^[a-z0-9._]{3,24}$/.test(newUsername)) {
    return { error: "invalid-argument", message: "Username harus 3-24 karakter (huruf kecil, angka, titik, underscore)." };
  }

  try {
    await db.runTransaction(async (tx) => {
      const newLockRef = db.collection("usernames").doc(newUsername);
      const newLockSnap = await tx.get(newLockRef);
      if (newLockSnap.exists()) {
        const ownerUid = newLockSnap.data().uid;
        if (ownerUid !== uid) {
          throw new Error("Username sudah dipakai oleh pengguna lain.");
        }
      }

      // Release old username lock if it belongs to this uid
      if (previousUsername && previousUsername !== newUsername && /^[a-z0-9._]{3,24}$/.test(previousUsername)) {
        const oldLockRef = db.collection("usernames").doc(previousUsername);
        const oldSnap = await tx.get(oldLockRef);
        if (oldSnap.exists() && oldSnap.data().uid === uid) {
          await tx.delete(oldLockRef);
        }
      }

      // Claim new username lock if not already present
      if (!newLockSnap.exists()) {
        await tx.set(newLockRef, {
          uid,
          createdAt: admin.firestore.FieldValue.serverTimestamp(),
        });
      }

      // Update user profile
      const userUpdates = { username: newUsername, updatedAt: admin.firestore.FieldValue.serverTimestamp() };
      for (const [k, v] of Object.entries(otherFields)) {
        userUpdates[k] = v;
      }
      await tx.update(db.collection("users").doc(uid), userUpdates);

      // Update public_directory (only publicKeys)
      const publicKeys = new Set(["displayName", "username", "bio", "avatarEmoji", "avatarPhotoBase64", "bannerPhotoBase64", "xztId", "directChatPermission", "developerModeActive"]);
      const publicUpdates = {};
      for (const [k, v] of Object.entries(userUpdates)) {
        if (publicKeys.has(k)) publicUpdates[k] = v;
      }
      if (Object.keys(publicUpdates).length > 0) {
        publicUpdates.updatedAt = admin.firestore.FieldValue.serverTimestamp();
        await tx.update(db.collection("public_directory").doc(uid), publicUpdates);
      }
    });
    return { granted: true };
  } catch (err) {
    const msg = String(err.message || err || "");
    if (msg.includes("sudah dipakai")) {
      return { granted: false, reason: "Username sudah dipakai oleh pengguna lain." };
    }
    throw err;
  }
});
