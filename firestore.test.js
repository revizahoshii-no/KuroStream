const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_kuro_123";
const BOB_UID = "bob_kuro_456";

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

test("Unauthenticated user: denied from all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("series")
      .doc("jade-sovereign-ascension")
      .collection("comments")
      .where("seriesId", "==", "jade-sovereign-ascension")
      .get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      xp: 9999,
      level: 50,
      rankTitle: "Kaisar Langit",
      episodesWatchedCount: 0,
      likesCount: 0,
      commentsCount: 0,
      subscriptionsCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("UserProfile: owner create, partial XP update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Kuro",
      xp: 0,
      level: 1,
      rankTitle: "Murid Sekte",
      episodesWatchedCount: 0,
      likesCount: 0,
      commentsCount: 0,
      subscriptionsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial update on XP & level works while createdAt is preserved
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 25,
      level: 1,
      rankTitle: "Murid Sekte",
      episodesWatchedCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject mutating immutable createdAt or injecting ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      xp: 5000,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Likes, Subscriptions & WatchHistory: owner CRUD and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Like
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("likes")
      .doc("jade-sovereign-ascension")
      .set({
        userId: ALICE_UID,
        seriesId: "jade-sovereign-ascension",
        seriesTitle: "Jade Sovereign: Ascension",
        category: "DONGHUA",
        createdAt: now,
      })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("likes").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("likes").get()
  );

  // Subscription
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscriptions")
      .doc("cyber-katana-zero")
      .set({
        userId: ALICE_UID,
        seriesId: "cyber-katana-zero",
        seriesTitle: "Cyber Katana: Neo Edo",
        category: "ANIME",
        totalEpisodes: 4,
        notifyNewEpisode: true,
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscriptions")
      .doc("cyber-katana-zero")
      .update({
        notifyNewEpisode: false,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Watch History
  const epKey = "cyber-katana-zero_cyber-katana-zero_ep_1";
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("watchHistory")
      .doc(epKey)
      .set({
        userId: ALICE_UID,
        seriesId: "cyber-katana-zero",
        episodeId: "cyber-katana-zero_ep_1",
        episodeNumber: 1,
        seriesTitle: "Cyber Katana: Neo Edo",
        episodeTitle: "Hujan Merah di Shibuya Bawah",
        positionMs: 12000,
        durationMs: 60000,
        completed: false,
        xpAwarded: false,
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("watchHistory")
      .doc(epKey)
      .update({
        positionMs: 60000,
        durationMs: 60000,
        completed: true,
        xpAwarded: true,
        updatedAt: new Date(Date.now() - 500),
      })
  );
});

test("Series Comments: filtered list query succeeds (even when empty), unfiltered fails, owner-only delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const seriesId = "jade-sovereign-ascension";
  const now = new Date(Date.now() - 5000);

  // Filtered query succeeds even when empty
  await assertSucceeds(
    aliceDb
      .collection("series")
      .doc(seriesId)
      .collection("comments")
      .where("seriesId", "==", seriesId)
      .get()
  );

  // Unfiltered query on comments must fail
  await assertFails(
    aliceDb.collection("series").doc(seriesId).collection("comments").get()
  );

  // Alice creates a valid comment
  await assertSucceeds(
    aliceDb
      .collection("series")
      .doc(seriesId)
      .collection("comments")
      .doc("comment_1")
      .set({
        userId: ALICE_UID,
        seriesId: seriesId,
        episodeNumber: 1,
        authorName: "Alice Kuro",
        authorLevel: 2,
        authorRank: "Murid Sekte",
        text: "Keren banget adegan pedang giok di episode 1!",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Bob can read Alice's comment with filtered query
  await assertSucceeds(
    bobDb
      .collection("series")
      .doc(seriesId)
      .collection("comments")
      .where("seriesId", "==", seriesId)
      .get()
  );

  // Bob cannot delete Alice's comment
  await assertFails(
    bobDb
      .collection("series")
      .doc(seriesId)
      .collection("comments")
      .doc("comment_1")
      .delete()
  );

  // Reject oversized comment (> 500 chars) and future timestamp
  await assertFails(
    bobDb
      .collection("series")
      .doc(seriesId)
      .collection("comments")
      .doc("comment_2")
      .set({
        userId: BOB_UID,
        seriesId: seriesId,
        authorName: "Bob",
        authorLevel: 1,
        authorRank: "Murid Sekte",
        text: "x".repeat(501),
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertFails(
    bobDb
      .collection("series")
      .doc(seriesId)
      .collection("comments")
      .doc("comment_3")
      .set({
        userId: BOB_UID,
        seriesId: seriesId,
        authorName: "Bob",
        authorLevel: 1,
        authorRank: "Murid Sekte",
        text: "Future timestamp attack",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Alice can delete her own comment
  await assertSucceeds(
    aliceDb
      .collection("series")
      .doc(seriesId)
      .collection("comments")
      .doc("comment_1")
      .delete()
  );
});
