const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_neo_01";
const BOB_UID = "bob_neo_02";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 10000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("videos").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("liveStreams").where("status", "==", "LIVE").get());
});

test("User profile isolation and strict schema enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      handle: "@shanghai_neo",
      displayName: "Lin Wei",
      bio: "4K Futurist Cinematographer",
      email: "lin@example.com",
      verified: true,
      followersCount: 1200,
      followingCount: 45,
      totalLikes: 85000,
      neoCoins: 500,
      estimatedRevenueUsd: 420.5,
      subscriptionEnabled: true,
      subscriptionPriceUsd: 4.99,
      preferredQuality: "AUTO_4K",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user PII read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ bio: "Hijacked", updatedAt: pastDate(1000) }));

  // Ghost field & future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc("ghost_user").set({
      userId: "ghost_user",
      handle: "@ghost",
      displayName: "Ghost",
      bio: "",
      verified: false,
      followersCount: 0,
      followingCount: 0,
      totalLikes: 0,
      neoCoins: 0,
      estimatedRevenueUsd: 0,
      subscriptionEnabled: false,
      subscriptionPriceUsd: 4.99,
      preferredQuality: "AUTO_4K",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );

  // Valid partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      bio: "Shanghai 2035 Director",
      neoCoins: 650,
      updatedAt: pastDate(1000),
    })
  );
});

test("Videos: owner create/update, public query alignment, engagement increment, and private isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_shanghai_01").set({
      userId: ALICE_UID,
      creatorHandle: "@shanghai_neo",
      creatorName: "Lin Wei",
      creatorVerified: true,
      title: "Pudong Orbital Dusk 2032",
      caption: "Flying EVs over Lujiazui #Futurism",
      category: "Chinese Futurism",
      hashtags: ["#Futurism", "#Shanghai"],
      audioTitle: "Neon Erhu Pulse - TikTok Neo",
      subtitleText: "Welcome to 2032 Shanghai.",
      videoUrl: "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
      colorGrade: "Shanghai Dusk",
      speedRamp: "1.0x Normal",
      transitionEffect: "Cyber Dissolve",
      visibility: "PUBLIC",
      qualityLabel: "2160P 4K",
      codec: "H.265",
      fps: 60,
      durationSec: 15,
      likesCount: 100,
      commentsCount: 5,
      bookmarksCount: 20,
      sharesCount: 4,
      viewsCount: 1200,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Private video cannot be read by Bob
  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_private_01").set({
      userId: ALICE_UID,
      creatorHandle: "@shanghai_neo",
      creatorName: "Lin Wei",
      creatorVerified: true,
      title: "Private Draft",
      caption: "Secret",
      category: "Technology",
      hashtags: ["#Draft"],
      audioTitle: "Ambient Synth",
      videoUrl: "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
      visibility: "PRIVATE",
      qualityLabel: "1080P FHD",
      codec: "H.264",
      fps: 60,
      durationSec: 15,
      likesCount: 0,
      commentsCount: 0,
      bookmarksCount: 0,
      sharesCount: 0,
      viewsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("videos").doc("vid_private_01").get());

  // Unfiltered list query fails; visibility == PUBLIC succeeds
  await assertFails(bobDb.collection("videos").get());
  await assertSucceeds(bobDb.collection("videos").where("visibility", "==", "PUBLIC").get());
  await assertSucceeds(aliceDb.collection("videos").where("userId", "==", ALICE_UID).get());

  // Bob can update public engagement counters, NOT title or visibility
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_shanghai_01").update({
      likesCount: 101,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("videos").doc("vid_shanghai_01").update({
      title: "Hijacked Title",
      updatedAt: pastDate(1000),
    })
  );

  // Comment creation requires parent video existence
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_shanghai_01").collection("comments").doc("c_1").set({
      authorId: BOB_UID,
      authorHandle: "@shenzhen_dev",
      authorName: "Chen Yu",
      text: "Incredible 4K clarity!",
      videoVisibility: "PUBLIC",
      likesCount: 0,
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("videos").doc("vid_shanghai_01").collection("comments").where("videoVisibility", "==", "PUBLIC").get()
  );
});

test("User subcollections: studioProjects, interactions, follows, inboxItems", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("studioProjects").doc("proj_1").set({
      userId: ALICE_UID,
      title: "Shenzhen Drone Hyperlapse",
      videoUri: "content://media/video/1",
      trimStartPct: 0.1,
      trimEndPct: 0.9,
      speedPreset: "1.5x Hyper",
      colorGrade: "Shenzhen Cyber",
      transitionEffect: "Cyan Wipe",
      audioTrack: "Neon Erhu Pulse",
      portraitEnhance: true,
      audioEnhance: true,
      bgRemoval: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("studioProjects").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("studioProjects").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("interactions").doc("vid_shanghai_01").set({
      videoId: "vid_shanghai_01",
      liked: true,
      bookmarked: false,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("follows").doc("shanghai_neo").set({
      creatorHandle: "@shanghai_neo",
      creatorName: "Lin Wei",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inboxItems").doc("msg_1").set({
      userId: ALICE_UID,
      category: "DM",
      senderHandle: "@tiktok_neo",
      senderName: "TikTok Neo Studio",
      message: "Your 4K video was featured on Shanghai For You.",
      unread: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("LiveStreams and LiveChat messages parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate();

  await assertSucceeds(
    aliceDb.collection("liveStreams").doc("live_bund_01").set({
      hostId: ALICE_UID,
      hostHandle: "@shanghai_neo",
      hostName: "Lin Wei",
      title: "Live from Lujiazui Skybridge 2032",
      category: "Chinese Futurism",
      status: "LIVE",
      streamUrl: "https://storage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
      viewerCount: 2480,
      giftsTotalCoins: 1500,
      slowMode: false,
      pinnedNotice: "Ask about 4K drone cinematography!",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(bobDb.collection("liveStreams").where("status", "==", "LIVE").get());
  await assertSucceeds(
    bobDb.collection("liveStreams").doc("live_bund_01").update({
      giftsTotalCoins: 2000,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bobDb.collection("liveStreams").doc("live_bund_01").update({
      slowMode: true,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    bobDb.collection("liveStreams").doc("live_bund_01").collection("messages").doc("m_1").set({
      senderId: BOB_UID,
      senderHandle: "@shenzhen_dev",
      message: "Sent Pearl Tower!",
      giftName: "Pearl Tower",
      giftCoins: 500,
      streamStatus: "LIVE",
      createdAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("liveStreams").doc("live_bund_01").collection("messages").where("streamStatus", "==", "LIVE").get()
  );
});
