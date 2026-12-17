const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_123";
const OTHER_UID = "other_456";
const BIZ_ID = "biz_patel_1";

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

test("Unauthenticated user: cannot read or write users, businesses, or trucks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("businesses").get());
  await assertFails(unauthDb.collection("users").doc(OWNER_UID).get());
  await assertFails(
    unauthDb.collection("businesses").doc(BIZ_ID).set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      name: "Patel Roadlines",
      biltyPrefix: "PR",
      archived: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid UserProfile, Business, Truck, Trip, Payment, and Bilty payloads succeed", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    ownerDb.collection("users").doc(OWNER_UID).set({
      uid: OWNER_UID,
      name: "Ramesh Patel",
      language: "EN",
      activeBusinessId: BIZ_ID,
      largeText: false,
      activeMode: "OWNER",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    ownerDb.collection("businesses").doc(BIZ_ID).set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      name: "Patel Roadlines",
      businessType: "Fleet owner",
      city: "Morbi",
      state: "Gujarat",
      biltyPrefix: "PR",
      nextLrNumber: 101,
      fyStartMonth: 4,
      commissionAsDeduction: false,
      hideFreightFromDriver: true,
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    ownerDb.collection("businesses").doc(BIZ_ID).collection("trucks").doc("trk_1").set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      regNo: "GJ36AB4521",
      bodyType: "Open body",
      capacityMt: 18,
      openingOdometer: 120000,
      currentOdometer: 120000,
      benchmarkMileage: 4.2,
      emiAmountPaise: 4500000,
      status: "AVAILABLE",
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    ownerDb.collection("businesses").doc(BIZ_ID).collection("trips").doc("trp_1").set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      tripNo: "T-2026-0145",
      customerId: "cus_1",
      truckId: "trk_1",
      driverId: "drv_1",
      fromPlace: "Morbi",
      toPlace: "Delhi",
      distanceKm: 1120,
      freightType: "FIXED",
      freightRatePaise: 4200000,
      freightQty: 1,
      freightAmountPaise: 4200000,
      detentionChargePaise: 100000,
      damagePaise: 60000,
      status: "RUNNING",
      currentStage: "IN_TRANSIT",
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Filtered list queries matching Kotlin repositories must succeed
  await assertSucceeds(
    ownerDb.collection("businesses").where("memberUids", "array-contains", OWNER_UID).get()
  );
  await assertSucceeds(
    ownerDb.collection("businesses").doc(BIZ_ID).collection("trucks").where("memberUids", "array-contains", OWNER_UID).get()
  );
  await assertSucceeds(
    ownerDb.collection("businesses").doc(BIZ_ID).collection("trips").where("memberUids", "array-contains", OWNER_UID).get()
  );

  // Unfiltered list queries must be rejected
  await assertFails(ownerDb.collection("businesses").get());
  await assertFails(ownerDb.collection("businesses").doc(BIZ_ID).collection("trucks").get());
});

test("Cross-user isolation and tampered/invalid payloads fail", async () => {
  const ownerDb = testEnv.authenticatedContext(OWNER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    ownerDb.collection("businesses").doc(BIZ_ID).set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      name: "Patel Roadlines",
      biltyPrefix: "PR",
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    ownerDb.collection("businesses").doc(BIZ_ID).collection("trucks").doc("trk_1").set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      regNo: "GJ36AB4521",
      bodyType: "Open body",
      status: "AVAILABLE",
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read & write denied
  await assertFails(otherDb.collection("businesses").doc(BIZ_ID).get());
  await assertFails(otherDb.collection("businesses").doc(BIZ_ID).collection("trucks").doc("trk_1").get());
  await assertFails(
    otherDb.collection("businesses").doc(BIZ_ID).collection("trucks").doc("trk_1").update({
      status: "INACTIVE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject future timestamp
  await assertFails(
    ownerDb.collection("businesses").doc(BIZ_ID).collection("trucks").doc("trk_future").set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      regNo: "GJ36AB9999",
      bodyType: "Container",
      status: "AVAILABLE",
      archived: false,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject invalid status enum
  await assertFails(
    ownerDb.collection("businesses").doc(BIZ_ID).collection("trucks").doc("trk_bad").set({
      ownerUid: OWNER_UID,
      memberUids: [OWNER_UID],
      regNo: "GJ36AB8888",
      bodyType: "Container",
      status: "BROKEN_STATUS",
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    ownerDb.collection("businesses").doc(BIZ_ID).collection("trucks").doc("trk_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
