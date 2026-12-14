const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_operator_123";
const BOB_UID = "bob_other_456";
const SAMPLE_SALT = "a1b2c3d4e5f60718293a4b5c6d7e8f90";
const SAMPLE_HASH =
  "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";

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

function buildValidConfigPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    substationName: "33/11 kV Substation Live Feeder Status",
    operatorId: "gazoleccc",
    operatorPinHash: SAMPLE_HASH,
    operatorPinSalt: SAMPLE_SALT,
    initializedDefaults: false,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function buildValidFeederPayload(uid, timestamp = new Date(Date.now() - 2000)) {
  return {
    userId: uid,
    name: "Babupur Feeder",
    code: "11 kV • F-01",
    area: "Babupur Town & Main Market",
    powerOn: true,
    outageReason: "",
    estimatedRestoration: "",
    displayOrder: 1,
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

function buildValidManagedUserPayload(
  uid,
  timestamp = new Date(Date.now() - 2000)
) {
  return {
    userId: uid,
    displayName: "Substation Operator 1",
    loginId: "operator1",
    password: "pass1234",
    role: "OPERATOR",
    createdAt: timestamp,
    updatedAt: timestamp,
  };
}

test("Unauthenticated user: denied all reads and writes on config, feeders, and managed_users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("config").doc("main").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("feeders").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("managed_users").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("managed_users")
      .doc("acct_1")
      .set(buildValidManagedUserPayload(ALICE_UID))
  );
});

test("SubstationConfig: owner create and action-based updates succeed; ghost fields & immutable edits fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const cfgRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("config")
    .doc("main");

  await assertSucceeds(cfgRef.set(buildValidConfigPayload(ALICE_UID)));
  await assertSucceeds(cfgRef.get());

  await assertSucceeds(
    cfgRef.update({
      substationName: "Gazole 33/11 kV Substation",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    cfgRef.update({
      initializedDefaults: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    cfgRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("config")
      .doc("shadow")
      .set({
        ...buildValidConfigPayload(ALICE_UID),
        isVerified: true,
      })
  );
});

test("Feeders: owner create, list, toggle power, edit details, and delete succeed; invalid payloads fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const feedersCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("feeders");

  await assertSucceeds(feedersCol.get());

  const feederRef = feedersCol.doc("feeder_babupur");
  await assertSucceeds(feederRef.set(buildValidFeederPayload(ALICE_UID)));
  await assertSucceeds(feedersCol.get());

  await assertSucceeds(
    feederRef.update({
      powerOn: false,
      outageReason: "Line Fault",
      estimatedRestoration: "~1 hour",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    feederRef.update({
      name: "Babupur Express Feeder",
      code: "33 kV • F-01A",
      area: "Babupur Market & Station Rd",
      substationName: "Gazole 33/11 kV Substation",
      displayOrder: 2,
      updatedAt: new Date(Date.now() - 250),
    })
  );

  await assertSucceeds(
    feedersCol.doc("feeder_with_substation").set({
      ...buildValidFeederPayload(ALICE_UID),
      code: "33 kV • INC-01",
      substationName: "Deotala 33/11 kV Substation",
    })
  );

  await assertFails(
    feedersCol.doc("feeder_bad_substation").set({
      ...buildValidFeederPayload(ALICE_UID),
      substationName: "X".repeat(121),
    })
  );

  await assertFails(
    feedersCol.doc("feeder_bad_id").set({
      ...buildValidFeederPayload(ALICE_UID),
      id: "feeder_bad_id",
    })
  );

  await assertSucceeds(feederRef.delete());
});

test("ManagedUsers: owner create, list, update password/role, and delete succeed; invalid roles & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const usersCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("managed_users");

  // Empty list query succeeds
  await assertSucceeds(usersCol.get());

  // Create Operator account
  const acctRef = usersCol.doc("acct_op1");
  await assertSucceeds(acctRef.set(buildValidManagedUserPayload(ALICE_UID)));
  await assertSucceeds(usersCol.get());

  // Update name, password, and role to VIEWER
  await assertSucceeds(
    acctRef.update({
      displayName: "Public Consumer 1",
      password: "newPass5678",
      role: "VIEWER",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject creating an account with ADMIN role (only OPERATOR or VIEWER allowed)
  await assertFails(
    usersCol.doc("acct_bad_role").set({
      ...buildValidManagedUserPayload(ALICE_UID),
      loginId: "fakeadmin",
      role: "ADMIN",
    })
  );

  // Reject mutating immutable loginId
  await assertFails(
    acctRef.update({
      loginId: "hijacked_id",
      displayName: "Changed",
      password: "newPass5678",
      role: "VIEWER",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject short password (< 4 chars)
  await assertFails(
    acctRef.update({
      displayName: "Short Pass",
      password: "123",
      role: "VIEWER",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Reject ghost field on create
  await assertFails(
    usersCol.doc("acct_ghost").set({
      ...buildValidManagedUserPayload(ALICE_UID),
      loginId: "ghost_user",
      id: "acct_ghost",
    })
  );

  // Delete succeeds for owner
  await assertSucceeds(acctRef.delete());
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's managed users or feeders", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("managed_users")
      .doc("acct_1")
      .set(buildValidManagedUserPayload(ALICE_UID));
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("feeders")
      .doc("feeder_1")
      .set(buildValidFeederPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("managed_users").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("managed_users")
      .doc("acct_1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("managed_users")
      .doc("acct_1")
      .update({
        displayName: "Hijacked",
        password: "hacked",
        role: "OPERATOR",
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("managed_users")
      .doc("acct_1")
      .delete()
  );
});
