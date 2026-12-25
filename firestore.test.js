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
const ADMIN_EMAIL = "nayakjitu986@gmail.com";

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

test("Unauthenticated users cannot read catalog or write customer records", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("courses").where("published", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("orders").get());
});

test("Admin email verification gates course publishing", async () => {
  const spoofedAdmin = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const realAdmin = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const customer = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  const coursePayload = (uid) => ({
    title: "Technical SEO Playbook",
    subtitle: "Rank higher with structured site architecture",
    category: "SEO",
    priceUsd: 49.0,
    pageCount: 142,
    fileSizeMb: 18.4,
    edition: "2026 Edition",
    rating: 4.9,
    description: "Comprehensive technical SEO workbook covering crawl budgets, schema, and Core Web Vitals.",
    modules: ["Crawl Architecture", "Schema Markup", "Core Web Vitals"],
    coverKey: "seo",
    featured: true,
    published: true,
    authorName: "Jitu Nayak",
    createdByUid: uid,
    createdAt: now,
    updatedAt: now,
  });

  await assertFails(spoofedAdmin.collection("courses").doc("course_seo").set(coursePayload("spoof_uid")));
  await assertFails(customer.collection("courses").doc("course_seo").set(coursePayload(ALICE_UID)));
  await assertSucceeds(realAdmin.collection("courses").doc("course_seo").set(coursePayload("admin_uid")));

  // Query aligned with client filter succeeds; unfiltered fails for customer
  await assertSucceeds(customer.collection("courses").where("published", "==", true).get());
  await assertFails(customer.collection("courses").get());
});

test("Customer profile, order, download link, and email delivery isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Growth",
      email: "alice@example.com",
      deliveryEmail: "alice@example.com",
      companyName: "Alice Studio",
      autoEmailReceipts: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").set({
      userId: ALICE_UID,
      orderNumber: "JD-2026-1001",
      courseId: "seo_mastery",
      courseTitle: "SEO Authority Blueprint",
      courseCategory: "SEO",
      coverKey: "seo",
      pageCount: 164,
      amountSubtotal: 49.0,
      discountAmount: 9.8,
      amountTotal: 39.2,
      promoCode: "JITU20",
      paymentMethod: "CARD",
      paymentLast4: "4242",
      gatewayRef: "sbx_tx_123456",
      paymentMode: "SANDBOX_TEST",
      status: "PAID",
      recipientEmail: "alice@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("downloads").doc("dl_1").set({
      userId: ALICE_UID,
      orderId: "order_1",
      orderNumber: "JD-2026-1001",
      courseId: "seo_mastery",
      courseTitle: "SEO Authority Blueprint",
      coverKey: "seo",
      fileName: "seo_authority_blueprint.pdf",
      secureToken: "tok_abcdef1234567890",
      secureUrl: "https://downloads.jitudigital.com/s/tok_abcdef1234567890",
      downloadCount: 0,
      maxDownloads: 5,
      expiresAtEpochMs: Date.now() + 86400000,
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid download count increment by +1
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("downloads").doc("dl_1").update({
      downloadCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & cross-user read
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("downloads").doc("dl_1").update({
      maxDownloads: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("downloads").doc("dl_1").get());

  // Rotate token succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("downloads").doc("dl_1").update({
      secureToken: "tok_rotated999999999",
      secureUrl: "https://downloads.jitudigital.com/s/tok_rotated999999999",
      expiresAtEpochMs: Date.now() + 172800000,
      status: "ACTIVE",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Automated email delivery log creation succeeds; immutable thereafter
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("emailDeliveries").doc("em_1").set({
      userId: ALICE_UID,
      orderId: "order_1",
      orderNumber: "JD-2026-1001",
      courseTitle: "SEO Authority Blueprint",
      recipientEmail: "alice@example.com",
      senderEmail: "delivery@jitudigital.com",
      subject: "Your Jitu Digital PDF: SEO Authority Blueprint",
      bodyPreview: "Thank you for your order JD-2026-1001. Your secure download link is ready.",
      secureUrl: "https://downloads.jitudigital.com/s/tok_abcdef1234567890",
      deliveryStatus: "DELIVERED",
      attemptNumber: 1,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("emailDeliveries").doc("em_1").update({
      deliveryStatus: "RESENT",
    })
  );
});

test("Rejects @DocumentId key injection and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("bm_1").set({
      id: "bm_1",
      userId: ALICE_UID,
      courseId: "seo_mastery",
      courseTitle: "SEO Authority Blueprint",
      priceUsd: 49.0,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("bm_2").set({
      userId: ALICE_UID,
      courseId: "seo_mastery",
      courseTitle: "SEO Authority Blueprint",
      priceUsd: 49.0,
      createdAt: new Date(Date.now() + 60000),
    })
  );
});
