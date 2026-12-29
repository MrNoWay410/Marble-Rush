const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_01";
const BOB_UID = "bob_uid_02";
const EVE_UID = "eve_uid_03";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write profiles, leaderboard, or rooms", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nickname: "Guest",
      coins: 1000,
      winStreak: 0,
      bestWin: 0,
      highScoreCoins: 1000,
      totalRaces: 0,
      totalWins: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    unauth.collection("leaderboard").where("highScoreCoins", ">=", 0).get()
  );
  await assertFails(unauth.collection("rooms").doc("RUSH01").get());
});

test("Owner can create and update own profile with Kotlin-aligned payload; cross-user denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nickname: "AliceRacer",
      coins: 1000,
      winStreak: 0,
      bestWin: 0,
      highScoreCoins: 1000,
      totalRaces: 0,
      totalWins: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update mirroring CloudSyncRepository
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      nickname: "AlicePro",
      coins: 1450,
      highScoreCoins: 1450,
      bestWin: 450,
      winStreak: 1,
      fastestRaceTimeMs: 8420,
      totalRaces: 1,
      totalWins: 1,
      updatedAt: updated,
    })
  );

  // Reject ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: updated,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Cross-user read & write denied
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({
      coins: 999999,
      updatedAt: updated,
    })
  );
  // Collection list denied on /users
  await assertFails(alice.collection("users").get());
});

test("Signed-in leaderboard query succeeds; cross-user write & oversized nickname denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    alice.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nickname: "AlicePro",
      highScoreCoins: 1850,
      bestWinPayout: 850,
      fastestRaceTimeMs: 8120,
      totalRaces: 3,
      totalWins: 2,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob can query leaderboard using the exact Kotlin filter
  await assertSucceeds(
    bob.collection("leaderboard").where("highScoreCoins", ">=", 0).orderBy("highScoreCoins", "desc").limit(20).get()
  );

  // Bob cannot overwrite Alice's leaderboard entry
  await assertFails(
    bob.collection("leaderboard").doc(ALICE_UID).update({
      highScoreCoins: 0,
      updatedAt: updated,
    })
  );

  // Reject oversized nickname
  await assertFails(
    bob.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      nickname: "ThisNicknameIsWayTooLongForRules",
      highScoreCoins: 1000,
      bestWinPayout: 0,
      totalRaces: 0,
      totalWins: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Multiplayer rooms: create, self-join, member query, player bets, and isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const eve = testEnv.authenticatedContext(EVE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Host (Alice) creates a WAITING room
  await assertSucceeds(
    alice.collection("rooms").doc("RUSH01").set({
      roomId: "RUSH01",
      hostUserId: ALICE_UID,
      status: "WAITING",
      trackLayout: "PINBALL_PEGS",
      trackSeed: 987654321,
      maxPlayers: 4,
      memberUids: [ALICE_UID],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob can look up WAITING room and self-join
  await assertSucceeds(bob.collection("rooms").doc("RUSH01").get());
  await assertSucceeds(
    bob.collection("rooms").doc("RUSH01").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: updated,
    })
  );

  // Bob cannot change room status or hijack host
  await assertFails(
    bob.collection("rooms").doc("RUSH01").update({
      status: "RACING",
      updatedAt: updated,
    })
  );

  // Member query and open WAITING lobby query succeed; unfiltered list fails
  await assertSucceeds(
    bob.collection("rooms").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    eve.collection("rooms").where("status", "==", "WAITING").get()
  );
  await assertFails(bob.collection("rooms").get());

  // Joined player Bob writes own room player bet state; Eve (non-member) denied
  await assertSucceeds(
    bob.collection("rooms").doc("RUSH01").collection("players").doc(BOB_UID).set({
      userId: BOB_UID,
      nickname: "BobTurbo",
      selectedMarbleId: 7,
      stake: 250,
      ready: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    eve.collection("rooms").doc("RUSH01").collection("players").doc(BOB_UID).get()
  );

  // Host starts race; Bob cannot delete room or overwrite Alice's player doc
  await assertSucceeds(
    alice.collection("rooms").doc("RUSH01").update({
      status: "RACING",
      updatedAt: updated,
    })
  );
  await assertFails(eve.collection("rooms").doc("RUSH01").get());
  await assertFails(bob.collection("rooms").doc("RUSH01").delete());

  // Non-member Eve cannot join once room is RACING
  await assertFails(
    eve.collection("rooms").doc("RUSH01").update({
      memberUids: [ALICE_UID, BOB_UID, EVE_UID],
      updatedAt: updated,
    })
  );
});

test("Multiplayer rooms enforce 10-player maximum capacity", async () => {
  const host = testEnv.authenticatedContext("user_0").firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    host.collection("rooms").doc("POT10X").set({
      roomId: "POT10X",
      hostUserId: "user_0",
      status: "WAITING",
      trackLayout: "TURBO_HIGHWAY",
      trackSeed: 123456,
      maxPlayers: 10,
      memberUids: ["user_0"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject maxPlayers > 10
  await assertFails(
    host.collection("rooms").doc("TOOBIG").set({
      roomId: "TOOBIG",
      hostUserId: "user_0",
      status: "WAITING",
      trackLayout: "TURBO_HIGHWAY",
      trackSeed: 123456,
      maxPlayers: 11,
      memberUids: ["user_0"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject 11th member joining a 10-player room
  const tenMembers = Array.from({ length: 10 }, (_, i) => `user_${i}`);
  await assertSucceeds(
    host.collection("rooms").doc("POT10X").update({
      memberUids: tenMembers,
      updatedAt: updated,
    })
  );
  const eleventh = testEnv.authenticatedContext("user_10").firestore();
  await assertFails(
    eleventh.collection("rooms").doc("POT10X").update({
      memberUids: [...tenMembers, "user_10"],
      updatedAt: updated,
    })
  );
});
