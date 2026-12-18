const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const OWNER_UID = "owner_uid_999";
const OWNER_EMAIL = "xaztanvardigo@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ts(offsetMs = -2000) {
  return new Date(Date.now() + offsetMs);
}

function makeUserPayload(uid, email, isOwner = false) {
  return {
    userId: uid,
    xztId: isOwner ? "XZT-0001" : "XZT-1234",
    username: isOwner ? "xaztan" : "alice_1234",
    displayName: isOwner ? "Xaztan Owner" : "Alice User",
    email,
    bio: isOwner ? "Permanent Owner & Developer • iXZT" : "Terhubung lewat iXZT",
    avatarEmoji: isOwner ? "👑" : "⚡",
    avatarPhotoBase64: "",
    bannerPhotoBase64: "",
    ghostMode: false,
    antiDeleteEnabled: true,
    readReceiptsEnabled: true,
    lastSeenVisibility: "EVERYONE",
    avatarVisibility: "EVERYONE",
    bioVisibility: "EVERYONE",
    groupAddPermission: "EVERYONE",
    chatLockPin: "",
    accentTheme: "IOS_BLUE",
    bubbleStyle: "SOLID",
    bubbleCornerRadius: 18,
    wallpaperId: "OLED_PURE",
    darkModeEnabled: true,
    blockedUserIds: [],
    pinnedChatIds: [],
    contactUids: [],
    directChatPermission: "EVERYONE",
    appLanguage: "id",
    customLists: ["Teman|FRIENDS|👥"],
    settingsBlobJson: "",
    role: isOwner ? "permanent_developer" : "USER",
    developer: isOwner,
    developerModeActive: true,
    verified: isOwner,
    verifiedBadgeType: isOwner ? "BLUE" : "NONE",
    banned: false,
    banReason: "",
    suspendedUntilEpochMs: 0,
    shadowBanned: false,
    forceLogoutAtEpochMs: 0,
    vipGranted: isOwner,
    createdAt: ts(-5000),
    updatedAt: ts(-5000),
  };
}

function makePublicPayload(uid, isOwner = false) {
  return {
    userId: uid,
    xztId: isOwner ? "XZT-0001" : "XZT-1234",
    username: isOwner ? "xaztan" : "alice_1234",
    displayName: isOwner ? "Xaztan Owner" : "Alice User",
    bio: "Terhubung lewat iXZT",
    avatarEmoji: isOwner ? "👑" : "⚡",
    avatarPhotoBase64: "",
    bannerPhotoBase64: "",
    onlineStatus: "ONLINE",
    discoverable: true,
    directChatPermission: "EVERYONE",
    developer: isOwner,
    developerModeActive: true,
    verified: isOwner,
    verifiedBadgeType: isOwner ? "BLUE" : "NONE",
    vipGranted: isOwner,
    createdAt: ts(-5000),
    updatedAt: ts(-5000),
  };
}

function makeChatPayload(ownerUid, memberUids, chatType = "CHANNEL", publicChannel = true, title = "iXZT - OFFICIAL") {
  return {
    title,
    chatType,
    ownerId: ownerUid,
    memberUids,
    adminUids: [ownerUid],
    moderatorUids: [],
    publicChannel,
    inviteCode: "XZT-OFFCL",
    description: "Channel Resmi iXZT",
    channelHandle: "ixzt_official",
    verified: true,
    verifiedBadgeType: "BLUE",
    systemGroup: true,
    forcePinned: true,
    boostScore: 9999,
    onlyAdminsCanPost: true,
    avatarEmoji: "📢",
    lastMessageText: "Welcome",
    lastMessageSenderId: ownerUid,
    lastMessageAt: ts(-3000),
    pinnedMessageIds: [],
    disappearTimerSeconds: 0,
    locked: false,
    typingUids: [],
    recordingUids: [],
    watchPartyUrl: "",
    watchPartyTitle: "",
    watchPartyPlaying: false,
    watchPartyPositionMs: 0,
    watchPartyUpdatedBy: "",
    activeGameType: "NONE",
    activeGameState: "",
    activeGameTurnUid: "",
    activeGameScoreSummary: "",
    createdAt: ts(-5000),
    updatedAt: ts(-5000),
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("public_directory").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("chats").where("publicChannel", "==", true).get());
  await assertFails(unauthDb.collection("stories").where("active", "==", true).get());
  await assertFails(unauthDb.collection("app_config").doc("global").get());
});

