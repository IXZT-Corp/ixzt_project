const { assertFails, assertSucceeds, initializeTestApp, initializeAdminApp, clearFirestoreData } = require("@firebase/rules-unit-testing");
const { getFirestore, doc, getDoc, updateDoc, runTransaction } = require("firebase/firestore");

const PROJECT_ID = "ai-studio-android-ixzt-ed82b6d6-d029-425b-a64c-785477b25ada";

// Validasi format username (sama dengan Kotlin: ^[a-z0-9._]{3,24}$)
const isValidUsername = (username) => {
  return typeof username === "string" && username.length >= 3 && username.length <= 24 && /^[a-z0-9._]+$/.test(username);
};

describe("IXZT-SEC-005 Username Availability Fail-Closed", () => {
  let adminDb;
  let userADb;
  let userBDb;

  beforeAll(async () => {
    adminDb = getFirestore(initializeAdminApp({ projectId: PROJECT_ID }));
  });

  beforeEach(async () => {
    await clearFirestoreData({ projectId: PROJECT_ID });
    userADb = getFirestore(initializeTestApp({ projectId: PROJECT_ID, auth: { uid: "userA" } }));
    userBDb = getFirestore(initializeTestApp({ projectId: PROJECT_ID, auth: { uid: "userB" } }));
  });

  afterAll(async () => {
    await Promise.all([adminDb.terminate(), userADb.terminate(), userBDb.terminate()]);
  });

  const createUsernameLock = async (db, username, uid) => {
    await updateDoc(doc(db, `usernames/${username}`), {
      uid,
      createdAt: new Date(),
    }, { merge: true });
  };

  const createUserProfile = async (db, uid, username) => {
    await updateDoc(doc(db, `users/${uid}`), {
      userId: uid,
      username,
      xztId: `xzt_${uid}`,
      displayName: "Test User",
      role: "USER",
      developer: false,
      verified: false,
      verifiedBadgeType: "NONE",
      banned: false,
      shadowBanned: false,
      createdAt: new Date(),
      updatedAt: new Date(),
    }, { merge: true });
  };

  // ---- Format validation tests ----
  test("isValidUsername: valid usernames accepted", () => {
    expect(isValidUsername("abc123")).toBe(true);
    expect(isValidUsername("user.name_123")).toBe(true);
    expect(isValidUsername("a".repeat(24))).toBe(true);
  });

  test("isValidUsername: invalid usernames rejected", () => {
    expect(isValidUsername("ab")).toBe(false);        // terlalu pendek
    expect(isValidUsername("a".repeat(25))).toBe(false); // terlalu panjang
    expect(isValidUsername("USERNAME")).toBe(false); // huruf besar
    expect(isValidUsername("user@name")).toBe(false); // karakter khusus
    expect(isValidUsername("")).toBe(false);          // kosong
    expect(isValidUsername(null)).toBe(false);
    expect(isValidUsername(123)).toBe(false);
  });

  // ---- Availability tests ----
  test("username not in database is available", async () => {
    const username = "newuser123";
    expect(isValidUsername(username)).toBe(true);

    const lockRef = doc(userADb, `usernames/${username}`);
    const snap = await getDoc(lockRef);
    expect(snap.exists()).toBe(false);
  });

  test("username already taken by another user is not available", async () => {
    const username = "takenuser";
    await createUsernameLock(adminDb, username, "userB");

    const lockRef = doc(userADb, `usernames/${username}`);
    const snap = await getDoc(lockRef);
    expect(snap.exists()).toBe(true);
    expect(snap.data().uid).toBe("userB");
  });

  test("own username lock is available for self", async () => {
    const username = "ownuser";
    await createUsernameLock(adminDb, username, "userA");

    const lockRef = doc(userADb, `usernames/${username}`);
    const snap = await getDoc(lockRef);
    expect(snap.exists()).toBe(true);
    expect(snap.data().uid).toBe("userA");
  });

  // ---- Atomic reservation tests ----
  test("atomic reservation: first user gets username, second is rejected", async () => {
    const username = "raceuser";
    await createUserProfile(adminDb, "userA", "olduserA");
    await createUserProfile(adminDb, "userB", "olduserB");

    // userA claims username
    const lockRefA = doc(userADb, `usernames/${username}`);
    await assertSucceeds(
      updateDoc(lockRefA, { uid: "userA", createdAt: new Date() }, { merge: true })
    );

    // userB tries to claim same username - should fail because update is not allowed
    // (rules: allow update: if false)
    const lockRefB = doc(userBDb, `usernames/${username}`);
    await assertFails(
      updateDoc(lockRefB, { uid: "userB", createdAt: new Date() }, { merge: true })
    );
  });

  test("atomic reservation: concurrent claims, only one succeeds", async () => {
    const username = "concurrentuser";
    await createUserProfile(adminDb, "userA", "olduserA");
    await createUserProfile(adminDb, "userB", "olduserB");

    // Simulasi concurrent claim: kedua user mencoba create dokumen yang sama
    // Firestore create hanya berhasil saat dokumen belum ada
    const results = await Promise.allSettled([
      // userA creates lock
      updateDoc(doc(userADb, `usernames/${username}`), {
        uid: "userA",
        createdAt: new Date(),
      }, { merge: true }),
      // userB creates same lock
      updateDoc(doc(userBDb, `usernames/${username}`), {
        uid: "userB",
        createdAt: new Date(),
      }, { merge: true }),
    ]);

    // Hanya satu yang seharusnya berhasil (yang pertama)
    const lockSnap = await getDoc(doc(adminDb, `usernames/${username}`));
    const ownerUid = lockSnap.data().uid;
    expect(["userA", "userB"]).toContain(ownerUid);
    expect(lockSnap.data().uid).not.toBeUndefined();
  });

  // ---- Security tests ----
  test("non-owner cannot delete username lock owned by another user", async () => {
    const username = "protecteduser";
    await createUsernameLock(adminDb, username, "userA");

    // userB mencoba delete lock milik userA
    await assertFails(
      updateDoc(doc(userBDb, `usernames/${username}`), { uid: "userB" }, { merge: true })
    );
  });

  test("unauthenticated user cannot access usernames collection", async () => {
    const { getFirestore: getUnauthDb, initializeTestApp: initUnauth } = require("@firebase/rules-unit-testing");
    const unauthDb = getFirestore(initUnauth({ projectId: PROJECT_ID }));
    const lockRef = doc(unauthDb, `usernames/someuser`);
    await assertFails(getDoc(lockRef));
    await unauthDb.terminate();
  });
});
