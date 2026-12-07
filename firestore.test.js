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
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPlayerPayload(uid, created) {
  return {
    userId: uid,
    displayName: "Rey Arturo",
    playerTag: "#CR123A",
    trophies: 1200,
    bestTrophies: 1250,
    gold: 1500,
    gems: 100,
    xp: 250,
    kingLevel: 6,
    wins: 12,
    losses: 4,
    threeCrownWins: 5,
    deck: ["knight", "archers", "giant", "wizard", "baby_dragon", "skeletons", "prince", "valkyrie"],
    cardLevels: { knight: 6, archers: 6, giant: 5, wizard: 5 },
    cardCounts: { knight: 14, archers: 8, giant: 4, wizard: 2 },
    chestSlots: [{ id: "slot_0", rarity: "SILVER", unlockAtEpochMs: 0, status: "READY" }],
    dailyStreak: 1,
    lastDailyClaimEpochMs: 1700000000000,
    createdAt: created,
    updatedAt: created,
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const created = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("players").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID, created)));
  await assertFails(unauthDb.collection("leaderboard").where("publicListing", "==", true).get());
  await assertFails(unauthDb.collection("clans").where("publicClan", "==", true).get());
  await assertFails(unauthDb.collection("matches").where("status", "==", "waiting").get());
});

test("Player profile: owner CRUD succeeds, cross-user access and shadow fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID, created))
  );

  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).update({
      trophies: 1230,
      gold: 1650,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("players").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("players").doc(ALICE_UID).update({ gold: 999999 }));

  // Shadow/extra field blocked
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp blocked
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      gold: 2000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Immutable createdAt blocked
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Leaderboard: filtered public query succeeds, unfiltered query and cross-user write fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Rey Arturo",
      playerTag: "#CR123A",
      trophies: 1200,
      kingLevel: 6,
      wins: 12,
      publicListing: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Filtered query matching rule succeeds
  await assertSucceeds(bobDb.collection("leaderboard").where("publicListing", "==", true).get());
  // Unfiltered query fails
  await assertFails(bobDb.collection("leaderboard").get());
  // Cross-user overwrite fails
  await assertFails(bobDb.collection("leaderboard").doc(ALICE_UID).update({ trophies: 9999 }));
});

test("Clans & Clan Chat: create, join, send message, leave; non-member blocked from chatting", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("clans").doc("clan_royal").set({
      name: "Caballeros Reales",
      tag: "#ROYAL1",
      description: "Clan competitivo en español",
      badgeColor: "#2563EB",
      leaderId: ALICE_UID,
      memberUids: [ALICE_UID],
      memberCount: 1,
      totalTrophies: 1200,
      minTrophies: 0,
      publicClan: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Public browse query succeeds; unfiltered query fails
  await assertSucceeds(bobDb.collection("clans").where("publicClan", "==", true).get());
  await assertFails(bobDb.collection("clans").get());

  // Non-member Charlie cannot post message in clan
  await assertFails(
    charlieDb.collection("clans").doc("clan_royal").collection("messages").doc("msg_bad").set({
      clanId: "clan_royal",
      senderUid: CHARLIE_UID,
      senderName: "Intruso",
      text: "Hola",
      messageType: "chat",
      publicClan: true,
      memberUids: [ALICE_UID, CHARLIE_UID],
      createdAt: new Date(Date.now() - 2000),
    })
  );

  // Bob joins clan
  await assertSucceeds(
    bobDb.collection("clans").doc("clan_royal").update({
      memberUids: [ALICE_UID, BOB_UID],
      memberCount: 2,
      totalTrophies: 2100,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Member Bob sends clan chat message
  await assertSucceeds(
    bobDb.collection("clans").doc("clan_royal").collection("messages").doc("msg_1").set({
      clanId: "clan_royal",
      senderUid: BOB_UID,
      senderName: "Caballero Bob",
      text: "¡Listos para batalla amistosa!",
      messageType: "chat",
      publicClan: true,
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Filtered message query succeeds
  await assertSucceeds(
    aliceDb.collection("clans").doc("clan_royal").collection("messages").where("publicClan", "==", true).get()
  );
});

test("Friend requests & Friends list: isolated access and state transitions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("friend_requests").doc("req_1").set({
      fromUid: ALICE_UID,
      fromName: "Rey Arturo",
      fromTag: "#CR123A",
      fromTrophies: 1200,
      toUid: BOB_UID,
      toName: "Caballero Bob",
      participantUids: [ALICE_UID, BOB_UID],
      status: "pending",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Charlie cannot read request between Alice & Bob
  await assertFails(charlieDb.collection("friend_requests").doc("req_1").get());
  // Alice (sender) cannot accept her own sent request
  await assertFails(
    aliceDb.collection("friend_requests").doc("req_1").update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Bob (recipient) accepts
  await assertSucceeds(
    bobDb.collection("friend_requests").doc("req_1").update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locking: cannot modify after accepted
  await assertFails(
    bobDb.collection("friend_requests").doc("req_1").update({
      status: "declined",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner friend entry succeeds
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).collection("friends").doc(BOB_UID).set({
      friendUid: BOB_UID,
      displayName: "Caballero Bob",
      playerTag: "#CR456B",
      trophies: 900,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Online matches & real-time card plays: create, join, play cards, finish, lock terminal state", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 8000);

  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").set({
      hostUid: ALICE_UID,
      hostName: "Rey Arturo",
      hostTrophies: 1200,
      hostKingLevel: 6,
      participantUids: [ALICE_UID],
      matchType: "ranked",
      arenaIndex: 2,
      status: "waiting",
      hostCrowns: 0,
      guestCrowns: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob searches waiting matches
  await assertSucceeds(bobDb.collection("matches").where("status", "==", "waiting").get());
  // Unfiltered match list fails
  await assertFails(bobDb.collection("matches").get());

  // Bob joins waiting match
  await assertSucceeds(
    bobDb.collection("matches").doc("match_1").update({
      guestUid: BOB_UID,
      guestName: "Caballero Bob",
      guestTrophies: 1180,
      guestKingLevel: 6,
      participantUids: [ALICE_UID, BOB_UID],
      status: "active",
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  // Bob plays a card
  await assertSucceeds(
    bobDb.collection("matches").doc("match_1").collection("plays").doc("play_1").set({
      matchId: "match_1",
      playerUid: BOB_UID,
      cardId: "hog_rider",
      cardLevel: 6,
      gridX: 3.5,
      gridY: 20.0,
      participantUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() - 3000),
    })
  );

  // Non-participant Charlie cannot inject card play
  await assertFails(
    charlieDb.collection("matches").doc("match_1").collection("plays").doc("play_hack").set({
      matchId: "match_1",
      playerUid: CHARLIE_UID,
      cardId: "pekka",
      cardLevel: 11,
      gridX: 9.0,
      gridY: 18.0,
      participantUids: [ALICE_UID, CHARLIE_UID],
      createdAt: new Date(Date.now() - 2000),
    })
  );

  // Alice finishes match
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").update({
      status: "finished",
      hostCrowns: 2,
      guestCrowns: 1,
      winnerUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal lock: cannot modify finished match
  await assertFails(
    bobDb.collection("matches").doc("match_1").update({
      hostCrowns: 0,
      guestCrowns: 3,
      winnerUid: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
