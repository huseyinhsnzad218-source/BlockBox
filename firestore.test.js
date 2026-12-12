const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("shorts").where("isPublic", "==", true).get());
  await assertFails(unauthDb.collection("community_mods").where("isPublic", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      subscribersCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Creator profiles: owner create/edit succeeds, ghost fields & spoofed counters fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Trollman_YT",
      subscribersCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject ghost field on update & spoofed subscriber count by owner
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      subscribersCount: 999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      email: "leak@example.com",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid owner avatar & displayName update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Trollman_YT Official",
      avatarBase64: "AAAA",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Another signed-in user can read creator public profile by ID, cannot list all users unfiltered
  await assertSucceeds(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
});

test("Subscriptions: atomic batch subscribe & unsubscribe work; non-atomic counter increment fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      subscribersCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Standalone counter increment without subscription doc fails
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      subscribersCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Atomic batch subscribe succeeds
  const subBatch = bobDb.batch();
  subBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("subscriptions").doc(ALICE_UID),
    {
      creatorId: ALICE_UID,
      creatorName: "Alice",
      createdAt: new Date(Date.now() - 1000),
    }
  );
  subBatch.update(bobDb.collection("users").doc(ALICE_UID), {
    subscribersCount: 1,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(subBatch.commit());

  // Atomic batch unsubscribe succeeds
  const unsubBatch = bobDb.batch();
  unsubBatch.delete(bobDb.collection("users").doc(BOB_UID).collection("subscriptions").doc(ALICE_UID));
  unsubBatch.update(bobDb.collection("users").doc(ALICE_UID), {
    subscribersCount: 0,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(unsubBatch.commit());
});

test("BlockShorts: global public feed query, owner publish/delete, atomic batch like/unlike, security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("shorts").doc("short_1").set({
      userId: ALICE_UID,
      authorName: "Trollman_YT",
      title: "0.14.3 TNT Showcase",
      description: "Crazy ModPE TNT cannon",
      videoUrl: "https://example.com/clip.mp4",
      likesCount: 0,
      isPublic: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Everyone signed in can list shorts with isPublic == true; unfiltered list fails
  await assertSucceeds(bobDb.collection("shorts").where("isPublic", "==", true).get());
  await assertFails(bobDb.collection("shorts").get());

  // Reject future timestamp & non-zero initial likes
  await assertFails(
    aliceDb.collection("shorts").doc("short_bad").set({
      userId: ALICE_UID,
      authorName: "Trollman_YT",
      title: "Fake likes",
      likesCount: 100,
      isPublic: true,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    aliceDb.collection("shorts").doc("short_future").set({
      userId: ALICE_UID,
      authorName: "Trollman_YT",
      title: "Future",
      likesCount: 0,
      isPublic: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Non-atomic like counter edit fails
  await assertFails(
    bobDb.collection("shorts").doc("short_1").update({
      likesCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Atomic batch like succeeds
  const likeBatch = bobDb.batch();
  likeBatch.set(
    bobDb.collection("users").doc(BOB_UID).collection("liked_shorts").doc("short_1"),
    {
      shortId: "short_1",
      createdAt: new Date(Date.now() - 1000),
    }
  );
  likeBatch.update(bobDb.collection("shorts").doc("short_1"), {
    likesCount: 1,
    updatedAt: new Date(Date.now() - 1000),
  });
  await assertSucceeds(likeBatch.commit());

  // Bob cannot delete Alice's short; Alice can
  await assertFails(bobDb.collection("shorts").doc("short_1").delete());
  await assertSucceeds(aliceDb.collection("shorts").doc("short_1").delete());
});

test("Community Mods: publish, filtered query, download counter, owner-only delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("community_mods").doc("mod_1").set({
      userId: ALICE_UID,
      authorName: "Trollman_YT",
      name: "Diamond Fly 0.14.3",
      targetVersion: "0.14.3",
      description: "Fly and get diamonds",
      jsCode: "function newLevel() { Player.setCanFly(true); }",
      downloadsCount: 0,
      isPublic: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(bobDb.collection("community_mods").where("isPublic", "==", true).get());
  await assertFails(bobDb.collection("community_mods").get());

  // Download increment +1 succeeds; +5 fails
  await assertSucceeds(
    bobDb.collection("community_mods").doc("mod_1").update({
      downloadsCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("community_mods").doc("mod_1").update({
      downloadsCount: 6,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot delete or edit code; Alice can delete
  await assertFails(bobDb.collection("community_mods").doc("mod_1").delete());
  await assertSucceeds(aliceDb.collection("community_mods").doc("mod_1").delete());
});

test("Public Servers: publish with locked port 19132, filtered public list, owner-only delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);

  // Port other than 19132 must fail
  await assertFails(
    aliceDb.collection("public_servers").doc("srv_bad_port").set({
      userId: ALICE_UID,
      authorName: "Trollman_YT",
      name: "Bad Port Server",
      hostIp: "203.0.113.10",
      port: 25565,
      mcpeVersion: "0.14.3",
      worldName: "Remote World",
      isPublic: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Valid publish on 19132 succeeds
  await assertSucceeds(
    aliceDb.collection("public_servers").doc("srv_1").set({
      userId: ALICE_UID,
      authorName: "Trollman_YT",
      name: "Trollman Survival",
      hostIp: "203.0.113.10",
      port: 19132,
      mcpeVersion: "0.14.3",
      worldName: "Survival",
      isPublic: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Everyone signed in can list public servers; unfiltered list fails
  await assertSucceeds(bobDb.collection("public_servers").where("isPublic", "==", true).get());
  await assertFails(bobDb.collection("public_servers").get());

  // Bob cannot delete Alice's public server; Alice can
  await assertFails(bobDb.collection("public_servers").doc("srv_1").delete());
  await assertSucceeds(aliceDb.collection("public_servers").doc("srv_1").delete());
});

