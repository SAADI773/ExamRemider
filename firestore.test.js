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

function validExamPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    title: "Linear Algebra Midterm",
    courseCode: "MATH-204",
    subjectKey: "math",
    examTimeMillis: Date.now() + 4 * 24 * 60 * 60 * 1000,
    durationMinutes: 90,
    room: "Hall B",
    seat: "14A",
    notes: "Review eigenvalues and orthogonality.",
    remind3Days: true,
    remind2Days: true,
    remind1Day: true,
    remind1Hour: true,
    completed: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPrefsPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    defaultRemind3Days: true,
    defaultRemind2Days: true,
    defaultRemind1Day: true,
    defaultRemind1Hour: true,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write exams or preferences", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("exams").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("exams").doc("exam_1").set(validExamPayload(ALICE_UID))
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("preferences").doc("default").get()
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("preferences").doc("default").set(validPrefsPayload(ALICE_UID))
  );
});

test("Owner can list empty exams collection, create, update, toggle reminders, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const examsCol = aliceDb.collection("users").doc(ALICE_UID).collection("exams");

  // Empty collection list matches Kotlin Query.snapshots()
  await assertSucceeds(examsCol.get());

  // Create without @DocumentId "id"
  await assertSucceeds(examsCol.doc("exam_1").set(validExamPayload(ALICE_UID)));

  // Create omitting optional fields
  const minimal = validExamPayload(ALICE_UID);
  delete minimal.courseCode;
  delete minimal.room;
  delete minimal.seat;
  delete minimal.notes;
  await assertSucceeds(examsCol.doc("exam_2").set(minimal));

  // Partial reminder toggle update
  await assertSucceeds(
    examsCol.doc("exam_1").update({
      remind2Days: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Mark completed
  await assertSucceeds(
    examsCol.doc("exam_1").update({
      completed: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Delete exam
  await assertSucceeds(examsCol.doc("exam_2").delete());
});

test("Invalid exam payloads and shadow updates are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const examsCol = aliceDb.collection("users").doc(ALICE_UID).collection("exams");

  // Ghost "id" field rejected
  await assertFails(
    examsCol.doc("exam_bad_id").set(validExamPayload(ALICE_UID, { id: "exam_bad_id" }))
  );

  // Invalid subjectKey rejected
  await assertFails(
    examsCol.doc("exam_bad_subj").set(validExamPayload(ALICE_UID, { subjectKey: "invalid" }))
  );

  // Oversized title rejected
  await assertFails(
    examsCol.doc("exam_long_title").set(validExamPayload(ALICE_UID, { title: "A".repeat(81) }))
  );

  // Future timestamp rejected
  await assertFails(
    examsCol.doc("exam_future").set(
      validExamPayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Invalid duration rejected
  await assertFails(
    examsCol.doc("exam_bad_dur").set(validExamPayload(ALICE_UID, { durationMinutes: 5 }))
  );

  // Explicit null optional field rejected (Kotlin strips nulls)
  await assertFails(
    examsCol.doc("exam_null_room").set(validExamPayload(ALICE_UID, { room: null }))
  );

  // Spoofed userId rejected
  await assertFails(
    examsCol.doc("exam_spoof").set(validExamPayload(BOB_UID))
  );

  // Setup valid exam then test immutable createdAt & ghost field updates
  await assertSucceeds(examsCol.doc("exam_ok").set(validExamPayload(ALICE_UID)));
  await assertFails(
    examsCol.doc("exam_ok").update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    examsCol.doc("exam_ok").update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Cross-user access to exams and preferences is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(BOB_UID).collection("exams").doc("bob_exam").set(validExamPayload(BOB_UID));
    await db.collection("users").doc(BOB_UID).collection("preferences").doc("default").set(validPrefsPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("exams").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("exams").doc("bob_exam").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("exams").doc("bob_exam").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("exams").doc("bob_exam").delete());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("preferences").doc("default").get());
});

test("Owner preferences doc enforces 'default' doc ID and schema", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const prefsCol = aliceDb.collection("users").doc(ALICE_UID).collection("preferences");

  await assertSucceeds(prefsCol.doc("default").set(validPrefsPayload(ALICE_UID)));
  await assertSucceeds(
    prefsCol.doc("default").update({
      defaultRemind3Days: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(prefsCol.doc("other").set(validPrefsPayload(ALICE_UID)));
});
