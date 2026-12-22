const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_001";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_EMAIL = "Pinkukumar266@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function adminContext() {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: true,
  });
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("courses").get());
  await assertFails(unauthDb.collection("lessons").get());
  await assertFails(unauthDb.collection("referral_levels").get());
  await assertFails(unauthDb.collection("broadcast_updates").get());
  await assertFails(unauthDb.collection("member_directory").get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("withdrawals").get()
  );
  await assertFails(
    unauthDb.collection("courses").doc("digital_marketing").set({
      titleEnglish: "Unauthorized",
      titleHindi: "अवैध",
      subtitleHindi: "Sub",
      descriptionHindi: "Desc",
      highlightsHindi: "H",
      priceInr: 1099,
      dailyIncentiveInr: 30,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Single Admin Lock: first Admin can lock once; second Admin is blocked", async () => {
  const firstDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const secondDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    firstDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "firstadmin@example.com",
      createdAt: past,
    })
  );

  await assertSucceeds(
    firstDb.collection("app_config").doc("admin_lock").set({
      locked: true,
      adminUid: ALICE_UID,
      adminName: "Primary Admin",
      adminContact: "firstadmin@example.com",
      createdAt: past,
    })
  );

  // Second user trying to create another admin or overwrite admin_lock must fail
  await assertFails(
    secondDb.collection("admins").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "second@example.com",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    secondDb.collection("app_config").doc("admin_lock").set({
      locked: true,
      adminUid: BOB_UID,
      adminName: "Second Admin",
      adminContact: "second@example.com",
      createdAt: new Date(Date.now() - 1000),
    })
  );
});

