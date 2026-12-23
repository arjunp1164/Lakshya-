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

test("Unauthenticated users cannot read or write profiles or chapters", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("chapters").get()
  );
  await assertFails(
    unauth.collection("study_rooms").where("openRoom", "==", true).get()
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Bad",
      inviteCode: "BAD123",
      academicLevel: "Class 12",
      examTrack: "JEE",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create/update profile, subjects, and 4-stage chapters; Bob is blocked", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Aarav",
      email: "aarav@example.com",
      inviteCode: "LAKSHYA1",
      academicLevel: "Class 12",
      examTrack: "JEE Main",
      targetDateText: "2027-01-24",
      dailyGoalHours: 8,
      themeId: "ARCHER_GOLD",
      streakDays: 5,
      longestStreak: 12,
      lastActiveDate: "2026-12-23",
      totalFocusMinutes: 300,
      totalStagesCompleted: 14,
      reminderEnabled: true,
      reminderHour: 19,
      reminderMinute: 0,
      reminderMessage: "Time to hit your daily Lakshya target!",
      friendUids: [],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp & ghost field
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      streakDays: 6,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read Alice's private profile (PII isolation)
  await assertFails(bob.collection("users").doc(ALICE_UID).get());

  // Chapter create & partial stage update
  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("chapters")
      .doc("chap_1")
      .set({
        userId: ALICE_UID,
        subjectId: "subj_phy",
        title: "Rotational Motion",
        difficulty: "HARD",
        note: "Focus on rolling friction",
        oneshotDone: true,
        notesDone: false,
        dppDone: false,
        pyqsDone: false,
        sortOrder: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("chapters")
      .doc("chap_1")
      .update({
        notesDone: true,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Cross-user isolation on chapters
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("chapters").get()
  );
});

test("Arjuna messages and self-improvement lessons remain private per user", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("arjuna_messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        sender: "ARJUNA",
        text: "Focus on Electrostatics PYQs today.",
        feedback: "NONE",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("arjuna_lessons")
      .doc("les_1")
      .set({
        userId: ALICE_UID,
        category: "Depth",
        mistakeSummary: "Gave high-level summary instead of formulas",
        correctionText: "Always list 3 key formulas before strategy advice.",
        active: true,
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("arjuna_lessons").get()
  );
});

test("Invite code exact lookup works; list scraping is denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("invite_codes").doc("LAKSHYA1").set({
      uid: ALICE_UID,
      displayName: "Aarav",
      examTrack: "JEE Main",
      createdAt: now,
    })
  );
  await assertSucceeds(
    alice.collection("leaderboard_entries").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Aarav",
      examTrack: "JEE Main",
      inviteCode: "LAKSHYA1",
      streakDays: 5,
      stagesCompleted: 14,
      focusMinutes: 300,
      updatedAt: now,
    })
  );

  await assertSucceeds(bob.collection("invite_codes").doc("LAKSHYA1").get());
  await assertSucceeds(
    bob.collection("leaderboard_entries").doc(ALICE_UID).get()
  );
  await assertFails(bob.collection("invite_codes").get());
  await assertFails(bob.collection("leaderboard_entries").get());
});

test("Study groups enforce memberUids isolation and allow self-join", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("study_groups").doc("grp_1").set({
      name: "JEE Rankers",
      examTrack: "JEE Main",
      description: "Daily PYQ discussion",
      joinCode: "GRP999",
      ownerUid: ALICE_UID,
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bob.collection("study_groups").doc("grp_1").get());
  await assertFails(bob.collection("study_groups").get());
  await assertSucceeds(
    alice
      .collection("study_groups")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );

  // Bob self-joins group
  await assertSucceeds(
    bob.collection("study_groups").doc("grp_1").update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    bob
      .collection("study_groups")
      .doc("grp_1")
      .collection("messages")
      .doc("m_1")
      .set({
        groupId: "grp_1",
        senderUid: BOB_UID,
        senderName: "Rohan",
        tag: "DOUBT",
        text: "Can someone clarify Gauss law flux?",
        memberUids: [ALICE_UID, BOB_UID],
        createdAt: new Date(Date.now() - 200),
      })
  );
});

test("Open live study rooms allow discovery, synced timer update, presence, and chat", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    alice.collection("study_rooms").doc("room_1").set({
      title: "Midnight Physics Sprint",
      examTrack: "JEE Main",
      joinCode: "PHY50",
      hostUid: ALICE_UID,
      openRoom: true,
      memberUids: [ALICE_UID],
      timerStatus: "RUNNING",
      timerPhase: "FOCUS",
      focusMinutes: 50,
      breakMinutes: 10,
      phaseEndsAtMillis: Date.now() + 50 * 60 * 1000,
      remainingMillisWhenPaused: 50 * 60 * 1000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bob.collection("study_rooms").where("openRoom", "==", true).get()
  );
  await assertSucceeds(
    bob
      .collection("study_rooms")
      .doc("room_1")
      .collection("participants")
      .doc(BOB_UID)
      .set({
        uid: BOB_UID,
        displayName: "Rohan",
        examTrack: "JEE Main",
        statusText: "Solving PYQs",
        openRoom: true,
        memberUids: [ALICE_UID],
        lastActiveAt: now,
      })
  );
  await assertSucceeds(
    bob
      .collection("study_rooms")
      .doc("room_1")
      .collection("messages")
      .doc("rm_1")
      .set({
        roomId: "room_1",
        senderUid: BOB_UID,
        senderName: "Rohan",
        text: "Let's crush this 50 min sprint!",
        kind: "CHEER",
        openRoom: true,
        memberUids: [ALICE_UID],
        createdAt: now,
      })
  );
});
