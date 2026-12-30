const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DONOR_UID = "donor_alice";
const RECEIVER_UID = "ngo_bob";
const OTHER_UID = "stranger_carol";
const ADMIN_EMAIL = "ssshindedharashiv@gmail.com";
const SECOND_ADMIN_EMAIL = "vishwasshinde558@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Alice Kitchen",
    organizationName: "Green Bowl Bistro",
    role: "DONOR",
    donorType: "RESTAURANT",
    phone: "+1 555 010 2030",
    city: "Pune",
    address: "12 MG Road",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validListing(donorId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    donorId,
    donorName: "Green Bowl Bistro",
    donorType: "RESTAURANT",
    title: "Fresh Veg Pulao & Dal",
    description: "Cooked at 6 PM, packed in sealed food-grade trays.",
    category: "COOKED_MEALS",
    quantityLabel: "25 meal boxes",
    servings: 25,
    location: "MG Road, Gate 2",
    availabilityWindow: "Today, 7:00 PM - 10:00 PM",
    dietaryType: "VEG",
    status: "AVAILABLE",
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(DONOR_UID).get());
  await assertFails(db.collection("users").doc(DONOR_UID).set(validProfile(DONOR_UID)));
  await assertFails(db.collection("food_listings").where("status", "==", "AVAILABLE").get());
  await assertFails(db.collection("food_listings").doc("list_1").set(validListing(DONOR_UID)));
});

test("User profile PII is isolated to owner and verified admin", async () => {
  const donorDb = testEnv.authenticatedContext(DONOR_UID).firestore();
  const receiverDb = testEnv.authenticatedContext(RECEIVER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const secondAdminDb = testEnv
    .authenticatedContext("admin_uid_2", { email: SECOND_ADMIN_EMAIL, email_verified: true })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const spoofSecondAdminDb = testEnv
    .authenticatedContext("spoof_uid_2", { email: SECOND_ADMIN_EMAIL, email_verified: false })
    .firestore();

  await assertSucceeds(donorDb.collection("users").doc(DONOR_UID).set(validProfile(DONOR_UID)));
  await assertSucceeds(donorDb.collection("users").doc(DONOR_UID).get());

  // Cross-user read & list denied
  await assertFails(receiverDb.collection("users").doc(DONOR_UID).get());
  await assertFails(receiverDb.collection("users").get());

  // Unverified spoofed admin emails denied
  await assertFails(spoofAdminDb.collection("users").get());
  await assertFails(spoofSecondAdminDb.collection("users").get());

  // Verified admins allowed
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(secondAdminDb.collection("users").get());

  // Shadow field injection denied
  await assertFails(
    donorDb.collection("users").doc(DONOR_UID).update({ isAdmin: true, updatedAt: new Date(Date.now() - 500) })
  );

  // Immutable field mutation denied
  await assertFails(
    donorDb.collection("users").doc(DONOR_UID).update({
      userId: RECEIVER_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Food listing lifecycle: AVAILABLE -> REQUESTED -> COLLECTED enforced strictly", async () => {
  const donorDb = testEnv.authenticatedContext(DONOR_UID).firestore();
  const receiverDb = testEnv.authenticatedContext(RECEIVER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Donor cannot inject @DocumentId `id` field
  await assertFails(
    donorDb.collection("food_listings").doc("bad_id").set({
      ...validListing(DONOR_UID),
      id: "bad_id",
    })
  );

  // Donor cannot create listing with future timestamp
  await assertFails(
    donorDb.collection("food_listings").doc("future_ts").set({
      ...validListing(DONOR_UID),
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Donor creates valid AVAILABLE listing
  await assertSucceeds(
    donorDb.collection("food_listings").doc("meal_1").set(validListing(DONOR_UID))
  );

  // Donor can edit listing while AVAILABLE
  await assertSucceeds(
    donorDb.collection("food_listings").doc("meal_1").update({
      title: "Fresh Veg Pulao, Dal & Salad",
      servings: 30,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Donor cannot request their own listing
  await assertFails(
    donorDb.collection("food_listings").doc("meal_1").update({
      status: "REQUESTED",
      requestedByUid: DONOR_UID,
      requestedByName: "Self",
      requestedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Receiver requests AVAILABLE listing -> REQUESTED
  await assertSucceeds(
    receiverDb.collection("food_listings").doc("meal_1").update({
      status: "REQUESTED",
      requestedByUid: RECEIVER_UID,
      requestedByName: "Hope Shelter NGO",
      requestNote: "Picking up in 20 minutes",
      requestedAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Stranger cannot hijack or mark collected
  await assertFails(
    strangerDb.collection("food_listings").doc("meal_1").update({
      status: "COLLECTED",
      collectedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Donor cannot delete once REQUESTED
  await assertFails(donorDb.collection("food_listings").doc("meal_1").delete());

  // Requester marks REQUESTED -> COLLECTED
  await assertSucceeds(
    receiverDb.collection("food_listings").doc("meal_1").update({
      status: "COLLECTED",
      collectedAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Terminal state lock: non-admin cannot mutate COLLECTED listing
  await assertFails(
    donorDb.collection("food_listings").doc("meal_1").update({
      title: "Tampered after collection",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Admin can override/correct collected listing
  await assertSucceeds(
    adminDb.collection("food_listings").doc("meal_1").update({
      title: "Fresh Veg Pulao (Verified)",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Client query alignment: scoped queries succeed and unfiltered list fails for non-admin", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("food_listings").doc("avail_1").set(validListing(DONOR_UID));
    await db.collection("food_listings").doc("req_1").set({
      ...validListing(DONOR_UID),
      status: "REQUESTED",
      requestedByUid: RECEIVER_UID,
      requestedByName: "Hope NGO",
      requestedAt: new Date(Date.now() - 1500),
    });
  });

  const donorDb = testEnv.authenticatedContext(DONOR_UID).firestore();
  const receiverDb = testEnv.authenticatedContext(RECEIVER_UID).firestore();
  const strangerDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext("admin_uid", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Exact Kotlin repository queries
  await assertSucceeds(
    strangerDb.collection("food_listings").where("status", "==", "AVAILABLE").get()
  );
  await assertSucceeds(
    donorDb.collection("food_listings").where("donorId", "==", DONOR_UID).get()
  );
  await assertSucceeds(
    receiverDb.collection("food_listings").where("requestedByUid", "==", RECEIVER_UID).get()
  );

  // Unfiltered list denied for non-admin
  await assertFails(strangerDb.collection("food_listings").get());

  // Unfiltered list allowed for verified admin
  await assertSucceeds(adminDb.collection("food_listings").get());
});