test("Admin can publish courses, Hindi lessons, referral levels, settings, and broadcast updates; Members can only read", async () => {
  const admDb = adminContext().firestore();
  const memberDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 2000);

  // Course CRUD by Admin
  await assertSucceeds(
    admDb.collection("courses").doc("digital_marketing").set({
      titleEnglish: "Digital Marketing",
      titleHindi: "डिजिटल मार्केटिंग मास्टरी",
      subtitleHindi: "सोशल मीडिया और ऑनलाइन बिज़नेस",
      descriptionHindi: "संपूर्ण हिंदी कोर्स",
      highlightsHindi: "SEO|Ads",
      priceInr: 1099,
      dailyIncentiveInr: 30,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update by Admin preserves createdAt
  await assertSucceeds(
    admDb.collection("courses").doc("digital_marketing").update({
      priceInr: 1299,
      dailyIncentiveInr: 40,
      updatedAt: updated,
    })
  );

  // Reject mutating createdAt on update
  await assertFails(
    admDb.collection("courses").doc("digital_marketing").update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject @DocumentId "id" field in map
  await assertFails(
    admDb.collection("courses").doc("bad_course").set({
      id: "bad_course",
      titleEnglish: "Bad",
      titleHindi: "गलत",
      subtitleHindi: "Sub",
      descriptionHindi: "Desc",
      highlightsHindi: "H",
      priceInr: 500,
      dailyIncentiveInr: 10,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    admDb.collection("courses").doc("future_course").set({
      titleEnglish: "Future",
      titleHindi: "भविष्य",
      subtitleHindi: "Sub",
      descriptionHindi: "Desc",
      highlightsHindi: "H",
      priceInr: 500,
      dailyIncentiveInr: 10,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Hindi Lesson create by Admin (freePreview without `is` prefix)
  await assertSucceeds(
    admDb.collection("lessons").doc("digital_marketing_lesson_1").set({
      courseId: "digital_marketing",
      lessonNumber: 1,
      titleHindi: "पाठ 1: परिचय",
      durationMinutes: 20,
      summaryHindi: "सारांश",
      contentHindi: "विस्तृत हिंदी सामग्री",
      actionTaskHindi: "कार्य",
      freePreview: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Referral level & settings
  await assertSucceeds(
    admDb.collection("referral_levels").doc("level_1").set({
      levelNumber: 1,
      requiredMembers: 20,
      incentiveInr: 1000,
      giftReward: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    admDb.collection("app_config").doc("referral_settings").set({
      directReferralBonusInr: 150,
      updatedByUid: ADMIN_UID,
      updatedAt: updated,
    })
  );

  // Broadcast live update by Admin
  await assertSucceeds(
    admDb.collection("broadcast_updates").doc("upd_1").set({
      title: "Course Price Updated",
      message: "Digital Marketing daily incentive increased to ₹40/day!",
      category: "COURSE",
      createdByUid: ADMIN_UID,
      createdAt: updated,
    })
  );

  // Member reads succeed
  await assertSucceeds(memberDb.collection("courses").get());
  await assertSucceeds(memberDb.collection("lessons").get());
  await assertSucceeds(memberDb.collection("referral_levels").get());
  await assertSucceeds(memberDb.collection("app_config").doc("referral_settings").get());
  await assertSucceeds(memberDb.collection("broadcast_updates").get());

  // Member writes to shared catalog fail
  await assertFails(
    memberDb.collection("courses").doc("digital_marketing").update({
      priceInr: 1,
      updatedAt: updated,
    })
  );
  await assertFails(
    memberDb.collection("broadcast_updates").doc("upd_2").set({
      title: "Fake",
      message: "Member cannot broadcast",
      category: "ANNOUNCEMENT",
      createdByUid: ALICE_UID,
      createdAt: updated,
    })
  );
});

test("Private user isolation: Member owns /users/{uid}/**, Admin can manage cross-user subcollections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const admDb = adminContext().firestore();
  const past = new Date(Date.now() - 5000);

  // Alice creates her own user profile, member_directory node, enrollment, bank, and withdrawal
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      fullName: "Alice Sharma",
      contactIdentifier: "9876543210",
      role: "MEMBER",
      referralCode: "DM1001",
      localUserId: 1,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Member cannot self-escalate role to ADMIN
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      fullName: "Bob Escalator",
      contactIdentifier: "9123456789",
      role: "ADMIN",
      referralCode: "DM1002",
      localUserId: 2,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb.collection("member_directory").doc("mem_DM1001").set({
      userId: ALICE_UID,
      localMemberId: 1,
      fullName: "Alice Sharma",
      referralCode: "DM1001",
      matrixSlot: 0,
      funded: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("enrollments")
      .doc("digital_marketing")
      .set({
        userId: ALICE_UID,
        courseId: "digital_marketing",
        amountPaidInr: 1099,
        paymentMethod: "UPI",
        transactionRef: "DM998877",
        utrNumber: "412345678901",
        dailyIncentiveInr: 30,
        status: "PENDING",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Member cannot self-approve their own course fund deposit
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("enrollments")
      .doc("share_market")
      .set({
        userId: ALICE_UID,
        courseId: "share_market",
        amountPaidInr: 2099,
        paymentMethod: "UPI",
        transactionRef: "DM998878",
        utrNumber: "412345678902",
        dailyIncentiveInr: 60,
        status: "APPROVED",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Admin approves Alice's course fund deposit
  await assertSucceeds(
    admDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("enrollments")
      .doc("digital_marketing")
      .update({
        status: "APPROVED",
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Alice flips funded flag on her directory entry
  await assertSucceeds(
    aliceDb.collection("member_directory").doc("mem_DM1001").update({
      funded: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("bank_accounts")
      .doc("primary")
      .set({
        userId: ALICE_UID,
        bankingName: "Alice Sharma",
        accountNumber: "123456789012",
        ifscCode: "SBIN0001234",
        createdAt: past,
        updatedAt: past,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("withdrawals")
      .doc("WDR1001")
      .set({
        userId: ALICE_UID,
        bankingName: "Alice Sharma",
        accountNumber: "123456789012",
        ifscCode: "SBIN0001234",
        amountInr: 500,
        status: "PENDING",
        referenceId: "WDR1001",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Member cannot pre-approve their own withdrawal
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("withdrawals")
      .doc("WDR_CHEAT")
      .set({
        userId: ALICE_UID,
        bankingName: "Alice Sharma",
        accountNumber: "123456789012",
        ifscCode: "SBIN0001234",
        amountInr: 500,
        status: "APPROVED",
        referenceId: "WDR_CHEAT",
        createdAt: past,
        updatedAt: past,
      })
  );

  // Bob CANNOT read or modify Alice's private data, or list all users
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("enrollments").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bank_accounts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("withdrawals").get()
  );
  await assertFails(
    bobDb.collection("member_directory").doc("mem_DM1001").update({
      funded: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob CAN list non-PII member_directory for shared 1x3 matrix & read own scoped user query
  await assertSucceeds(bobDb.collection("member_directory").get());
  await assertSucceeds(
    aliceDb.collection("users").where("userId", "==", ALICE_UID).get()
  );

  // Admin can query all users & collectionGroups and approve Alice's withdrawal
  await assertSucceeds(admDb.collection("users").get());
  await assertSucceeds(admDb.collectionGroup("enrollments").get());
  await assertSucceeds(admDb.collectionGroup("wallet_transactions").get());
  await assertSucceeds(admDb.collectionGroup("withdrawals").get());
  await assertSucceeds(
    admDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("withdrawals")
      .doc("WDR1001")
      .update({
        status: "APPROVED",
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});