test("New non-dev user: provisioning, listing member chats & public channels, and auto-joining official group & channel", async () => {
  // Seed pre-existing official channel & community created earlier by Owner
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("chats").doc("ixzt_komunitas_official").set(
      makeChatPayload(OWNER_UID, [OWNER_UID], "GROUP", true, "iXZT komunitas")
    );
    await adminDb.collection("chats").doc("ixzt_official_channel").set(
      makeChatPayload(OWNER_UID, [OWNER_UID], "CHANNEL", true, "iXZT - OFFICIAL")
    );
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice.tester@gmail.com",
    email_verified: true,
  }).firestore();

  // 1. Provision user private & public profile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "alice.tester@gmail.com", false))
  );
  await assertSucceeds(
    aliceDb.collection("public_directory").doc(ALICE_UID).set(makePublicPayload(ALICE_UID, false))
  );

  // 2. Query member chats (EXACT Kotlin observeChats query)
  await assertSucceeds(
    aliceDb.collection("chats").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // 3. Query public channels (EXACT Kotlin observePublicChannels query)
  await assertSucceeds(
    aliceDb.collection("chats").where("publicChannel", "==", true).get()
  );

  // 4. Auto-join both official community and official channel
  await assertSucceeds(
    aliceDb.collection("chats").doc("ixzt_komunitas_official").update({
      memberUids: [OWNER_UID, ALICE_UID],
      updatedAt: ts(-1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("chats").doc("ixzt_official_channel").update({
      memberUids: [OWNER_UID, ALICE_UID],
      updatedAt: ts(-1000),
    })
  );

  // 5. Re-query member chats returns both joined rooms
  const joinedSnap = await assertSucceeds(
    aliceDb.collection("chats").where("memberUids", "array-contains", ALICE_UID).get()
  );
  if (joinedSnap.size !== 2) {
    throw new Error(`Expected 2 joined rooms, got ${joinedSnap.size}`);
  }
});

test("Cross-user isolation & anti-privilege-escalation for regular users", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(makeUserPayload(BOB_UID, "bob@gmail.com", false));
    await adminDb.collection("chats").doc("bob_private_chat").set({
      ...makeChatPayload(BOB_UID, [BOB_UID], "SAVED", false, "Bob Vault"),
      verified: false,
      verifiedBadgeType: "NONE",
      systemGroup: false,
      forcePinned: false,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();

  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("chats").get());
  await assertFails(aliceDb.collection("chats").doc("bob_private_chat").get());
  await assertFails(aliceDb.collection("developer_reports").get());
  await assertFails(aliceDb.collection("developer_audit_logs").get());

  // Cannot self-escalate on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...makeUserPayload(ALICE_UID, "alice@gmail.com", false),
      developer: true,
      verified: true,
    })
  );

  // Cannot write app_config
  await assertFails(
    aliceDb.collection("app_config").doc("global").set({
      maintenanceMode: true,
      updatedAt: ts(-1000),
    })
  );
});

