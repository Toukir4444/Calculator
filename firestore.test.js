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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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

test("Unauthenticated user cannot read or write preferences or calculations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("calculations").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1").set({
      userId: ALICE_UID,
      expression: "2+2",
      result: "4",
      angleMode: "DEG",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, update, list, and delete calculation history", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Empty list succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").get()
  );

  // Create without optional note and without @DocumentId `id`
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1").set({
      userId: ALICE_UID,
      expression: "12×15",
      result: "180",
      angleMode: "DEG",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update adding note (createdAt preserved)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1").update({
      note: "Lunch bill",
      updatedAt: updated,
    })
  );

  // Ordered query matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations")
      .orderBy("createdAt", "desc")
      .limit(100)
      .get()
  );

  // Delete succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1").delete()
  );
});

test("Owner cannot tamper with immutable fields, extra keys, or invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1").set({
      userId: ALICE_UID,
      expression: "sin(30)",
      result: "0.5",
      angleMode: "DEG",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject expression tampering on update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1").update({
      expression: "999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_2").set({
      id: "calc_2",
      userId: ALICE_UID,
      expression: "1+1",
      result: "2",
      angleMode: "DEG",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_3").set({
      userId: ALICE_UID,
      expression: "1+1",
      result: "2",
      angleMode: "DEG",
      createdAt: future,
      updatedAt: future,
    })
  );

  // Reject invalid angle mode
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_4").set({
      userId: ALICE_UID,
      expression: "1+1",
      result: "2",
      angleMode: "GRAD",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject oversized expression (>500 chars)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_5").set({
      userId: ALICE_UID,
      expression: "1".repeat(501),
      result: "1",
      angleMode: "DEG",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const now = new Date(Date.now() - 5000);
    await context.firestore().collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      themeMode: "DARK",
      angleMode: "DEG",
      createdAt: now,
      updatedAt: now,
    });
    await context.firestore().collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1").set({
      userId: ALICE_UID,
      expression: "42×2",
      result: "84",
      angleMode: "DEG",
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("calculations").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("calculations").doc("calc_1").delete());
});

test("Owner can manage UserPreferences and cannot list /users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertFails(aliceDb.collection("users").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      themeMode: "SYSTEM",
      angleMode: "DEG",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "DARK",
      angleMode: "RAD",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "PURPLE",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
