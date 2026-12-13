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
const ADMIN_UID = "admin_owner";
const ADMIN_EMAIL = "yhyalaoufi@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCreatePayload(uid, now = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    title: "My Global App",
    tagline: "Built in private space",
    prompt: "Build a global booking and calculator app",
    category: "Tools",
    iconKey: "checklist",
    accentHex: "#F97316",
    features: ["Booking", "Calculator", "QR Share"],
    htmlCode: "<!DOCTYPE html><html lang='en'><body><h1>Hello</h1></body></html>",
    appStateJson: "{}",
    favorite: false,
    runCount: 0,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read, list, or write /users/{uid}/apps or analytics", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("apps").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("apps")
      .doc("app_1")
      .set(validCreatePayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("analytics_global").doc("summary").get());
  await assertFails(unauthDb.collection("analytics_devices").get());
  await assertFails(unauthDb.collection("analytics_presence").get());
});

test("Owner can create, list, partially update, and delete in /users/{uid}/apps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const appRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("apps")
    .doc("app_1");

  await assertSucceeds(appRef.set(validCreatePayload(ALICE_UID)));

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("apps")
      .orderBy("updatedAt", "desc")
      .get()
  );

  await assertSucceeds(
    appRef.update({
      favorite: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    appRef.update({
      runCount: 1,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  await assertSucceeds(appRef.delete());
});

test("Viewer A can NEVER see or touch Viewer B apps or devices", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("apps")
      .doc("bob_app")
      .set(validCreatePayload(BOB_UID, now));
    await db.collection("analytics_devices").doc("dev_bob_1").set({
      userId: BOB_UID,
      deviceId: "dev_bob_1",
      countryCode: "DZ",
      countryName: "Algeria",
      languageCode: "ar-DZ",
      visitCount: 2,
      createdAt: now,
      lastSeenAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("apps").doc("bob_app").get()
  );
  await assertFails(
    aliceDb.collection("analytics_devices").doc("dev_bob_1").get()
  );
  await assertFails(aliceDb.collection("analytics_devices").get());
  await assertFails(aliceDb.collection("analytics_presence").get());
  await assertFails(aliceDb.collection("analytics_daily").get());
  await assertFails(aliceDb.collection("analytics_countries").get());
});

test("Email spoofing test: unverified admin email cannot list analytics collections", async () => {
  const spoofedDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(spoofedDb.collection("analytics_devices").get());
  await assertFails(spoofedDb.collection("analytics_presence").get());
  await assertFails(spoofedDb.collection("analytics_daily").get());
  await assertFails(spoofedDb.collection("analytics_countries").get());
});

test("Signed-in user can update analytics counters, own device/presence, and verified Admin can list all analytics", async () => {
  const now = new Date(Date.now() - 3000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("analytics_global").doc("summary").set({
      totalVisitors: 1,
      totalUsers: 1,
      totalAppsCreated: 0,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("analytics_global").doc("summary").update({
      totalVisitors: 2,
      totalAppsCreated: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot decrease counter
  await assertFails(
    aliceDb.collection("analytics_global").doc("summary").update({
      totalVisitors: 0,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("analytics_devices").doc("dev_alice_1").set({
      userId: ALICE_UID,
      deviceId: "dev_alice_1",
      countryCode: "US",
      countryName: "USA",
      languageCode: "en-US",
      visitCount: 1,
      createdAt: now,
      lastSeenAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("analytics_daily").doc("2026-12-12").set({
      dayKey: "2026-12-12",
      visitors: 1,
      appsCreated: 0,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("analytics_countries").doc("US").set({
      countryCode: "US",
      countryName: "USA",
      visitors: 1,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("analytics_presence").doc("dev_alice_1").set({
      userId: ALICE_UID,
      deviceId: "dev_alice_1",
      countryCode: "US",
      lastActiveAt: now,
    })
  );

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(adminDb.collection("analytics_global").doc("summary").get());
  await assertSucceeds(adminDb.collection("analytics_devices").get());
  await assertSucceeds(adminDb.collection("analytics_daily").get());
  await assertSucceeds(adminDb.collection("analytics_countries").get());
  await assertSucceeds(adminDb.collection("analytics_presence").get());
});
