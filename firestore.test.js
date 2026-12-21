const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

function makePublicProfile(uid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: uid,
    displayName: "Alex",
    ageRange: "25-34",
    bio: "Coffee and city walks",
    interests: ["Music", "Travel"],
    latitude: 40.4168,
    longitude: -3.7038,
    locationApprox: true,
    discoverable: true,
    onlineStatus: "online",
    role: "USER",
    tier: "FREE",
    referralCode: "PULSO-ALEX1",
    verifiedBadge: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function makePrivateUser(uid, email = "alice@example.com") {
  const ts = pastDate(5000);
  return {
    userId: uid,
    email,
    twoFactorEnabled: false,
    biometricEnabled: false,
    referralCount: 0,
    bonusDays: 0,
    tier: "FREE",
    subscriptionStatus: "inactive",
    notifMessages: true,
    notifNearby: true,
    notifCalls: true,
    notifSecurity: true,
    quietHoursEnabled: false,
    language: "es",
    themeMode: "SYSTEM",
    autoBackupEnabled: true,
    createdAt: ts,
    updatedAt: ts,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles or conversations", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("public_profiles").where("discoverable", "==", true).get());
  await assertFails(db.collection("public_profiles").doc(ALICE_UID).set(makePublicProfile(ALICE_UID)));
  await assertFails(db.collection("users").doc(ALICE_UID).get());
});

test("Public profile: owner create, partial update, block role escalation & future timestamp", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("public_profiles").doc(ALICE_UID).set(makePublicProfile(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      bio: "Updated bio",
      onlineStatus: "away",
      updatedAt: pastDate(500),
    })
  );
  // Cannot self-promote role to ADMIN
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );
  // Cannot inject @DocumentId 'id'
  await assertFails(
    aliceDb.collection("public_profiles").doc("extra_user").set(
      makePublicProfile("extra_user", { id: "extra_user" })
    )
  );
  // Cannot forge future timestamp
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      bio: "Bad time",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Private user PII is strictly isolated to owner or admin", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(makePrivateUser(ALICE_UID)));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ language: "en", updatedAt: pastDate(500) }));
});

test("Discovery query alignment: discoverable filter succeeds, unfiltered fails for regular users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("public_profiles").doc(ALICE_UID).set(makePublicProfile(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("public_profiles").where("discoverable", "==", true).get());
  await assertFails(aliceDb.collection("public_profiles").get());
});

test("Encrypted conversation & messages isolated to memberUids", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_999").firestore();
  const ts = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      memberUids: [ALICE_UID, BOB_UID],
      title: "Alex & Bob",
      peerNames: { [ALICE_UID]: "Alex", [BOB_UID]: "Bob" },
      safetyFingerprint: "A1B2C3D4E5F67890",
      lastMessageLabel: "Encrypted",
      lastSenderUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      conversationId: "conv_1",
      senderId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID],
      ciphertext: "dGVzdGNpcGhlcg==",
      iv: "MTIzNDU2Nzg5MDEy",
      keyFingerprint: "A1B2C3D4E5F67890",
      msgType: "text",
      createdAt: ts,
    })
  );

  await assertSucceeds(bobDb.collection("conversations").where("memberUids", "array-contains", BOB_UID).get());
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(charlieDb.collection("conversations").doc("conv_1").get());
  await assertFails(charlieDb.collection("conversations").doc("conv_1").collection("messages").get());
  await assertFails(
    charlieDb.collection("conversations").doc("conv_1").collection("messages")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );
  const charlieRes = await assertSucceeds(
    charlieDb.collection("conversations").doc("conv_1").collection("messages")
      .where("memberUids", "array-contains", "charlie_999").get()
  );
  if (!charlieRes.empty) throw new Error("Expected empty result for non-member");
});

test("Email spoofing test: unverified admin email cannot write platform_config", async () => {
  const spoofDb = testEnv.authenticatedContext(BOB_UID, {
    email: "GEKRIMINAL@gmail.com",
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "GEKRIMINAL@gmail.com",
    email_verified: true,
  }).firestore();

  const cfg = {
    maintenanceMode: false,
    signupsEnabled: true,
    minAppVersion: "1.0",
    stripeLiveEnabled: false,
    defaultRadiusKm: 50,
    updatedBy: ADMIN_UID,
    updatedAt: pastDate(1000),
  };

  await assertFails(spoofDb.collection("platform_config").doc("global").set({ ...cfg, updatedBy: BOB_UID }));
  await assertSucceeds(realAdminDb.collection("platform_config").doc("global").set(cfg));
});

test("Video room terminal state locks non-admin edits after ended", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(4000);

  await assertSucceeds(
    aliceDb.collection("video_rooms").doc("room_1").set({
      hostUid: ALICE_UID,
      roomName: "Late Lounge",
      roomCode: "PLS123",
      e2eeFingerprint: "99AABBCCDDEEFF00",
      visibility: "open",
      status: "active",
      participantUids: [ALICE_UID],
      participantNames: { [ALICE_UID]: "Alex" },
      maxParticipants: 6,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    bobDb.collection("video_rooms").doc("room_1").update({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: { [ALICE_UID]: "Alex", [BOB_UID]: "Bob" },
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("video_rooms").doc("room_1").update({
      status: "ended",
      updatedAt: pastDate(500),
    })
  );

  await assertFails(
    bobDb.collection("video_rooms").doc("room_1").update({
      participantUids: [ALICE_UID],
      updatedAt: pastDate(200),
    })
  );
});

test("Backups & audit logs enforce ownership and immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("backups").doc("bkp_1").set({
      userId: ALICE_UID,
      label: "Manual snapshot",
      source: "manual",
      checksumSha256: "abcdef0123456789abcdef0123456789",
      itemCount: 3,
      sizeBytes: 120,
      payloadJson: "{\"ok\":true}",
      createdAt: ts,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("backups").get());

  await assertSucceeds(
    aliceDb.collection("audit_logs").doc("log_1").set({
      actorUid: ALICE_UID,
      action: "LOGIN",
      target: ALICE_UID,
      severity: "info",
      detail: "Signed in",
      createdAt: ts,
    })
  );
  await assertFails(aliceDb.collection("audit_logs").doc("log_1").delete());
});
