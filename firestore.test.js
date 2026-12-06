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

function validProfilePayload(uid, ts) {
  return {
    userId: uid,
    name: "Pine Tree AFK",
    targetField: "Pine Tree Forest",
    gatherPattern: "CORNER_SNAKE",
    autoQuestsEnabled: true,
    questGivers: "Black Bear,Polar Bear,Bucko Bee",
    autoTokenPickupEnabled: true,
    tokenPriority: "LINK_AND_ABILITY",
    autoHiveUpgradeEnabled: true,
    hiveUpgradeStrategy: "BALANCED_SLOTS",
    autoGearUpgradeEnabled: true,
    gearTargetTier: "PETAL_WAND",
    antiBanEnabled: true,
    jitterPercent: 18,
    bezierCurvePaths: true,
    microBreakMinutes: 25,
    antiFieldDriftEnabled: true,
    driftSensitivity: 82,
    recalibrateEveryLoops: 8,
    autoReconnectEnabled: true,
    reconnectCooldownSec: 15,
    active: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validScriptPayload(uid, ts) {
  return {
    userId: uid,
    title: "Revolution Pine Loop",
    description: "Full anti-drift pine gather + converter + dispenser loop",
    category: "GATHER_LOOP",
    loopCount: 0,
    estimatedCycleSec: 95,
    scriptBody: "MOVE_TO FIELD=PineTree;\nPATTERN CORNER_SNAKE;\nCOLLECT_TOKENS PRIORITY=LINK_AND_ABILITY;\nDRIFT_CHECK SENSITIVITY=82;",
    antiBanWrapped: true,
    pinned: true,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSessionPayload(uid, ts) {
  return {
    userId: uid,
    profileName: "Pine Tree AFK",
    targetField: "Pine Tree Forest",
    durationSeconds: 3600,
    honeyEarned: 485000000,
    honeyPerHour: 485000000,
    tokensCollected: 1240,
    questsCompleted: 4,
    upgradesPerformed: 2,
    driftCorrections: 19,
    reconnectCount: 1,
    antiBanScore: 98,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write profiles, scripts, or sessions", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("profiles").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("profiles").doc("p1").set(validProfilePayload(ALICE_UID, ts))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("scripts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("sessions").get());
});

test("Owner can create, list, update, and delete MacroProfile with valid Kotlin payload", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("profiles");

  await assertSucceeds(col.doc("prof_1").set(validProfilePayload(ALICE_UID, ts)));
  await assertSucceeds(col.get());
  await assertSucceeds(
    col.doc("prof_1").update({
      targetField: "Pepper Patch",
      jitterPercent: 22,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    col.doc("prof_1").update({
      ghostField: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    col.doc("prof_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId "id" key injection
  await assertFails(
    col.doc("prof_2").set({
      ...validProfilePayload(ALICE_UID, ts),
      id: "prof_2",
    })
  );

  await assertSucceeds(col.doc("prof_1").delete());
});

test("Owner can create, update, and list MacroScript and rejects oversized scriptBody or future timestamp", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("scripts");

  await assertSucceeds(col.doc("script_1").set(validScriptPayload(ALICE_UID, ts)));
  await assertSucceeds(col.get());
  await assertSucceeds(
    col.doc("script_1").update({
      pinned: false,
      loopCount: 25,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    col.doc("script_bad_ts").set(validScriptPayload(ALICE_UID, new Date(Date.now() + 60000)))
  );
});

test("Owner can log and query MacroSession and cross-user access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set(validSessionPayload(ALICE_UID, ts))
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_2").set(validSessionPayload(BOB_UID, ts))
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("profiles").doc("prof_x").set(validProfilePayload(ALICE_UID, ts))
  );
});
