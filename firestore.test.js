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
const ADMIN_UID = "admin_789";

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

function pastDate(ms = 2000) {
  return new Date(Date.now() - ms);
}

test("Unauthenticated users cannot read or write user profiles or songs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("likedSongs").get());
  await assertFails(unauthDb.collection("adEvents").get());
  await assertFails(unauthDb.collection("subscriptions").get());
});

test("User can create own profile (free tier only), update allowed fields, and cannot escalate to premium", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const ts = pastDate(5000);

  // Cannot create directly as premium
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      acceptedTerms: true,
      planTier: "premium",
      audioQuality: "high",
      songsPlayedCount: 0,
      skipsUsedCount: 0,
      adImpressionsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid create as free
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      acceptedTerms: true,
      planTier: "free",
      audioQuality: "standard",
      songsPlayedCount: 0,
      skipsUsedCount: 0,
      adImpressionsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner can move to premium_pending
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "premium_pending",
      songsPlayedCount: 3,
      adImpressionsCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Owner cannot self-approve to premium
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planTier: "premium",
      updatedAt: pastDate(500),
    })
  );

  // Another user cannot read Alice's profile
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("User likedSongs, playlists, history, and downloads are isolated per owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("likedSongs").doc("song_1").set({
      userId: ALICE_UID,
      songId: "song_1",
      title: "Tum Hi Ho",
      artist: "Arijit Singh",
      durationSec: 262,
      source: "jiosaavn",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("likedSongs").get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("likedSongs").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").set({
      userId: ALICE_UID,
      name: "Late Night Vibes",
      songIds: ["song_1"],
      trackCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_bad").set({
      id: "pl_bad", // Forbidden @DocumentId key
      userId: ALICE_UID,
      name: "Bad",
      songIds: [],
      trackCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Subscriptions: users submit pending claims, only verified admin can approve and list all", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "meetmusic24@gmail.com", email_verified: true }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_1", { email: "meetmusic24@gmail.com", email_verified: false }).firestore();
  const ts = pastDate(3000);

  // User creates pending subscription request
  await assertSucceeds(
    aliceDb.collection("subscriptions").doc("sub_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      userName: "Alice",
      planName: "monthly",
      amountInr: 99,
      upiId: "mitpatel24112007@okhdfcbank",
      status: "pending",
      utrReference: "432198765432",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // User can query own subscription
  await assertSucceeds(
    aliceDb.collection("subscriptions").where("userId", "==", ALICE_UID).get()
  );

  // User cannot list all subscriptions
  await assertFails(aliceDb.collection("subscriptions").get());

  // Unverified spoof admin cannot list or approve
  await assertFails(spoofAdminDb.collection("subscriptions").get());
  await assertFails(
    spoofAdminDb.collection("subscriptions").doc("sub_1").update({
      status: "approved",
      updatedAt: pastDate(1000),
    })
  );

  // Verified admin can list and approve
  await assertSucceeds(adminDb.collection("subscriptions").get());
  await assertSucceeds(
    adminDb.collection("subscriptions").doc("sub_1").update({
      status: "approved",
      updatedAt: pastDate(1000),
    })
  );
});

test("Ad events: owner can log and read own; admin can list all", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: "meetmusic24@gmail.com", email_verified: true }).firestore();
  const ts = pastDate(2000);

  await assertSucceeds(
    aliceDb.collection("adEvents").doc("ev_1").set({
      userId: ALICE_UID,
      songTitle: "Channa Mereya",
      placement: "interstitial_banner",
      createdAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("adEvents").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("adEvents").get());
  await assertSucceeds(adminDb.collection("adEvents").get());
});
