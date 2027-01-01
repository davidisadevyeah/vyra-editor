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
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write cloud data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("communityPosts").where("category", "in", ["EDIT"]).get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("cloudProjects").doc("p1").set({
      userId: ALICE_UID,
      name: "Unauthorized",
      resolution: "1080x1920",
      fps: 60,
      durationMs: 5000,
      layerCount: 2,
      version: 1,
      shareEnabled: false,
      projectJson: "{}",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Cloud projects are strictly owner-isolated", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cloudProjects").doc("proj_1").set({
      userId: ALICE_UID,
      name: "Alice Edit",
      resolution: "1080x1920",
      fps: 60,
      durationMs: 12000,
      layerCount: 5,
      version: 1,
      shareEnabled: false,
      projectJson: "{\"name\":\"Alice Edit\"}",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("cloudProjects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cloudProjects").doc("proj_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("cloudProjects").get());
});

test("User profile cannot self-verify or spoof UID", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alicefx",
      verified: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      handle: "alicefx",
      bio: "Motion designer",
      verified: false,
      followersCount: 0,
      followingCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Community posts enforce query filter alignment & ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("communityPosts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "alicefx",
      title: "Velocity Breakdown",
      caption: "New curve edit",
      category: "EDIT",
      likesCount: 0,
      commentsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("communityPosts").where("category", "in", ["EDIT", "SHOWCASE", "TUTORIAL", "EXPERIMENT", "TEMPLATE"]).get()
  );
  await assertFails(bobDb.collection("communityPosts").get());
  await assertFails(bobDb.collection("communityPosts").doc("post_1").delete());
  await assertSucceeds(
    bobDb.collection("communityPosts").doc("post_1").update({ likesCount: 1, updatedAt: new Date(Date.now() - 500) })
  );
});

test("Collab projects restrict access to memberUids", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("collabProjects").doc("c_1").set({
      ownerId: ALICE_UID,
      ownerName: "Alice",
      title: "Shared Intro",
      memberUids: [ALICE_UID],
      version: 1,
      status: "ACTIVE",
      projectJson: "{}",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("collabProjects").doc("c_1").get());
  await assertSucceeds(aliceDb.collection("collabProjects").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(bobDb.collection("collabProjects").get());
});
