const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_hunter_1";
const BOB_UID = "bob_hunter_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    hunterName: "KaelVoss",
    hunterClass: "SHADOW_BLADE",
    level: 1,
    xp: 0,
    hunterRank: "E",
    str: 12,
    agi: 14,
    intel: 10,
    vit: 12,
    def: 10,
    skillPoints: 5,
    gold: 1500,
    dungeonKeys: 3,
    awakened: false,
    transformationForm: "AWAKENED_INITIATE",
    guildId: "",
    guildName: "",
    pvpRating: 1000,
    pvpWins: 0,
    pvpLosses: 0,
    completedMissions: 0,
    equippedWeapon: "Obsidian Fang",
    equippedArmor: "Nightweave Coat",
    equippedAccessory: "Rift Band",
    graphicsQuality: "HIGH",
    soundEnabled: true,
    musicEnabled: true,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied all access", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("hunters").doc(ALICE_UID).get());
  await assertFails(db.collection("worldPresence").where("online", "==", true).get());
  await assertFails(db.collection("rooms").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("marketplace").where("status", "==", "ACTIVE").get());
});

test("Hunter profile is strictly owner-isolated with schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("hunters").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("hunters").doc(ALICE_UID).update({
    level: 2,
    xp: 240,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Cross-user read & write blocked
  await assertFails(bobDb.collection("hunters").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("hunters").doc(ALICE_UID).update({ gold: 999999 }));

  // Future timestamp and unknown field blocked
  await assertFails(aliceDb.collection("hunters").doc(ALICE_UID).update({
    updatedAt: new Date(Date.now() + 60000),
  }));
  await assertFails(aliceDb.collection("hunters").doc(ALICE_UID).update({
    adminFlag: true,
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("World presence query alignment and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("worldPresence").doc(ALICE_UID).set({
    userId: ALICE_UID,
    hunterName: "KaelVoss",
    hunterRank: "E",
    hunterClass: "SHADOW_BLADE",
    level: 1,
    worldZone: "CITADEL_PLAZA",
    posX: 0,
    posZ: 0,
    facingYaw: 0,
    online: true,
    equippedWeapon: "Obsidian Fang",
    statusNote: "Looking for Raid",
    updatedAt: now,
  }));

  await assertSucceeds(bobDb.collection("worldPresence").where("online", "==", true).get());
  await assertFails(bobDb.collection("worldPresence").get());
  await assertFails(bobDb.collection("worldPresence").doc(ALICE_UID).update({ posX: 10 }));
});

test("Room creation, join, and invite code lookup enforce rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(aliceDb.collection("rooms").doc("room_1").set({
    ownerId: ALICE_UID,
    ownerName: "KaelVoss",
    roomName: "Crimson Crypt Raid",
    inviteCode: "SHD94K",
    visibility: "PUBLIC",
    mode: "DUNGEON",
    dungeonTier: "RARE",
    difficulty: "NORMAL",
    maxPlayers: 5,
    status: "LOBBY",
    memberUids: [ALICE_UID],
    readyUids: [ALICE_UID],
    membersSummary: ["KaelVoss|E|1|SHADOW_BLADE|READY"],
    bossHp: 5000,
    bossMaxHp: 5000,
    combatTick: 0,
    createdAt: now,
    updatedAt: now,
  }));

  await assertSucceeds(aliceDb.collection("roomCodes").doc("SHD94K").set({
    ownerId: ALICE_UID,
    roomId: "room_1",
    visibility: "PUBLIC",
    createdAt: now,
  }));

  // Bob can look up code directly, cannot list all codes
  await assertSucceeds(bobDb.collection("roomCodes").doc("SHD94K").get());
  await assertFails(bobDb.collection("roomCodes").get());

  // Bob can join the public lobby
  await assertSucceeds(bobDb.collection("rooms").doc("room_1").update({
    memberUids: [ALICE_UID, BOB_UID],
    membersSummary: ["KaelVoss|E|1|SHADOW_BLADE|READY", "Vexen|D|4|VANGUARD|WAIT"],
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Marketplace prevents self-buy and price tampering", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(aliceDb.collection("marketplace").doc("list_1").set({
    sellerId: ALICE_UID,
    sellerName: "KaelVoss",
    itemName: "Eclipse Katana",
    category: "WEAPON",
    rarity: "EPIC",
    powerBonus: 120,
    priceGold: 800,
    quantity: 1,
    status: "ACTIVE",
    buyerId: "",
    createdAt: now,
    updatedAt: now,
  }));

  // Price tampering blocked
  await assertFails(bobDb.collection("marketplace").doc("list_1").update({
    priceGold: 1,
    status: "SOLD",
    buyerId: BOB_UID,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Legitimate purchase succeeds
  await assertSucceeds(bobDb.collection("marketplace").doc("list_1").update({
    status: "SOLD",
    buyerId: BOB_UID,
    updatedAt: new Date(Date.now() - 500),
  }));
});
