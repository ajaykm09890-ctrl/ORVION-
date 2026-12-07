const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_1";
const ADMIN_EMAIL = "manonith22m@gmail.com";
const ALICE_UID = "alice_123";
const ALICE_EMAIL = "alice@example.com";
const BOB_UID = "bob_456";
const BOB_EMAIL = "bob@example.com";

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

test("Only verified manonith22m@gmail.com can add country currencies, items, and single-country email-bound codes", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const formerEmailDb = testEnv
    .authenticatedContext("former_uid", { email: "thavanshk@gmail.com", email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true })
    .firestore();

  const now = new Date(Date.now() - 2000);

  // Admin adds Nigeria (NGN) country & currency
  await assertSucceeds(
    adminDb.collection("supported_currencies").doc("NG").set({
      regionCode: "NG",
      countryName: "Nigeria",
      flag: "🇳🇬",
      currencyCode: "NGN",
      symbol: "₦",
      inrPerUnit: 0.055,
      decimals: 2,
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Non-admin user cannot add countries/currencies
  await assertFails(
    aliceDb.collection("supported_currencies").doc("MX").set({
      regionCode: "MX",
      countryName: "Mexico",
      flag: "🇲🇽",
      currencyCode: "MXN",
      symbol: "MX$",
      inrPerUnit: 4.3,
      decimals: 2,
      createdByUid: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can add multi-currency catalog item
  await assertSucceeds(
    adminDb.collection("catalog_items").doc("custom_game_1").set({
      itemId: "custom_game_1",
      title: "Hyper Drift",
      subtitle: "ORVION Studio • Racing",
      category: "GAME",
      priceRupees: 254,
      sizeMb: 320,
      latestVersion: "1.0.0",
      description: "High speed neon racing.",
      cloudSupported: true,
      cloudCostPerHourRupees: 10,
      currencyCode: "USD",
      nativePrice: 2.99,
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin can update and delete published catalog items
  await assertSucceeds(
    adminDb.collection("catalog_items").doc("custom_game_1").update({
      title: "Hyper Drift v2",
      latestVersion: "2.0.0",
      priceRupees: 299,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("catalog_items").doc("custom_game_1").delete()
  );
  await assertSucceeds(
    adminDb.collection("catalog_items").doc("custom_game_1").delete()
  );

  // Admin CANNOT create 'ALL'-region code (must be one country only)
  await assertFails(
    adminDb.collection("redeem_codes").doc("BADALL10").set({
      code: "BADALL10",
      amountRupees: 100,
      nativeAmount: 100,
      regionCode: "ALL",
      currencyCode: "INR",
      targetEmail: ALICE_EMAIL,
      codeType: "REDEEM",
      requestId: "",
      claimedByEmail: "",
      label: "Should fail ALL scope",
      active: true,
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin CAN create single-country, email-bound registration/invitation code
  await assertSucceeds(
    adminDb.collection("redeem_codes").doc("ORV_US_A1").set({
      code: "ORV_US_A1",
      amountRupees: 2125,
      nativeAmount: 25.0,
      regionCode: "US",
      currencyCode: "USD",
      targetEmail: ALICE_EMAIL,
      codeType: "INVITATION",
      requestId: "",
      claimedByEmail: "",
      label: "US Paid Invitation Pass",
      active: true,
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Spoofed/former/regular emails cannot publish items or codes
  await assertFails(
    spoofedAdminDb.collection("catalog_items").doc("fake_game").set({
      itemId: "fake_game",
      title: "Spoof",
      subtitle: "Fake",
      category: "GAME",
      priceRupees: 0,
      sizeMb: 10,
      latestVersion: "1.0.0",
      description: "Spoofed write",
      cloudSupported: false,
      cloudCostPerHourRupees: 10,
      currencyCode: "INR",
      nativePrice: 0,
      createdByUid: "spoof_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    formerEmailDb.collection("redeem_codes").doc("OTHER100").set({
      code: "OTHER100",
      amountRupees: 100,
      nativeAmount: 100,
      regionCode: "IN",
      currencyCode: "INR",
      targetEmail: ALICE_EMAIL,
      codeType: "REDEEM",
      requestId: "",
      claimedByEmail: "",
      label: "Unauthorized",
      active: true,
      createdByUid: "former_uid",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Paid code request -> manonith22m@gmail.com automatic issuance -> strict recipient email claim", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true })
    .firestore();

  const now = new Date(Date.now() - 4000);

  // Alice CANNOT forge a pre-approved CODE_SENT request
  await assertFails(
    aliceDb.collection("code_payment_requests").doc("pay_forge_1").set({
      requestId: "pay_forge_1",
      userId: ALICE_UID,
      userEmail: ALICE_EMAIL,
      regionCode: "US",
      currencyCode: "USD",
      nativeAmount: 10.0,
      amountRupees: 850,
      paymentMethod: "Card / Digital Pay",
      paymentReference: "PAY-FORGE",
      reservationNote: "Court A",
      status: "CODE_SENT",
      issuedCode: "ORV_US_FORGE",
      sentByEmail: ADMIN_EMAIL,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice submits paid request in USD (US)
  await assertSucceeds(
    aliceDb.collection("code_payment_requests").doc("pay_alice_1").set({
      requestId: "pay_alice_1",
      userId: ALICE_UID,
      userEmail: ALICE_EMAIL,
      regionCode: "US",
      currencyCode: "USD",
      nativeAmount: 10.0,
      amountRupees: 850,
      paymentMethod: "Card / Digital Pay",
      paymentReference: "PAY-US-1001",
      reservationNote: "Court 3 Invitation",
      status: "PAID_PENDING_CODE",
      issuedCode: "",
      sentByEmail: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob CANNOT read or issue code for Alice's payment request
  await assertFails(
    bobDb.collection("code_payment_requests").doc("pay_alice_1").get()
  );
  await assertFails(
    bobDb.collection("code_payment_requests").doc("pay_alice_1").update({
      status: "CODE_SENT",
      issuedCode: "ORV_US_BOB",
      sentByEmail: BOB_EMAIL,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Only manonith22m@gmail.com can automatically issue code & mark CODE_SENT
  await assertSucceeds(
    adminDb.collection("redeem_codes").doc("ORV-US-INV10").set({
      code: "ORV-US-INV10",
      amountRupees: 850,
      nativeAmount: 10.0,
      regionCode: "US",
      currencyCode: "USD",
      targetEmail: ALICE_EMAIL,
      codeType: "INVITATION",
      requestId: "pay_alice_1",
      claimedByEmail: "",
      label: "Auto Invite: Court 3 Invitation",
      active: true,
      createdByUid: ADMIN_UID,
      createdAt: new Date(Date.now() - 2500),
      updatedAt: new Date(Date.now() - 2500),
    })
  );
  await assertSucceeds(
    adminDb.collection("code_payment_requests").doc("pay_alice_1").update({
      status: "CODE_SENT",
      issuedCode: "ORV-US-INV10",
      sentByEmail: ADMIN_EMAIL,
      updatedAt: new Date(Date.now() - 2500),
    })
  );

  // Bob CANNOT read or claim Alice's code!
  await assertFails(
    bobDb.collection("redeem_codes").doc("ORV-US-INV10").get()
  );
  await assertFails(
    bobDb.collection("redeem_codes").doc("ORV-US-INV10").update({
      active: false,
      claimedByEmail: BOB_EMAIL,
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Alice CAN read and redeem her own email-bound code
  await assertSucceeds(
    aliceDb.collection("redeem_codes").doc("ORV-US-INV10").get()
  );
  await assertSucceeds(
    aliceDb.collection("redeem_codes").doc("ORV-US-INV10").update({
      active: false,
      claimedByEmail: ALICE_EMAIL,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Download-gated reviews and lifetime email currency lock with money-wipe reset", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 5000);

  await assertFails(
    aliceDb.collection("catalog_items").doc("ebook_systems_shaders")
      .collection("reviews").doc(ALICE_UID).set({
        userId: ALICE_UID,
        itemId: "ebook_systems_shaders",
        reviewerName: "Alice",
        rating: 5,
        comment: "Tried to review without downloading",
        createdAt: now,
        updatedAt: now,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      userEmail: ALICE_EMAIL,
      regionCode: "US",
      currencyCode: "USD",
      currencyLocked: false,
      walletBalanceRupees: 20,
      redeemCount: 0,
      totalRedeemedRupees: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice creates her persistent email currency lock and locks her wallet currency to USD
  const aliceLockKey = "alice_lock_hash_1";
  await assertSucceeds(
    aliceDb.collection("email_currency_locks").doc(aliceLockKey).set({
      emailKey: aliceLockKey,
      userId: ALICE_UID,
      userEmail: ALICE_EMAIL,
      regionCode: "US",
      currencyCode: "USD",
      locked: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob CANNOT create, read, update, or delete Alice's email lock
  await assertFails(
    bobDb.collection("email_currency_locks").doc(aliceLockKey).get()
  );
  await assertFails(
    bobDb.collection("email_currency_locks").doc(aliceLockKey).delete()
  );
  await assertFails(
    aliceDb.collection("email_currency_locks").doc(aliceLockKey).update({
      currencyCode: "INR",
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  // Alice locks currencyLocked = true (Action 5 succeeds once)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice",
      regionCode: "US",
      currencyCode: "USD",
      currencyLocked: true,
      userEmail: ALICE_EMAIL,
      updatedAt: new Date(Date.now() - 3500),
    })
  );

  // Alice redeems money into her wallet
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalanceRupees: 870,
      redeemCount: 1,
      totalRedeemedRupees: 850,
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // While currencyLocked == true, Alice CANNOT switch currency via Action 5!
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice",
      regionCode: "IN",
      currencyCode: "INR",
      currencyLocked: true,
      userEmail: ALICE_EMAIL,
      updatedAt: new Date(Date.now() - 2500),
    })
  );

  // Action 6 CANNOT unlock currency while keeping non-zero wallet money!
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalanceRupees: 870,
      currencyLocked: false,
      regionCode: "US",
      currencyCode: "USD",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Deleting / resetting email wallet wipes ALL money to 0, unlocks currency, and deletes email lock
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      walletBalanceRupees: 0,
      currencyLocked: false,
      regionCode: "US",
      currencyCode: "USD",
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("email_currency_locks").doc(aliceLockKey).delete()
  );

  // After deleting wallet & wiping money, Alice can pick a new currency (INR) again
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice",
      regionCode: "IN",
      currencyCode: "INR",
      currencyLocked: true,
      userEmail: ALICE_EMAIL,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Only manonith22m@gmail.com can warn -> temp ban -> lifelong ban, and downloads keep lifetime zero-price entitlement", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 5000);

  // Seed catalog item + Alice profile
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("catalog_items").doc("app_note_orb").set({
      itemId: "app_note_orb",
      title: "NoteOrb",
      subtitle: "Minimal notes",
      category: "APP",
      priceRupees: 0,
      sizeMb: 28,
      latestVersion: "1.0.0",
      description: "Offline notes app",
      cloudSupported: false,
      cloudCostPerHourRupees: 10,
      currencyCode: "INR",
      nativePrice: 0,
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      userEmail: ALICE_EMAIL,
      regionCode: "US",
      currencyCode: "USD",
      currencyLocked: false,
      walletBalanceRupees: 0,
      redeemCount: 0,
      totalRedeemedRupees: 0,
      createdAt: now,
      updatedAt: now,
    });
  });

  // Alice downloads app_note_orb while free -> records free purchase entitlement (pricePaidRupees = 0)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("purchases").doc("app_note_orb").set({
      userId: ALICE_UID,
      itemId: "app_note_orb",
      title: "NoteOrb",
      category: "APP",
      pricePaidRupees: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin adjusts price on app_note_orb; non-admin CANNOT
  await assertFails(
    bobDb.collection("catalog_items").doc("app_note_orb").update({
      priceRupees: 50,
      nativePrice: 50,
      updatedAt: new Date(Date.now() - 4500),
    })
  );
  await assertSucceeds(
    adminDb.collection("catalog_items").doc("app_note_orb").update({
      priceRupees: 50,
      nativePrice: 50,
      updatedAt: new Date(Date.now() - 4500),
    })
  );

  // Non-admin CANNOT warn/ban or list banned_emails
  await assertFails(
    bobDb.collection("banned_emails").doc(ALICE_EMAIL).set({
      bannedEmail: ALICE_EMAIL,
      reason: "Unauthorized warning",
      banStage: "WARNING",
      active: false,
      warningCount: 1,
      tempBanCount: 0,
      tempBanUntilMillis: 0,
      bannedByEmail: BOB_EMAIL,
      createdByUid: BOB_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("banned_emails").get());

  // Admin CANNOT ban manonith22m@gmail.com itself
  await assertFails(
    adminDb.collection("banned_emails").doc(ADMIN_EMAIL).set({
      bannedEmail: ADMIN_EMAIL,
      reason: "Self warn",
      banStage: "WARNING",
      active: false,
      warningCount: 1,
      tempBanCount: 0,
      tempBanUntilMillis: 0,
      bannedByEmail: ADMIN_EMAIL,
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Admin CANNOT skip WARNING and create TEMPORARY or LIFELONG directly!
  await assertFails(
    adminDb.collection("banned_emails").doc(ALICE_EMAIL).set({
      bannedEmail: ALICE_EMAIL,
      reason: "Direct temp ban",
      banStage: "TEMPORARY",
      active: true,
      warningCount: 0,
      tempBanCount: 1,
      tempBanUntilMillis: Date.now() + 3600000,
      bannedByEmail: ADMIN_EMAIL,
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Stage 1: Admin issues WARNING first -> Alice sees warning notice AND keeps access
  await assertSucceeds(
    adminDb.collection("banned_emails").doc(ALICE_EMAIL).set({
      bannedEmail: ALICE_EMAIL,
      reason: "First warning",
      banStage: "WARNING",
      active: false,
      warningCount: 1,
      tempBanCount: 0,
      tempBanUntilMillis: 0,
      bannedByEmail: ADMIN_EMAIL,
      createdByUid: ADMIN_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("banned_emails").doc(ALICE_EMAIL).get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("catalog_items").doc("app_note_orb").get());

  // Admin CANNOT jump straight from WARNING to LIFELONG without a prior TEMPORARY ban!
  await assertFails(
    adminDb.collection("banned_emails").doc(ALICE_EMAIL).update({
      reason: "Skipped temp ban",
      banStage: "LIFELONG",
      active: true,
      warningCount: 1,
      tempBanCount: 0,
      tempBanUntilMillis: 0,
      updatedAt: new Date(Date.now() - 4000),
    })
  );

  // Stage 2: Admin escalates WARNING -> TEMPORARY ban -> Alice is BLOCKED across store & profile
  await assertSucceeds(
    adminDb.collection("banned_emails").doc(ALICE_EMAIL).update({
      reason: "Temp ban after warning",
      banStage: "TEMPORARY",
      active: true,
      warningCount: 1,
      tempBanCount: 1,
      tempBanUntilMillis: Date.now() + 3600000,
      updatedAt: new Date(Date.now() - 3500),
    })
  );
  await assertSucceeds(aliceDb.collection("banned_emails").doc(ALICE_EMAIL).get());
  await assertFails(aliceDb.collection("banned_emails").doc(BOB_EMAIL).get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("catalog_items").doc("app_note_orb").get());

  // Unbanned Bob CAN still browse catalog
  await assertSucceeds(bobDb.collection("catalog_items").doc("app_note_orb").get());

  // Stage 3: After temporary ban, admin CAN issue LIFELONG ban on repeat violation
  await assertSucceeds(
    adminDb.collection("banned_emails").doc(ALICE_EMAIL).update({
      reason: "Repeat violation -> lifelong ban",
      banStage: "LIFELONG",
      active: true,
      warningCount: 1,
      tempBanCount: 1,
      tempBanUntilMillis: 0,
      updatedAt: new Date(Date.now() - 2500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).get());

  // Non-admin CANNOT lift ban
  await assertFails(
    aliceDb.collection("banned_emails").doc(ALICE_EMAIL).update({
      banStage: "CLEARED",
      active: false,
      warningCount: 1,
      tempBanCount: 1,
      tempBanUntilMillis: 0,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Admin CAN lift ban and restore access, or delete record
  await assertSucceeds(
    adminDb.collection("banned_emails").doc(ALICE_EMAIL).update({
      banStage: "CLEARED",
      active: false,
      warningCount: 1,
      tempBanCount: 1,
      tempBanUntilMillis: 0,
      updatedAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("catalog_items").doc("app_note_orb").get());
  await assertSucceeds(adminDb.collection("banned_emails").doc(ALICE_EMAIL).delete());

  // Only manonith22m@gmail.com can list registered users directory; regular users cannot
  await assertSucceeds(adminDb.collection("users").get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});



