const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_pilot_123";
const BOB_UID = "bob_pilot_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, now) {
  return {
    userId: uid,
    callsign: "MAX PLAYER",
    level: 1,
    xp: 0,
    coins: 1500,
    diamonds: 50,
    bestScore: 0,
    shieldLevel: 1,
    fuelLevel: 1,
    weaponLevel: 1,
    overdriveLevel: 1,
    highestMissionUnlocked: 1,
    totalRescued: 0,
    totalKills: 0,
    dailyClaimCount: 0,
    lastDailyClaimMs: 0,
    soundEnabled: true,
    hapticsEnabled: true,
    unlockedAchievements: [],
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write profiles, runs, or leaderboard", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, past)));
  await assertFails(unauthDb.collection("leaderboard").where("publicVisible", "==", true).get());
});

test("Authenticated pilot can create and partially update own profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 2500,
      weaponLevel: 2,
      bestScore: 12560,
      unlockedAchievements: ["first_flight"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject shadow field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user access to private profile and runs is denied", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set(validProfilePayload(BOB_UID, past));
    await ctx.firestore().collection("users").doc(BOB_UID).collection("runs").doc("run_1").set({
      userId: BOB_UID,
      mode: "mission",
      missionId: 1,
      score: 5400,
      waveReached: 4,
      kills: 28,
      rescued: 5,
      coinsEarned: 350,
      victory: true,
      createdAt: past,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("runs").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ coins: 999999, updatedAt: new Date() }));
});

test("Owner can log and list runs under users/{uid}/runs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 2000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("runs").doc("run_1").set({
      userId: ALICE_UID,
      mode: "endless",
      missionId: 0,
      score: 18420,
      waveReached: 7,
      kills: 64,
      rescued: 9,
      coinsEarned: 920,
      victory: false,
      createdAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("runs").get()
  );
});

test("Leaderboard enforces publicVisible query alignment and per-user write isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      callsign: "MAX PLAYER",
      bestScore: 25000,
      level: 3,
      totalRescued: 14,
      publicVisible: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Alice cannot write Bob's leaderboard entry
  await assertFails(
    aliceDb.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      callsign: "FAKE",
      bestScore: 999999,
      level: 1,
      totalRescued: 0,
      publicVisible: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Aligned query succeeds for signed-in users
  await assertSucceeds(
    bobDb.collection("leaderboard").where("publicVisible", "==", true).get()
  );

  // Unfiltered list query fails
  await assertFails(
    bobDb.collection("leaderboard").get()
  );
});
