const functions = require("firebase-functions/v1");
const { onSchedule } = require("firebase-functions/v1/scheduler");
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
});

/**
 * ============================================================================
 * IXZT-FEAT-002: Scheduled Messages Background Scheduler
 * ============================================================================
 *
 * Cloud Scheduler triggers processDueScheduledMessages every minute (UTC).
 * It finds all scheduled_messages (collection group query) with status PENDING
 * and scheduledForEpochMs <= now, then processes each one:
 *   1. Atomically claim (PENDING -> PROCESSING) via Firestore transaction
 *   2. Send the message as a regular chat message
 *   3. Mark SENT (with sentAt) or FAILED (with retry logic)
 *
 * Idempotency: document ID + status guard prevents duplicate sends.
 * Retry: failed messages increment retryCount; if <= maxRetries, reset to PENDING.
 * UTC: all timestamps stored as epoch milliseconds.
 */

/**
 * Sends a single scheduled message as a regular chat message.
 * Validates chat membership (ownership) before sending.
 */
async function sendScheduledMessage(db, scheduledData) {
  const { userId, chatId, text } = scheduledData;

  if (!userId || !chatId || !text) {
    throw new Error("Invalid scheduled message data: missing userId, chatId, or text");
  }

  // Validate chat exists and user is a member (ownership validation)
  const chatSnap = await db.collection("chats").doc(chatId).get();
  if (!chatSnap.exists) {
    throw new Error(`Chat ${chatId} not found`);
  }
  const chatData = chatSnap.data() || {};
  const memberUids = chatData.memberUids || [];
  if (!memberUids.includes(userId)) {
    throw new Error(`User ${userId} is not a member of chat ${chatId}`);
  }

  // Get user profile for sender name
  const userSnap = await db.collection("users").doc(userId).get();
  const userData = userSnap.exists ? userSnap.data() : {};
  const senderName = userData?.displayName || userData?.username || "Pengguna";

  const now = Date.now();
  const members = [...new Set([...memberUids, userId])].slice(0, 500);
  const cleanText = text.slice(0, 4000);

  const msgRef = db.collection("chats").doc(chatId).collection("messages").doc();

  await msgRef.set({
    chatId,
    authorUid: userId,
    senderType: "USER",
    senderName,
    memberUids: members,
    messageType: "TEXT",
    text: cleanText,
    mediaTitle: "",
    mediaMimeOrExt: "",
    mediaSizeBytes: 0,
    mediaDataBase64: "",
    mediaUrl: "",
    hdOriginal: false,
    viewOnce: false,
    viewOnceOpened: false,
    viewedByUids: [userId],
    voiceDurationSec: 0,
    voiceWaveform: [],
    replyToMessageId: "",
    replyToPreview: "",
    replyToSender: "",
    edited: false,
    pinned: false,
    deletedForAll: false,
    deliveryStatus: "DELIVERED",
    readByUids: [userId],
    reactionEntries: [],
    pollOptions: [],
    pollVotes: [],
    locationLat: 0,
    locationLng: 0,
    locationAddress: "",
    liveExpiresAtEpochMs: 0,
    expiresAtEpochMs: 0,
    createdAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp()
  });

  // Update chat last message summary
  await db.collection("chats").doc(chatId).update({
    lastMessageText: cleanText.slice(0, 500),
    lastMessageSenderId: userId,
    lastMessageAt: FieldValue.serverTimestamp(),
    updatedAt: FieldValue.serverTimestamp()
  });

  return msgRef.id;
}

/**
 * Cloud Scheduler-triggered function: processes due scheduled messages.
 * Runs every minute in UTC. Uses collection group query across all users.
 */
exports.processDueScheduledMessages = onSchedule({
  schedule: "every 1 minutes",
  timeZone: "UTC",
}, async (event) => {
  const db = getNamedDb();
  const now = Date.now();
  const BATCH_SIZE = 100;

  console.log(`[IXZT-FEAT-002] Processing due scheduled messages at ${new Date(now).toISOString()}`);

  // Collection group query across all users/{uid}/scheduled_messages
  const dueSnap = await db.collectionGroup("scheduled_messages")
    .where("status", "==", "PENDING")
    .where("scheduledForEpochMs", "<=", now)
    .limit(BATCH_SIZE)
    .get();

  if (dueSnap.empty) {
    console.log("[IXZT-FEAT-002] No due scheduled messages found.");
    return { processed: 0, sent: 0, failed: 0 };
  }

  let sent = 0;
  let failed = 0;
  let retried = 0;

  for (const doc of dueSnap.docs) {
    const data = doc.data() || {};
    const userId = data.userId;
    const scheduledId = doc.id;

    if (!userId || !scheduledId) {
      console.warn(`[IXZT-FEAT-002] Skipping doc ${doc.id}: missing userId`);
      continue;
    }

    try {
      // Step 1: Atomically claim PENDING -> PROCESSING (idempotency guard)
      let claimed = false;
      await db.runTransaction(async (tx) => {
        const snap = await tx.get(doc.ref);
        if (!snap.exists) return;
        const currentStatus = snap.data().status;
        if (currentStatus !== "PENDING") return; // Already claimed by another worker
        tx.update(doc.ref, {
          status: "PROCESSING",
          updatedAt: FieldValue.serverTimestamp()
        });
        claimed = true;
      });

      if (!claimed) {
        console.log(`[IXZT-FEAT-002] Message ${scheduledId} already claimed, skipping.`);
        continue;
      }

      // Step 2: Send the message
      await sendScheduledMessage(db, data);

      // Step 3: Mark SENT
      await doc.ref.update({
        status: "SENT",
        sentAt: FieldValue.serverTimestamp(),
        updatedAt: FieldValue.serverTimestamp()
      });
      sent++;
      console.log(`[IXZT-FEAT-002] Message ${scheduledId} sent for user ${userId}`);

    } catch (err) {
      const errMsg = err && err.message ? err.message.slice(0, 1000) : "Unknown error";
      console.error(`[IXZT-FEAT-002] Failed to send message ${scheduledId}:`, errMsg);

      // Step 4: Retry logic
      const currentRetry = data.retryCount || 0;
      const maxRetry = data.maxRetries || 3;
      const nextRetry = currentRetry + 1;

      if (nextRetry <= maxRetry) {
        // Reset to PENDING for next scheduler cycle
        await doc.ref.update({
          status: "PENDING",
          retryCount: nextRetry,
          lastError: errMsg,
          updatedAt: FieldValue.serverTimestamp()
        });
        retried++;
        console.log(`[IXZT-FEAT-002] Message ${scheduledId} queued for retry (${nextRetry}/${maxRetry})`);
      } else {
        // Mark permanently FAILED
        await doc.ref.update({
          status: "FAILED",
          retryCount: nextRetry,
          lastError: errMsg,
          updatedAt: FieldValue.serverTimestamp()
        });
        failed++;
        console.log(`[IXZT-FEAT-002] Message ${scheduledId} permanently failed after ${maxRetry} retries`);
      }
    }
  }

  console.log(`[IXZT-FEAT-002] Batch complete: processed=${dueSnap.size}, sent=${sent}, failed=${failed}, retried=${retried}`);
  return { processed: dueSnap.size, sent, failed, retried };
});
