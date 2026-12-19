const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSettingsPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Rahul",
    modelId: "gemini-4-hydrogen",
    replyLanguage: "auto",
    temperature: 0.7,
    customSystemPrompt: "",
    darkTheme: true,
    accentTheme: "purple",
    persona: "general",
    messageFontSizeSp: 15,
    speechRate: 1.0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validChatPayload(overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    title: "Python password script",
    pinned: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validMessagePayload(overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    role: "user",
    text: "Namaste CHETI!",
    attachments: [],
    sources: [],
    clientTimestamp: Date.now() - 1000,
    hasError: false,
    createdAt: now,
    ...overrides,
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

test("Unauthenticated users cannot read or write any path", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validSettingsPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("chats").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .doc("chat_1")
      .set(validChatPayload())
  );
});

test("Owner can create, read, and partially update UserSettings; rejects ghost fields & future timestamp", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(docRef.set(validSettingsPayload(ALICE_UID)));
  await assertSucceeds(docRef.get());

  // Partial update mirroring Kotlin FirestoreChatRepository.saveSettings
  await assertSucceeds(
    docRef.update({
      displayName: "Rahul Sharma",
      modelId: "gemini-3.5-flash-lite",
      persona: "coder",
      accentTheme: "ocean",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject userId spoofing / mutation
  await assertFails(
    docRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .set(validSettingsPayload(BOB_UID, { isAdmin: true }))
  );

  // Reject future timestamp
  await assertFails(
    docRef.update({
      displayName: "Future User",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject list on /users collection
  await assertFails(aliceDb.collection("users").get());
});

test("Owner can CRUD chats, list empty/populated chats, pin, rename, and cannot inject extra fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const chatsCol = aliceDb.collection("users").doc(ALICE_UID).collection("chats");

  // Empty collection list matching observeChats()
  await assertSucceeds(chatsCol.orderBy("updatedAt", "desc").get());

  // Create chat (no @DocumentId `id` field)
  await assertSucceeds(chatsCol.doc("chat_1").set(validChatPayload()));

  // Partial update: rename & pin
  await assertSucceeds(
    chatsCol.doc("chat_1").update({
      title: "Updated title",
      pinned: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject unexpected `id` field on create
  await assertFails(
    chatsCol.doc("chat_2").set(validChatPayload({ id: "chat_2" }))
  );

  // Reject oversized title (> 80 chars)
  await assertFails(
    chatsCol.doc("chat_3").set(validChatPayload({ title: "A".repeat(81) }))
  );

  // Reject non-owner read/write
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const bobTarget = bobDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("chats")
    .doc("chat_1");
  await assertFails(bobTarget.get());
  await assertFails(bobTarget.update({ title: "Hacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobTarget.delete());
});

test("Owner can create, query, and delete messages; rejects oversized text, invalid role, or >5 attachments", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const msgsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("chats")
    .doc("chat_1")
    .collection("messages");

  // Empty list query matching observeMessages()
  await assertSucceeds(msgsCol.orderBy("clientTimestamp", "asc").get());

  // Valid create
  await assertSucceeds(msgsCol.doc("msg_1").set(validMessagePayload()));

  // Range query matching deleteMessagesFrom()
  await assertSucceeds(
    msgsCol.where("clientTimestamp", ">=", Date.now() - 5000).get()
  );

  // Reject invalid role
  await assertFails(
    msgsCol.doc("msg_bad_role").set(validMessagePayload({ role: "system" }))
  );

  // Reject > 5 attachments
  await assertFails(
    msgsCol.doc("msg_many_att").set(
      validMessagePayload({
        attachments: [{}, {}, {}, {}, {}, {}],
      })
    )
  );

  // Reject ghost field on message
  await assertFails(
    msgsCol.doc("msg_ghost").set(validMessagePayload({ verified: true }))
  );

  // Cross-user isolation on messages
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .doc("chat_1")
      .collection("messages")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("chats")
      .doc("chat_1")
      .collection("messages")
      .doc("msg_1")
      .delete()
  );

  // Owner delete succeeds
  await assertSucceeds(msgsCol.doc("msg_1").delete());
});

test("Subscription entitlement is owner read-only; all client writes and cross-user reads denied", async () => {
  // Seed verified doc with rules disabled (simulating trusted backend Admin SDK)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscription")
      .doc("current")
      .set({
        plan: "pro",
        billingCycle: "yearly",
        status: "active",
        razorpaySubscriptionId: "sub_test_123",
        currentPeriodEndMillis: Date.now() + 86400000,
        updatedAt: new Date(Date.now() - 1000),
      });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceSubRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("subscription")
    .doc("current");

  // Owner can get their own subscription entitlement
  await assertSucceeds(aliceSubRef.get());

  // Listing subscription collection denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscription").get()
  );

  // Client cannot forge/update/delete entitlement
  await assertFails(
    aliceSubRef.set({
      plan: "pro",
      billingCycle: "yearly",
      status: "active",
      razorpaySubscriptionId: "sub_fake",
      currentPeriodEndMillis: Date.now() + 99999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceSubRef.update({ status: "active" }));
  await assertFails(aliceSubRef.delete());

  // Other user and unauthenticated user cannot read
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscription")
      .doc("current")
      .get()
  );
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscription")
      .doc("current")
      .get()
  );
});

