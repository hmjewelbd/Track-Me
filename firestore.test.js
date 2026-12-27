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
const ADMIN_UID = "admin_789";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

const pastDate = (ms = 5000) => new Date(Date.now() - ms);

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("prayer_logs").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("parent_checks").get());
  await assertFails(unauthDb.collection("system_config").doc("global").get());
});

test("User profile: owner create, partial update, reject cross-user & ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Rahim Ahmed",
      email: "rahim@example.com",
      monthlyBudget: 25000,
      cashBalance: 5000,
      savingsBalance: 12000,
      pinEnabled: false,
      autoPrayerEnabled: true,
      darkModePreference: "DARK",
      prayerLocationName: "ঢাকা",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update preserving createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      monthlyBudget: 30000,
      darkModePreference: "LIGHT",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({
    monthlyBudget: 999,
    updatedAt: pastDate(1000),
  }));

  // Immutable createdAt change denied
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    createdAt: pastDate(500),
    updatedAt: pastDate(500),
  }));

  // Ghost field / shadow update denied
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    role: "admin",
    updatedAt: pastDate(500),
  }));
});

test("Tasks: Kotlin payload create, partial update, list & future timestamp rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "মাসিক বাজার করা",
      notes: "চাল, ডাল, তেল",
      category: "FAMILY",
      priority: "HIGH",
      dueDate: "2026-12-27",
      dueTime: "18:00",
      completed: false,
      linkedAmount: 3500,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial toggle completion
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      completed: true,
      updatedAt: pastDate(1000),
    })
  );

  // List own tasks succeeds (including empty/filtered subcollection)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get());

  // Cross-user list denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").get());

  // Reject @DocumentId 'id' inside document data
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_2").set({
      id: "task_2",
      userId: ALICE_UID,
      title: "Invalid ID key",
      category: "WORK",
      priority: "LOW",
      dueDate: "2026-12-27",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_3").set({
      userId: ALICE_UID,
      title: "Future task",
      category: "WORK",
      priority: "LOW",
      dueDate: "2026-12-27",
      completed: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Transactions: valid ledger types, settled update, reject zero/negative amount", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      title: "মাসিক বেতন",
      type: "INCOME",
      amount: 45000,
      category: "বেতন",
      paymentMethod: "BANK",
      settled: true,
      dateKey: "2026-12-27",
      monthKey: "2026-12",
      note: "ডিসেম্বর ২০২৬",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").set({
      userId: ALICE_UID,
      title: "দোকানের বাকি",
      type: "DUE_PAYABLE",
      amount: 1200,
      category: "বাজার",
      paymentMethod: "CASH",
      settled: false,
      dateKey: "2026-12-27",
      monthKey: "2026-12",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").update({
      settled: true,
      updatedAt: pastDate(1000),
    })
  );

  // Reject non-positive amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad").set({
      userId: ALICE_UID,
      title: "Zero",
      type: "EXPENSE",
      amount: 0,
      category: "খাবার",
      paymentMethod: "CASH",
      settled: true,
      dateKey: "2026-12-27",
      monthKey: "2026-12",
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Prayer logs & Parent checks: owner CRUD and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("prayer_logs").doc("2026-12-27").set({
      userId: ALICE_UID,
      dateKey: "2026-12-27",
      fajr: true,
      dhuhr: true,
      asr: false,
      maghrib: false,
      isha: false,
      fajrTime: "05:15",
      dhuhrTime: "12:05",
      asrTime: "15:45",
      maghribTime: "17:20",
      ishaTime: "18:45",
      fajrAlarm: true,
      dhuhrAlarm: true,
      asrAlarm: true,
      maghribAlarm: true,
      ishaAlarm: true,
      autoTrackEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("prayer_logs").doc("2026-12-27").update({
      asr: true,
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("prayer_logs").doc("2026-12-27").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parent_checks").doc("pc_1").set({
      userId: ALICE_UID,
      childName: "আরিফ",
      title: "কুরআন তিলাওয়াত ২০ মিনিট",
      category: "IBADAH",
      dateKey: "2026-12-27",
      completed: false,
      rewardPoints: 10,
      parentNote: "মাগরিবের পরে",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parent_checks").doc("pc_1").update({
      completed: true,
      updatedAt: pastDate(1000),
    })
  );
});

test("System config: only verified hmjewelbd@gmail.com can write; spoofed unverified email denied", async () => {
  const regularDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();

  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "hmjewelbd@gmail.com",
    email_verified: false,
  }).firestore();

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "hmjewelbd@gmail.com",
    email_verified: true,
  }).firestore();

  const payload = {
    appBannerMessage: "আজকের দিনটি বরকতময় হোক",
    defaultMonthlyBudget: 20000,
    tasksEnabled: true,
    financeEnabled: true,
    prayerEnabled: true,
    parentChecklistEnabled: true,
    cloudBackupEnabled: true,
    updatedByEmail: "hmjewelbd@gmail.com",
    createdAt: pastDate(10000),
    updatedAt: pastDate(10000),
  };

  // Non-admin & unverified spoof denied write
  await assertFails(regularDb.collection("system_config").doc("global").set(payload));
  await assertFails(spoofDb.collection("system_config").doc("global").set(payload));

  // Verified super admin succeeds
  await assertSucceeds(adminDb.collection("system_config").doc("global").set(payload));

  // Authenticated user can read global config
  await assertSucceeds(regularDb.collection("system_config").doc("global").get());

  // Unfiltered list denied
  await assertFails(regularDb.collection("system_config").get());

  // Super admin update succeeds
  await assertSucceeds(adminDb.collection("system_config").doc("global").update({
    appBannerMessage: "আপডেটেড মেসেজ",
    updatedAt: pastDate(1000),
  }));
});
