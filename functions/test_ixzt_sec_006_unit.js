const { assertFails, assertSucceeds, initializeTestApp, initializeAdminApp, clearFirestoreData } = require("@firebase/rules-unit-testing");
const { getFirestore, doc, getDoc, updateDoc, runTransaction } = require("firebase/firestore");

const PROJECT_ID = "ai-studio-android-ixzt-ed82b6d6-d029-425b-a64c-785477b25ada";

// Replicate helper functions from functions/index.js for unit testing
const isValidId = (id) => {
  return typeof id === "string" && id.length >= 1 && id.length <= 128 && /^[a-zA-Z0-9_\-]+$/.test(id);
};

const VIEW_ONCE_MAX_REQUESTS = 30;
const VIEW_ONCE_WINDOW_MS = 60000;

const makeRateLimiter = () => {
  const store = {};
  return (uid) => {
    const now = Date.now();
    const windowStart = now - VIEW_ONCE_WINDOW_MS;
    if (!store[uid]) store[uid] = [];
    store[uid] = store[uid].filter((ts) => ts > windowStart);
    if (store[uid].length >= VIEW_ONCE_MAX_REQUESTS) return false;
    store[uid].push(now);
    return true;
  };
};

describe("IXZT-SEC-006 View Once Atomic Access", () => {
  let adminDb;
  let userADb;
  let userBDb;
  let rateLimit;

  beforeAll(async () => {
    adminDb = getFirestore(initializeAdminApp({ projectId: PROJECT_ID }));
    rateLimit = makeRateLimiter();
  });

  beforeEach(async () => {
    await clearFirestoreData({ projectId: PROJECT_ID });
    userADb = getFirestore(initializeTestApp({ projectId: PROJECT_ID, auth: { uid: "userA" } }));
    userBDb = getFirestore(initializeTestApp({ projectId: PROJECT_ID, auth: { uid: "userB" } }));
  });

  afterAll(async () => {
    await Promise.all([adminDb.terminate(), userADb.terminate(), userBDb.terminate()]);
  });

  const createViewOnceMessage = async (db, chatId, messageId, authorUid, memberUids, mediaData) => {
    await updateDoc(doc(db, `chats/${chatId}/messages/${messageId}`), {
      chatId,
      authorUid,
      memberUids,
      messageType: "IMAGE",
      text: "",
      viewOnce: true,
      viewOnceOpened: false,
      viewedByUids: [],
      mediaDataBase64: mediaData,
      mediaMimeOrExt: "image/jpeg",
      mediaSizeBytes: 1000,
      createdAt: new Date(),
      updatedAt: new Date(),
    }, { merge: true });
  };

  const createChatRoom = async (db, chatId, ownerUid, memberUids) => {
    await updateDoc(doc(db, `chats/${chatId}`), {
      title: "Test Chat",
      chatType: "DIRECT",
      ownerId: ownerUid,
      memberUids,
      adminUids: [ownerUid],
      publicChannel: false,
      createdAt: new Date(),
      updatedAt: new Date(),
    }, { merge: true });
  };

  const atomicViewOnceAccess = async (db, uid, chatId, messageId) => {
    const msgRef = doc(db, `chats/${chatId}/messages/${messageId}`);
    return await runTransaction(db, async (tx) => {
      const snap = await tx.get(msgRef);
      if (!snap.exists) throw new Error("not-found");
      const data = snap.data() || {};
      if (data.viewOnce !== true) return { media: "", status: "not_view_once" };
      if (!data.memberUids.includes(uid)) return { media: "", status: "permission-denied" };
      if (data.viewedByUids.includes(uid)) return { media: "", status: "already_opened" };
      if (!data.mediaDataBase64) return { media: "", status: "already_opened" };
      tx.update(msgRef, {
        mediaDataBase64: "",
        viewOnceOpened: true,
        viewedByUids: [...data.viewedByUids, uid],
        updatedAt: new Date(),
      });
      return { media: data.mediaDataBase64, status: "granted" };
    });
  };

  // ---- Format validation tests ----
  test("isValidId: valid IDs accepted", () => {
    expect(isValidId("abc123")).toBe(true);
    expect(isValidId("A-B_C")).toBe(true);
    expect(isValidId("a".repeat(128))).toBe(true);
  });

  test("isValidId: invalid IDs rejected", () => {
    expect(isValidId("")).toBe(false);
    expect(isValidId("a".repeat(129))).toBe(false);
    expect(isValidId("../etc/passwd")).toBe(false);
    expect(isValidId("a/b")).toBe(false);
    expect(isValidId(null)).toBe(false);
    expect(isValidId(123)).toBe(false);
  });

  // ---- Rate limiting tests ----
  test("rate limit: allows requests within window", () => {
    for (let i = 0; i < VIEW_ONCE_MAX_REQUESTS; i++) {
      expect(rateLimit("userA")).toBe(true);
    }
    expect(rateLimit("userA")).toBe(false);
  });

  test("rate limit: per-user isolation", () => {
    for (let i = 0; i < VIEW_ONCE_MAX_REQUESTS; i++) {
      rateLimit("userA");
    }
    expect(rateLimit("userA")).toBe(false);
    expect(rateLimit("userB")).toBe(true);
  });

  // ---- Atomic access tests ----
  test("userA gets media on first view-once access", async () => {
    const chatId = "chat1";
    const messageId = "msg1";
    await createChatRoom(adminDb, chatId, "userA", ["userA", "userB"]);
    await createViewOnceMessage(userADb, chatId, messageId, "userA", ["userA", "userB"], "base64mediadata");

    const result = await atomicViewOnceAccess(userADb, "userA", chatId, messageId);
    expect(result.status).toBe("granted");
    expect(result.media).toBe("base64mediadata");

    const after = await getDoc(doc(adminDb, `chats/${chatId}/messages/${messageId}`));
    expect(after.data().mediaDataBase64).toBe("");
    expect(after.data().viewOnceOpened).toBe(true);
    expect(after.data().viewedByUids).toContain("userA");
  });

  test("userB cannot access media after userA already opened it", async () => {
    const chatId = "chat2";
    const messageId = "msg2";
    await createChatRoom(adminDb, chatId, "userA", ["userA", "userB"]);
    await createViewOnceMessage(userADb, chatId, messageId, "userA", ["userA", "userB"], "base64mediadata");

    // userA opens first
    await atomicViewOnceAccess(userADb, "userA", chatId, messageId);

    // userB tries - should get already_opened
    const result = await atomicViewOnceAccess(userBDb, "userB", chatId, messageId);
    expect(result.media).toBe("");
    expect(result.status).toBe("already_opened");
  });

  test("non-member cannot access view-once media", async () => {
    const chatId = "chat3";
    const messageId = "msg3";
    await createChatRoom(adminDb, chatId, "userA", ["userA"]);
    await createViewOnceMessage(userADb, chatId, messageId, "userA", ["userA"], "base64mediadata");

    const result = await atomicViewOnceAccess(userBDb, "userB", chatId, messageId);
    expect(result.status).toBe("permission-denied");
    expect(result.media).toBe("");
  });

  test("non-view-once message cannot be cleared via view-once path", async () => {
    const chatId = "chat4";
    const messageId = "msg4";
    await createChatRoom(adminDb, chatId, "userA", ["userA", "userB"]);
    await createViewOnceMessage(userADb, chatId, messageId, "userA", ["userA", "userB"], "base64mediadata");

    await updateDoc(doc(userADb, `chats/${chatId}/messages/${messageId}`), { viewOnce: false });

    const result = await atomicViewOnceAccess(userADb, "userA", chatId, messageId);
    expect(result.status).toBe("not_view_once");
    expect(result.media).toBe("");
  });

  test("concurrent access: only one user gets media", async () => {
    const chatId = "chat5";
    const messageId = "msg5";
    await createChatRoom(adminDb, chatId, "userA", ["userA", "userB"]);
    await createViewOnceMessage(userADb, chatId, messageId, "userA", ["userA", "userB"], "base64mediadata");

    const msgRefA = doc(userADb, `chats/${chatId}/messages/${messageId}`);
    const msgRefB = doc(userBDb, `chats/${chatId}/messages/${messageId}`);

    const results = await Promise.all([
      runTransaction(userADb, async (tx) => {
        const snap = await tx.get(msgRefA);
        const data = snap.data();
        if (data.viewedByUids.includes("userA") || !data.mediaDataBase64) return { media: "", status: "already_opened", uid: "userA" };
        tx.update(msgRefA, {
          mediaDataBase64: "",
          viewOnceOpened: true,
          viewedByUids: [...data.viewedByUids, "userA"],
          updatedAt: new Date(),
        });
        return { media: data.mediaDataBase64, status: "granted", uid: "userA" };
      }),
      runTransaction(userBDb, async (tx) => {
        const snap = await tx.get(msgRefB);
        const data = snap.data();
        if (data.viewedByUids.includes("userB") || !data.mediaDataBase64) return { media: "", status: "already_opened", uid: "userB" };
        tx.update(msgRefB, {
          mediaDataBase64: "",
          viewOnceOpened: true,
          viewedByUids: [...data.viewedByUids, "userB"],
          updatedAt: new Date(),
        });
        return { media: data.mediaDataBase64, status: "granted", uid: "userB" };
      }),
    ]);

    const granted = results.filter(r => r.status === "granted");
    expect(granted.length).toBe(1);
    expect(granted[0].media).toBe("base64mediadata");

    const final = await getDoc(doc(adminDb, `chats/${chatId}/messages/${messageId}`));
    expect(final.data().mediaDataBase64).toBe("");
    expect(final.data().viewOnceOpened).toBe(true);
  });

  test("viewedByUids cannot be tampered (subset integrity)", async () => {
    const chatId = "chat6";
    const messageId = "msg6";
    await createChatRoom(adminDb, chatId, "userA", ["userA", "userB"]);
    await createViewOnceMessage(userADb, chatId, messageId, "userA", ["userA", "userB"], "base64mediadata");

    // userA views first
    await atomicViewOnceAccess(userADb, "userA", chatId, messageId);

    // Attempt to tamper: replace viewedByUids with only userB (removing userA)
    const msgRef = doc(userBDb, `chats/${chatId}/messages/${messageId}`);
    await assertFails(
      updateDoc(msgRef, {
        viewedByUids: ["userB"],
        mediaDataBase64: "",
        viewOnceOpened: true,
        updatedAt: new Date(),
      })
    );
  });
});
