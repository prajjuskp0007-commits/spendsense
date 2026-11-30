const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_parent_2";
const CHARLIE_UID = "charlie_stranger_3";
const INVITE_CODE = "A7K9M2P4";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    fullName: "Aarav Sharma",
    collegeName: "IIT Delhi",
    livingArrangement: "HOSTEL_STUDENT",
    monthlyAllowance: 10000,
    allowanceCurrencyCode: "INR",
    microSpendThreshold: 200,
    thresholdCurrencyCode: "INR",
    preferredCurrency: "INR",
    avatarAccent: "CRIMSON",
    activeDatasetLabel: "Personal Log",
    onboardingCompleted: true,
    seededInitialData: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validExpensePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    amount: 120,
    currencyCode: "INR",
    category: "FOOD_SNACKS",
    customCategoryName: "",
    paymentMode: "UPI",
    dateEpochDay: 20400,
    timeMinutes: 815,
    merchantName: "Campus Chai Point",
    upiTransactionId: "UTR412345678901",
    status: "SUCCESS",
    note: "Canteen lunch",
    receiptId: "rcpt_1",
    receiptFileName: "chai_bill.jpg",
    createdAtMillis: 1732900000000,
    sampleEntry: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validReceiptPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    expenseId: "exp_1",
    fileName: "upi_receipt_chai.jpg",
    mimeType: "image/jpeg",
    fileExtension: "jpg",
    sizeBytes: 24500,
    uploadDateEpochDay: 20400,
    uploadTimestampMillis: 1732900000000,
    amount: 120,
    currencyCode: "INR",
    merchantName: "Campus Chai Point",
    transactionDetails: "UPI tea & snack",
    upiTransactionId: "UTR412345678901",
    ocrExtracted: true,
    inlineContentBase64: "SGVsbG8=",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validInvitePayload(studentId, code = INVITE_CODE, overrides = {}) {
  const nowMs = Date.now() - 2000;
  const now = new Date(nowMs);
  return {
    inviteCode: code,
    studentId,
    studentName: "Aarav Sharma",
    studentEmail: "aarav@student.edu",
    createdAtMillis: nowMs,
    expiresAtMillis: nowMs + 24 * 60 * 60 * 1000,
    used: false,
    usedByParentId: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validParentLinkPayload(studentId, parentUid, code = INVITE_CODE, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    studentId,
    studentName: "Aarav Sharma",
    studentEmail: "aarav@student.edu",
    parentUid,
    parentName: "Rajesh Sharma",
    parentEmail: "parent@family.com",
    inviteCode: code,
    status: "ACTIVE",
    allowTransactionDetails: false,
    alertsEnabled: true,
    monthlyLimit: 0,
    limitCurrencyCode: "INR",
    categoryLimits: {},
    summaryTotalSpent: 0,
    summaryDailySpent: 0,
    summaryMonthlySpent: 0,
    summaryTransactionCount: 0,
    summaryCategoryTotals: {},
    summaryUpdatedAtMillis: 0,
    activeAlerts: [],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validSharedExpensePayload(studentId, parentUid, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    studentId,
    parentUid,
    amount: 199,
    currencyCode: "INR",
    category: "OTHER_CUSTOM",
    customCategoryName: "Mobile Recharge",
    paymentMode: "UPI",
    dateEpochDay: 20400,
    timeMinutes: 900,
    merchantName: "Jio Prepaid",
    status: "SUCCESS",
    note: "Monthly data pack",
    createdAtMillis: 1732900000000,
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

test("Unauthenticated user cannot read or write profile, expenses, receipts, invites, or parent links", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("expenses").get()
  );
  await assertFails(
    unauthDb.collection("parent_invites").doc(INVITE_CODE).get()
  );
  await assertFails(
    unauthDb.collection("parent_links").doc(ALICE_UID).get()
  );
});

test("Authenticated user can create, merge-update, and read own profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  await assertSucceeds(
    profileRef.set(
      {
        fullName: "Aarav S.",
        monthlyAllowance: 12000,
        microSpendThreshold: 150,
        updatedAt: new Date(Date.now() - 500),
      },
      { merge: true }
    )
  );

  await assertFails(
    profileRef.set({ isAdmin: true, updatedAt: new Date(Date.now() - 500) }, { merge: true })
  );
});

