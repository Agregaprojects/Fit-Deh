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

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      defaultLocation: "GYM",
      completedSessionsCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("exerciseProgress")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workoutSessions")
      .get()
  );
});

test("UserPreferences: owner can create, read, partially update; rejects cross-user, ghost fields, and immutable mutations", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      defaultLocation: "GYM",
      displayName: "Débora",
      completedSessionsCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Partial update mirroring Kotlin WorkoutRepository.updateDefaultLocation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultLocation: "HOME",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid location enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      defaultLocation: "PARK",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("ExerciseProgress: owner CRUD and list query succeed; rejects extra id key, future timestamps, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const exRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("exerciseProgress")
    .doc("treino_a_ex1");

  // Mirror Kotlin create payload (no @DocumentId "id", no null optional notes)
  await assertSucceeds(
    exRef.set({
      userId: ALICE_UID,
      exerciseId: "treino_a_ex1",
      workoutId: "treino_a",
      locationMode: "GYM",
      lastWeightKg: 60.0,
      lastReps: 10,
      completedSets: 4,
      readyToProgress: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirror Kotlin list query: db.collection("users").document(uid).collection("exerciseProgress")
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("exerciseProgress")
      .get()
  );

  // Partial update mirroring Kotlin WorkoutRepository.upsertExerciseProgress
  await assertSucceeds(
    exRef.update({
      locationMode: "HOME",
      lastWeightKg: 20.0,
      lastReps: 12,
      completedSets: 3,
      readyToProgress: false,
      notes: "Sofá + mochila com miniband",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user isolation
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("exerciseProgress")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("exerciseProgress")
      .doc("treino_a_ex1")
      .update({ lastWeightKg: 999 })
  );

  // Reject forbidden "id" field on create
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("exerciseProgress")
      .doc("treino_a_ex2")
      .set({
        id: "treino_a_ex2",
        userId: ALICE_UID,
        exerciseId: "treino_a_ex2",
        workoutId: "treino_a",
        locationMode: "GYM",
        lastWeightKg: 30,
        lastReps: 10,
        completedSets: 1,
        readyToProgress: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("exerciseProgress")
      .doc("treino_a_ex3")
      .set({
        userId: ALICE_UID,
        exerciseId: "treino_a_ex3",
        workoutId: "treino_a",
        locationMode: "GYM",
        lastWeightKg: 30,
        lastReps: 10,
        completedSets: 1,
        readyToProgress: false,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Reject out-of-range weight
  await assertFails(
    exRef.update({
      lastWeightKg: 5000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("WorkoutSession: owner create, list, update lipedema check-in, delete succeed; rejects spoofing and invalid dateKey", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const sessRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("workoutSessions")
    .doc("session_001");

  await assertSucceeds(
    sessRef.set({
      userId: ALICE_UID,
      workoutId: "treino_a",
      workoutTitle: "Treino A — Glúteos (Empuxo) + Posteriores",
      locationMode: "GYM",
      dateKey: "2026-11-25",
      durationMinutes: 52,
      setsCompleted: 17,
      totalVolumeKg: 4250.5,
      heavyLegsFelt: false,
      activationDone: true,
      lymphaticCooldownDone: true,
      notes: "Ótimo pico de contração na elevação pélvica.",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirror Kotlin query: orderBy("createdAt", DESCENDING).limit(40)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workoutSessions")
      .orderBy("createdAt", "desc")
      .limit(40)
      .get()
  );

  // Allowed lipedema post-workout update
  await assertSucceeds(
    sessRef.update({
      heavyLegsFelt: true,
      lymphaticCooldownDone: true,
      notes: "Fiz 10 min de bike leve no final.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject modifying immutable workoutId
  await assertFails(
    sessRef.update({
      workoutId: "treino_c",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject invalid dateKey format
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workoutSessions")
      .doc("session_bad_date")
      .set({
        userId: ALICE_UID,
        workoutId: "treino_a",
        workoutTitle: "Treino A",
        locationMode: "HOME",
        dateKey: "25/11/2026",
        durationMinutes: 40,
        setsCompleted: 12,
        totalVolumeKg: 500,
        heavyLegsFelt: false,
        activationDone: true,
        lymphaticCooldownDone: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject cross-user read & delete
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workoutSessions")
      .doc("session_001")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workoutSessions")
      .doc("session_001")
      .delete()
  );

  // Owner can delete
  await assertSucceeds(sessRef.delete());
});