test("Permanent Developer (case-insensitive email): verifies users & channels, updates AppConfig, and reads admin lists", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).set(makeUserPayload(ALICE_UID, "alice@gmail.com", false));
    await adminDb.collection("public_directory").doc(ALICE_UID).set(makePublicPayload(ALICE_UID, false));
    await adminDb.collection("chats").doc("user_channel").set({
      ...makeChatPayload(ALICE_UID, [ALICE_UID], "CHANNEL", true, "Channel Alice"),
      verified: false,
      verifiedBadgeType: "NONE",
      systemGroup: false,
      forcePinned: false,
    });
  });

  const ownerDb = testEnv.authenticatedContext(OWNER_UID, {
    email: "XaztanVardigo@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(ownerDb.collection("users").get());
  await assertSucceeds(ownerDb.collection("chats").get());

  // Verify user
  await assertSucceeds(
    ownerDb.collection("users").doc(ALICE_UID).update({
      verified: true,
      verifiedBadgeType: "BLUE",
      updatedAt: ts(-1000),
    })
  );
  await assertSucceeds(
    ownerDb.collection("public_directory").doc(ALICE_UID).update({
      verified: true,
      verifiedBadgeType: "BLUE",
      updatedAt: ts(-1000),
    })
  );

  // Verify channel
  await assertSucceeds(
    ownerDb.collection("chats").doc("user_channel").update({
      verified: true,
      verifiedBadgeType: "BLUE",
      updatedAt: ts(-1000),
    })
  );

  // Update app_config including Features 31-41 fields
  await assertSucceeds(
    ownerDb.collection("app_config").doc("global").set({
      maintenanceMode: false,
      minAppVersionCode: 2,
      globalTickerText: "Selamat datang di iXZT v0.0.1.2!",
      globalSlowModeSeconds: 5,
      storyCreateEnabled: true,
      aiAssistantEnabled: true,
      mediaUploadEnabled: true,
      globalScreenshotBlocked: false,
      registrationLocked: false,
      registrationLockedMessage: "",
      forcedAccentTheme: "NONE",
      onlyVerifiedCanPostCommunity: false,
      autoJoinChatIds: ["user_channel"],
      updatedAt: ts(-1000),
    })
  );

  // Feature 40 & 43: Set customFlair + sendUserWarning
  await assertSucceeds(
    ownerDb.collection("users").doc(ALICE_UID).update({
      customFlair: "BETA VIP",
      devWarningMessage: "Patuhi pedoman komunitas iXZT.",
      devWarningNonce: Date.now(),
      updatedAt: ts(-1000),
    })
  );
  await assertSucceeds(
    ownerDb.collection("public_directory").doc(ALICE_UID).update({
      customFlair: "BETA VIP",
      updatedAt: ts(-1000),
    })
  );

  // Regular user cannot self-grant customFlair or write devWarning
  const aliceUserDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();
  await assertFails(
    aliceUserDb.collection("users").doc(ALICE_UID).update({
      customFlair: "HACKED",
      updatedAt: ts(-500),
    })
  );
  await assertFails(
    aliceUserDb.collection("users").doc(ALICE_UID).update({
      devWarningNonce: 123,
      updatedAt: ts(-500),
    })
  );

  // Feature 41 & 42: Owner force adds & force kicks member from any chat
  await assertSucceeds(
    ownerDb.collection("chats").doc("user_channel").update({
      memberUids: [ALICE_UID, OWNER_UID],
      updatedAt: ts(-1000),
    })
  );
  await assertSucceeds(
    ownerDb.collection("chats").doc("user_channel").update({
      memberUids: [ALICE_UID],
      updatedAt: ts(-500),
    })
  );
});

test("Atomic /usernames lock prevents duplicates, blocks enumeration, and rejects invalid handles", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@gmail.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@gmail.com",
    email_verified: true,
  }).firestore();

  // Alice claims unique handle
  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice_dev").set({
      uid: ALICE_UID,
      createdAt: ts(-1000),
    })
  );

  // Single-doc get allowed for signed-in users, list enumeration blocked
  await assertSucceeds(bobDb.collection("usernames").doc("alice_dev").get());
  await assertFails(bobDb.collection("usernames").get());

  // Bob cannot overwrite or steal Alice's claimed handle
  await assertFails(
    bobDb.collection("usernames").doc("alice_dev").set({
      uid: BOB_UID,
      createdAt: ts(-500),
    })
  );
  await assertFails(bobDb.collection("usernames").doc("alice_dev").delete());

  // Invalid characters rejected
  await assertFails(
    bobDb.collection("usernames").doc("Bob!Invalid").set({
      uid: BOB_UID,
      createdAt: ts(-500),
    })
  );

  // Alice can release her own handle and claim another
  await assertSucceeds(aliceDb.collection("usernames").doc("alice_dev").delete());
  await assertSucceeds(
    bobDb.collection("usernames").doc("alice_dev").set({
      uid: BOB_UID,
      createdAt: ts(-200),
    })
  );
});


