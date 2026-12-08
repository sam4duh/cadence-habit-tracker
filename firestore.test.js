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

test("Unauthenticated users cannot read or write any user subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection(`users/${ALICE_UID}/habits`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/entries`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/dayNotes`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/backups`).get());

  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/habits`).doc("h1").set({
      name: "Read",
      iconName: "book",
      colorHex: 0xff4d9e7a,
      targetPerDay: 1,
      frequencyDays: [1, 2, 3, 4, 5, 6, 7],
      archived: false,
      sortOrder: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Authenticated user cannot read or write another user's habits, entries, dayNotes, or backups", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(`users/${BOB_UID}/habits/h_bob`).set({
      name: "Meditate",
      iconName: "self_improvement",
      colorHex: 0xff4d9e7a,
      targetPerDay: 1,
      frequencyDays: [1, 2, 3, 4, 5, 6, 7],
      archived: false,
      sortOrder: 0,
      createdAt: now,
      updatedAt: now,
    });
    await db.doc(`users/${BOB_UID}/dayNotes/2026-12-08`).set({
      date: "2026-12-08",
      note: "Private note",
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection(`users/${BOB_UID}/habits`).get());
  await assertFails(aliceDb.doc(`users/${BOB_UID}/habits/h_bob`).get());
  await assertFails(
    aliceDb.doc(`users/${BOB_UID}/habits/h_bob`).update({ name: "Hijack", updatedAt: now })
  );
  await assertFails(aliceDb.doc(`users/${BOB_UID}/dayNotes/2026-12-08`).get());
});

test("Owner can create, list, partially update, and delete habits with valid schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Empty list query succeeds
  await assertSucceeds(aliceDb.collection(`users/${ALICE_UID}/habits`).get());

  // Valid create (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/habits/habit_1`).set({
      name: "Morning Run",
      description: "5km easy pace",
      iconName: "directions_run",
      colorHex: 0xff4d9e7a,
      targetPerDay: 1,
      frequencyDays: [1, 3, 5],
      archived: false,
      sortOrder: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/habits/habit_1`).update({
      name: "Morning Trail Run",
      archived: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field or id field
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/habits/habit_2`).set({
      id: "habit_2",
      name: "Bad Habit",
      iconName: "star",
      colorHex: 0xff4d9e7a,
      targetPerDay: 1,
      frequencyDays: [1, 2, 3],
      archived: false,
      sortOrder: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject mutating createdAt
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/habits/habit_1`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/habits/habit_3`).set({
      name: "Future",
      iconName: "star",
      colorHex: 0xff4d9e7a,
      targetPerDay: 1,
      frequencyDays: [1],
      archived: false,
      sortOrder: 2,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}/habits/habit_1`).delete());
});

test("Owner can create and update habit entries, dayNotes, and daily backups", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // HabitEntry
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/entries/habit_1_2026-12-08`).set({
      habitId: "habit_1",
      date: "2026-12-08",
      completedCount: 1,
      note: "Felt energized",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/entries/habit_1_2026-12-08`).update({
      completedCount: 2,
      note: "Added evening stretch",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject changing immutable habitId
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/entries/habit_1_2026-12-08`).update({
      habitId: "other_habit",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // DayNote
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/dayNotes/2026-12-08`).set({
      date: "2026-12-08",
      note: "Consistent focus all morning.",
      mood: "focused",
      createdAt: created,
      updatedAt: created,
    })
  );
  // Reject mismatched dateId
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/dayNotes/2026-12-09`).set({
      date: "2026-12-08",
      note: "Mismatch",
      createdAt: created,
      updatedAt: created,
    })
  );

  // DailyBackup
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/backups/2026-12-08`).set({
      backupDate: "2026-12-08",
      habitCount: 3,
      entryCount: 12,
      dayNoteCount: 2,
      payloadJson: '{"version":1,"habits":[]}',
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/backups/2026-12-08`).update({
      habitCount: 4,
      entryCount: 15,
      dayNoteCount: 3,
      payloadJson: '{"version":1,"habits":[{"name":"Run"}]}',
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