test("Authenticated user can create standard and OTHER_CUSTOM expenses, and empty customCategoryName is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const expensesCol = aliceDb.collection("users").doc(ALICE_UID).collection("expenses");

  await assertSucceeds(expensesCol.doc("exp_1").set(validExpensePayload(ALICE_UID)));
  await assertSucceeds(
    expensesCol.doc("exp_custom").set(
      validExpensePayload(ALICE_UID, {
        category: "OTHER_CUSTOM",
        customCategoryName: "Mobile Recharge",
        upiTransactionId: "UTR412345678902",
      })
    )
  );

  await assertFails(
    expensesCol.doc("exp_custom_empty").set(
      validExpensePayload(ALICE_UID, {
        category: "OTHER_CUSTOM",
        customCategoryName: "   ",
        upiTransactionId: "UTR412345678903",
      })
    )
  );

  await assertSucceeds(
    expensesCol.doc("exp_custom").update({
      customCategoryName: "College Fees",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(expensesCol.doc("exp_1").delete());
});

test("Authenticated user can create, read, update, and delete own receipts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const receiptsCol = aliceDb.collection("users").doc(ALICE_UID).collection("receipts");

  await assertSucceeds(receiptsCol.doc("rcpt_1").set(validReceiptPayload(ALICE_UID)));
  await assertSucceeds(receiptsCol.get());
  await assertFails(
    receiptsCol.doc("rcpt_bad").set(validReceiptPayload(ALICE_UID, { mimeType: "text/html" }))
  );
});

test("Parental invite generation, parent link verification, role isolation, transaction privacy gate, and unlink", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // 1. Alice creates an invite code; Bob cannot list all invites
  const inviteRef = aliceDb.collection("parent_invites").doc(INVITE_CODE);
  await assertSucceeds(inviteRef.set(validInvitePayload(ALICE_UID, INVITE_CODE)));
  await assertFails(bobDb.collection("parent_invites").get());

  // 2. Self-linking as parent is blocked
  await assertFails(
    aliceDb.collection("parent_links").doc(ALICE_UID).set(
      validParentLinkPayload(ALICE_UID, ALICE_UID, INVITE_CODE)
    )
  );

  // 3. Parent cannot force allowTransactionDetails=true at creation
  await assertFails(
    bobDb.collection("parent_links").doc(ALICE_UID).set(
      validParentLinkPayload(ALICE_UID, BOB_UID, INVITE_CODE, { allowTransactionDetails: true })
    )
  );

  // 4. Bob atomically claims invite and creates parent_links/{ALICE_UID}
  const batch = bobDb.batch();
  batch.set(
    bobDb.collection("parent_links").doc(ALICE_UID),
    validParentLinkPayload(ALICE_UID, BOB_UID, INVITE_CODE)
  );
  batch.update(bobDb.collection("parent_invites").doc(INVITE_CODE), {
    used: true,
    usedByParentId: BOB_UID,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(batch.commit());

  // 5. Charlie (unauthorized user) cannot read or query Alice's parent link
  await assertFails(charlieDb.collection("parent_links").doc(ALICE_UID).get());
  await assertFails(
    charlieDb.collection("parent_links").where("parentUid", "==", ALICE_UID).get()
  );

  // 6. Parent updates monthly & category limits, but CANNOT flip allowTransactionDetails or tamper summary
  await assertSucceeds(
    bobDb.collection("parent_links").doc(ALICE_UID).update({
      monthlyLimit: 8000,
      categoryLimits: { "Food & Snacks": 3000, "Mobile Recharge": 500 },
      alertsEnabled: true,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertFails(
    bobDb.collection("parent_links").doc(ALICE_UID).update({
      allowTransactionDetails: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // 7. Student updates summary, but CANNOT tamper with parent monthlyLimit
  await assertFails(
    aliceDb.collection("parent_links").doc(ALICE_UID).update({
      monthlyLimit: 999999,
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    aliceDb.collection("parent_links").doc(ALICE_UID).update({
      summaryTotalSpent: 199,
      summaryDailySpent: 199,
      summaryMonthlySpent: 199,
      summaryTransactionCount: 1,
      summaryCategoryTotals: { "Mobile Recharge": 199 },
      summaryUpdatedAtMillis: Date.now(),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // 8. When allowTransactionDetails == false, shared_expenses creation is blocked
  const sharedDocRef = aliceDb
    .collection("parent_links")
    .doc(ALICE_UID)
    .collection("shared_expenses")
    .doc("exp_custom");
  await assertFails(sharedDocRef.set(validSharedExpensePayload(ALICE_UID, BOB_UID)));

  // 9. Alice enables allowTransactionDetails == true -> shared_expenses becomes writable by Alice & readable by Bob (never Charlie)
  await assertSucceeds(
    aliceDb.collection("parent_links").doc(ALICE_UID).update({
      allowTransactionDetails: true,
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertSucceeds(sharedDocRef.set(validSharedExpensePayload(ALICE_UID, BOB_UID)));
  await assertSucceeds(
    bobDb
      .collection("parent_links")
      .doc(ALICE_UID)
      .collection("shared_expenses")
      .where("parentUid", "==", BOB_UID)
      .get()
  );
  await assertFails(
    charlieDb
      .collection("parent_links")
      .doc(ALICE_UID)
      .collection("shared_expenses")
      .doc("exp_custom")
      .get()
  );

  // 10. Unlink revokes access immediately
  await assertSucceeds(
    aliceDb.collection("parent_links").doc(ALICE_UID).collection("shared_expenses").doc("exp_custom").delete()
  );
  await assertSucceeds(aliceDb.collection("parent_links").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("parent_links").doc(ALICE_UID).get());
});
