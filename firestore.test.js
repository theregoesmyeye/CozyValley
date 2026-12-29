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

function validProfile(uid, ts) {
  return {
    userId: uid,
    villageName: "Cozy Valley",
    coins: 120,
    dayCount: 1,
    timeOfDayHours: 16.8,
    timeSpeedMultiplier: 1,
    timePaused: false,
    playerX: 5.5,
    playerY: 5.5,
    playerFacing: "SOUTH",
    avatarSkin: "WARM",
    avatarHairStyle: "BOB",
    avatarHairColor: "CHESTNUT",
    avatarOutfit: "OVERALLS",
    avatarOutfitColor: "SAGE",
    avatarHat: "SUNHAT",
    avatarAccessory: "BACKPACK",
    seedsTurnip: 4,
    seedsStrawberry: 2,
    seedsSunflower: 2,
    seedsPumpkin: 1,
    seedsLavender: 1,
    harvestCount: 0,
    totalFishCaught: 0,
    ownedFurniture: ["woven_rug", "hearth_fireplace", "oak_table", "table_lamp", "monstera_plant", "quilt_bed"],
    musicEnabled: true,
    sfxEnabled: true,
    musicVolume: 0.45,
    sfxVolume: 0.65,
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

test("Unauthenticated user cannot read or write village profile or subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("plots").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("furniture").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("fish").get());
});

test("Owner can create, read, and partially update village profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 185,
      timeOfDayHours: 20.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 200,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user access is strictly denied across profile and subcollections", async () => {
  const ts = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, ts));
    await db.collection("users").doc(BOB_UID).collection("plots").doc("plot_0").set({
      userId: BOB_UID,
      gridX: 2,
      gridY: 4,
      stage: "PLANTED",
      cropType: "TURNIP",
      growthProgress: 0.2,
      watered: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).update({ coins: 999, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("plots").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("plots").doc("plot_0").get());
});

test("Owner can manage farm plots, cottage furniture, and fish records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  // Plots
  const plotRef = aliceDb.collection("users").doc(ALICE_UID).collection("plots").doc("plot_0");
  await assertSucceeds(
    plotRef.set({
      userId: ALICE_UID,
      gridX: 2,
      gridY: 6,
      stage: "PLANTED",
      cropType: "STRAWBERRY",
      growthProgress: 0.0,
      watered: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    plotRef.update({
      stage: "WATERED",
      watered: true,
      growthProgress: 0.5,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("plots").get());

  // Furniture
  const furnRef = aliceDb.collection("users").doc(ALICE_UID).collection("furniture").doc("furn_1");
  await assertSucceeds(
    furnRef.set({
      userId: ALICE_UID,
      catalogId: "hearth_fireplace",
      roomX: 1,
      roomY: 0,
      rotation: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    furnRef.update({
      roomX: 2,
      roomY: 0,
      rotation: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("furniture").get());

  // Fish
  const fishRef = aliceDb.collection("users").doc(ALICE_UID).collection("fish").doc("moon_eel");
  await assertSucceeds(
    fishRef.set({
      userId: ALICE_UID,
      speciesId: "moon_eel",
      caughtCount: 1,
      bestLengthCm: 48.5,
      firstTimePhase: "NIGHT",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    fishRef.update({
      caughtCount: 2,
      bestLengthCm: 54.0,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("fish").get());

  // Reject invalid enum or out-of-range coordinates
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("plots").doc("plot_bad").set({
      userId: ALICE_UID,
      gridX: 99,
      gridY: 2,
      stage: "PLANTED",
      cropType: "TURNIP",
      growthProgress: 0.0,
      watered: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("fish").doc("bad_fish").set({
      userId: ALICE_UID,
      speciesId: "bad_fish",
      caughtCount: 1,
      bestLengthCm: 10.0,
      firstTimePhase: "MIDNIGHT",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
