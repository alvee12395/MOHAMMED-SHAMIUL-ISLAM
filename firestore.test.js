const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_dhaka_123";
const BOB_UID = "bob_ctg_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validDonorPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    donorName: "Tanvir Ahmed",
    bloodGroup: "O+",
    division: "Dhaka",
    district: "Dhaka",
    area: "Dhanmondi",
    contactPhone: "+8801711223344",
    latitude: 23.7465,
    longitude: 90.3760,
    available: true,
    lastDonatedMonthsAgo: 5,
    donationCount: 4,
    country: "BD",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validHospitalPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    submittedByUid: uid,
    name: "Dhaka Medical College Hospital",
    hospitalType: "GOVERNMENT",
    division: "Dhaka",
    district: "Dhaka",
    area: "Shahbagh",
    address: "Secretariat Rd, Dhaka 1000",
    hotline: "02-55165088",
    latitude: 23.7258,
    longitude: 90.3976,
    icuAvailable: 4,
    icuTotal: 32,
    ccuAvailable: 6,
    ccuTotal: 24,
    generalAvailable: 42,
    generalTotal: 450,
    cabinAvailable: 3,
    cabinTotal: 20,
    oxygenSupply: "AVAILABLE",
    country: "BD",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validBloodRequestPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    patientLabel: "Emergency Cardiac Surgery",
    bloodGroup: "B+",
    bagsNeeded: 2,
    hospitalName: "BSMMU (PG Hospital)",
    division: "Dhaka",
    area: "Shahbagh",
    urgency: "CRITICAL",
    contactPhone: "+8801811998877",
    status: "OPEN",
    country: "BD",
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
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("blood_donors").where("country", "==", "BD").where("available", "==", true).get());
  await assertFails(unauthDb.collection("hospitals").where("country", "==", "BD").get());
  await assertFails(unauthDb.collection("blood_requests").where("status", "==", "OPEN").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("blood_donors").doc("donor_1").set(validDonorPayload(ALICE_UID)));
});

test("Users collection isolates private profiles strictly to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Rahman",
      email: "alice@example.com",
      preferredDivision: "Dhaka",
      preferredArea: "Dhanmondi",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      preferredArea: "Mirpur",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Blood donors: owner CRUD, filtered queries, and cross-user protections", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Mirrors RoktoShebaRepository.upsertMyDonorProfile() checking existing doc before first registration
  await assertSucceeds(aliceDb.collection("blood_donors").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("blood_donors").doc(ALICE_UID).get());

  // Valid create without @DocumentId `id`
  await assertSucceeds(
    aliceDb.collection("blood_donors").doc(ALICE_UID).set(validDonorPayload(ALICE_UID))
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("blood_donors").doc("donor_bad").set(validDonorPayload(ALICE_UID, { id: "donor_bad" }))
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("blood_donors").doc("donor_future").set(
      validDonorPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000), updatedAt: new Date(Date.now() + 60000) })
    )
  );

  // Aligned filtered list query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb.collection("blood_donors").where("country", "==", "BD").where("available", "==", true).get()
  );
  await assertFails(bobDb.collection("blood_donors").get());

  // Cross-user update/delete fails
  await assertFails(
    bobDb.collection("blood_donors").doc(ALICE_UID).update({
      available: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Owner partial update succeeds and preserves createdAt
  await assertSucceeds(
    aliceDb.collection("blood_donors").doc(ALICE_UID).update({
      available: false,
      note: "Available after 6 PM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Once unavailable, Bob cannot read or list Alice's paused donor card
  await assertFails(bobDb.collection("blood_donors").doc(ALICE_UID).get());
  // Owner can still query own profile
  await assertSucceeds(
    aliceDb.collection("blood_donors").where("userId", "==", ALICE_UID).get()
  );
});

test("Hospitals and bed_reports: live bed updates, bounds check, and orphan prevention", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("hospitals").doc("dmch_dhaka").set(validHospitalPayload(ALICE_UID))
  );

  // Filtered hospital query succeeds; unfiltered fails
  await assertSucceeds(bobDb.collection("hospitals").where("country", "==", "BD").get());
  await assertFails(bobDb.collection("hospitals").get());

  // Bob can submit community bed availability update (allowed fields only)
  await assertSucceeds(
    bobDb.collection("hospitals").doc("dmch_dhaka").update({
      icuAvailable: 2,
      ccuAvailable: 5,
      generalAvailable: 30,
      cabinAvailable: 2,
      oxygenSupply: "AVAILABLE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject bed count exceeding total
  await assertFails(
    bobDb.collection("hospitals").doc("dmch_dhaka").update({
      icuAvailable: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot alter hospital name or hotline
  await assertFails(
    bobDb.collection("hospitals").doc("dmch_dhaka").update({
      name: "Hijacked Hospital",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid bed_report referencing existing hospital succeeds
  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    bobDb.collection("bed_reports").doc("report_1").set({
      userId: BOB_UID,
      hospitalId: "dmch_dhaka",
      hospitalName: "Dhaka Medical College Hospital",
      reporterName: "Bob Karim",
      icuAvailable: 2,
      ccuAvailable: 5,
      generalAvailable: 30,
      cabinAvailable: 2,
      note: "Checked at emergency desk",
      country: "BD",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Orphaned bed_report referencing missing hospital fails
  await assertFails(
    bobDb.collection("bed_reports").doc("report_orphan").set({
      userId: BOB_UID,
      hospitalId: "nonexistent_hosp",
      hospitalName: "Ghost Hospital",
      reporterName: "Bob Karim",
      icuAvailable: 1,
      ccuAvailable: 1,
      generalAvailable: 5,
      cabinAvailable: 0,
      country: "BD",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Blood requests: terminal state locking once FULFILLED", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("blood_requests").doc("req_1").set(validBloodRequestPayload(ALICE_UID))
  );

  await assertSucceeds(
    bobDb.collection("blood_requests").where("status", "==", "OPEN").get()
  );

  // Owner marks request FULFILLED
  await assertSucceeds(
    aliceDb.collection("blood_requests").doc("req_1").update({
      status: "FULFILLED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Further updates after FULFILLED are locked
  await assertFails(
    aliceDb.collection("blood_requests").doc("req_1").update({
      bagsNeeded: 4,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
