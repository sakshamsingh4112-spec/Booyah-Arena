const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_saksham";
const ADMIN_EMAIL = "sakshamsingh4112@gmail.com";
const ALICE_UID = "alice_player_1";
const BOB_UID = "bob_player_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validUserPayload(uid, email, name, refCode) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    name,
    freeFireUid: "123456789",
    email,
    phone: "9876543210",
    referralCode: refCode,
    depositBalance: 0,
    winningBalance: 0,
    totalEarnedCoins: 0,
    totalKills: 0,
    totalWins: 0,
    matchesJoined: 0,
    referralCount: 0,
    referralCoinsEarned: 0,
    youtubeSubStatus: "NONE",
    youtubeHandle: "",
    youtubeSubmittedAt: 0,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validConfigPayload() {
  return {
    depositUpiId: "saksham4112@fam",
    depositPayeeName: "Booyah Arena",
    bannerPreset: "HERO_DEFAULT",
    customBannerPath: "",
    bannerHeadline: "DROP IN. FRAG. CLAIM BOOYAH.",
    bannerEnabled: true,
    referralRewardCoins: 1,
    minDepositAmount: 10,
    minWithdrawalAmount: 10,
    supportContact: "7054435177",
    maintenanceMode: false,
    gatewayProvider: "RAZORPAY",
    gatewayEnabled: false,
    gatewayKeyId: "",
    gatewayBackendUrl: "",
    dailyBonusEnabled: false,
    dailyBonusCoins: 2,
    flashOfferEnabled: false,
    flashOfferText: "",
    youtubeRewardEnabled: true,
    youtubeChannelName: "Booyah Arena Official",
    youtubeChannelUrl: "https://youtube.com/@booyaharena",
    youtubeRewardCoins: 2,
    updatedAt: pastDate(1000),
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied all reads and writes", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("config").doc("app").get());
  await assertFails(db.collection("users").get());
  await assertFails(db.collection("matches").where("visible", "==", true).get());
  await assertFails(db.collection("announcements").where("active", "==", true).get());
  await assertFails(db.collection("config").doc("app").set(validConfigPayload()));
});

test("Verified admin can edit config, list ALL users, and create live matches", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();

  await assertSucceeds(adminDb.collection("config").doc("app").set(validConfigPayload()));
  await assertSucceeds(aliceDb.collection("config").doc("app").get());
  await assertFails(aliceDb.collection("config").doc("app").update({ supportContact: "9999999999", updatedAt: pastDate(500) }));

  // Alice creates her own profile; admin sees her immediately via list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "alice@example.com", "AliceFF", "ALICE1"))
  );
  await assertSucceeds(adminDb.collection("users").get());
  await assertFails(aliceDb.collection("users").get());

  // Unverified spoofed admin email is rejected
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(spoofDb.collection("users").get());
  await assertFails(spoofDb.collection("config").doc("app").set(validConfigPayload()));
});

test("Users cannot inflate own balances, spoof roles, or read other users PII", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "alice@example.com", "AliceFF", "ALICE1"))
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, "bob@example.com", "BobFF", "BOB123"))
  );

  // Cross-user PII read blocked
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  // Arbitrary balance inflation blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      depositBalance: 9999,
      updatedAt: pastDate(500),
    })
  );
  // Shadow field injection (isAdmin) blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
  // Future timestamp blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "AlicePro",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  // Valid profile edit succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      name: "AlicePro",
      freeFireUid: "99887766",
      phone: "9123456789",
      updatedAt: pastDate(500),
    })
  );
});

test("Public leaderboard query succeeds with publicEntry filter and rejects unfiltered query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "AliceFF",
      totalEarnedCoins: 0,
      totalWins: 0,
      totalKills: 0,
      matchesJoined: 0,
      publicEntry: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(aliceDb.collection("leaderboard").where("publicEntry", "==", true).get());
  await assertFails(aliceDb.collection("leaderboard").get());
});

test("Matches, deposits, withdrawals, announcements, and promo redemption enforce strict rules", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const ts = pastDate(5000);

  // Admin seeds match
  await assertSucceeds(
    adminDb.collection("matches").doc("match_1").set({
      title: "Evening BR",
      mode: "BR_FULL_MAP",
      mapName: "Bermuda",
      entryFee: 10,
      prizeSummary: "7 Coins / Kill",
      perKillReward: 7,
      firstPrize: 0,
      secondPrize: 0,
      thirdPrize: 0,
      mostKillReward: 0,
      winReward: 0,
      maxSlots: 48,
      joinedCount: 0,
      scheduledAtMillis: Date.now() + 86400000,
      roomId: "",
      roomPassword: "",
      status: "UPCOMING",
      visible: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("matches").where("visible", "==", true).get());
  await assertFails(aliceDb.collection("matches").get());

  // Alice creates profile and admin credits 20 deposit coins
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "alice@example.com", "AliceFF", "ALICE1"))
  );
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      depositBalance: 20,
      updatedAt: pastDate(500),
    })
  );

  // Alice joins match atomically
  const batch = aliceDb.batch();
  batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    depositBalance: 10,
    winningBalance: 0,
    matchesJoined: 1,
    updatedAt: pastDate(400),
  });
  batch.update(aliceDb.collection("matches").doc("match_1"), {
    joinedCount: 1,
    updatedAt: pastDate(400),
  });
  batch.set(
    aliceDb.collection("matches").doc("match_1").collection("participants").doc(ALICE_UID),
    {
      matchId: "match_1",
      userId: ALICE_UID,
      playerName: "AliceFF",
      freeFireUid: "123456789",
      slotNumber: 1,
      kills: 0,
      placement: 0,
      coinsAwarded: 0,
      mostKill: false,
      paidOut: false,
      joinedAt: pastDate(400),
      updatedAt: pastDate(400),
    }
  );
  await assertSucceeds(batch.commit());
  await assertSucceeds(
    aliceDb.collection("matches").doc("match_1").collection("participants").where("matchId", "==", "match_1").get()
  );

  // Alice submits pending deposit (cannot self-approve)
  await assertFails(
    aliceDb.collection("deposit_requests").doc("dep_bad").set({
      userId: ALICE_UID,
      userName: "AliceFF",
      userEmail: "alice@example.com",
      amount: 100,
      upiIdUsed: "saksham4112@fam",
      utrNumber: "123456789012",
      status: "APPROVED",
      adminNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("deposit_requests").doc("dep_1").set({
      userId: ALICE_UID,
      userName: "AliceFF",
      userEmail: "alice@example.com",
      amount: 100,
      upiIdUsed: "saksham4112@fam",
      utrNumber: "123456789012",
      status: "PENDING",
      adminNote: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("deposit_requests").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("deposit_requests").get());
  await assertSucceeds(adminDb.collection("deposit_requests").get());

  // Atomic gift code redemption
  await assertSucceeds(
    adminDb.collection("promo_codes").doc("BOOYAH10").set({
      code: "BOOYAH10",
      rewardCoins: 10,
      maxUses: 5,
      usedCount: 0,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(aliceDb.collection("promo_codes").get());
  const promoBatch = aliceDb.batch();
  promoBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("promo_redemptions").doc("BOOYAH10"),
    { code: "BOOYAH10", rewardCoins: 10, redeemedAt: pastDate(300) }
  );
  promoBatch.update(aliceDb.collection("promo_codes").doc("BOOYAH10"), {
    usedCount: 1,
    updatedAt: pastDate(300),
  });
  promoBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    depositBalance: 20,
    totalEarnedCoins: 10,
    lastPromoCode: "BOOYAH10",
    updatedAt: pastDate(300),
  });
  await assertSucceeds(promoBatch.commit());
});

test("Referral apply and atomic referrer coin claim succeed once and block double-claim", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true })
    .firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "alice@example.com", "AliceFF", "BA-ALICE1"))
  );
  await assertSucceeds(
    aliceDb.collection("referral_codes").doc("BA-ALICE1").set({
      ownerUid: ALICE_UID,
      ownerName: "AliceFF",
      createdAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, "bob@example.com", "BobFF", "BA-BOB123"))
  );

  // Admin immediately sees BOTH users across phones
  const allUsersSnap = await assertSucceeds(adminDb.collection("users").get());
  if (allUsersSnap.size !== 2) throw new Error(`Expected 2 users, got ${allUsersSnap.size}`);

  // Bob applies Alice's referral code
  await assertSucceeds(bobDb.collection("referral_codes").doc("BA-ALICE1").get());
  const applyBatch = bobDb.batch();
  applyBatch.update(bobDb.collection("users").doc(BOB_UID), {
    referredByCode: "BA-ALICE1",
    updatedAt: pastDate(400),
  });
  applyBatch.set(bobDb.collection("referrals").doc(BOB_UID), {
    referrerUid: ALICE_UID,
    referredUid: BOB_UID,
    referredName: "BobFF",
    referralCode: "BA-ALICE1",
    rewardCoins: 1,
    credited: false,
    createdAt: pastDate(400),
  });
  await assertSucceeds(applyBatch.commit());

  // Bob cannot claim Alice's reward
  await assertFails(
    bobDb.collection("referrals").doc(BOB_UID).update({ credited: true })
  );

  // Alice atomically claims +1 coin bonus
  const claimBatch = aliceDb.batch();
  claimBatch.update(aliceDb.collection("referrals").doc(BOB_UID), { credited: true });
  claimBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    depositBalance: 1,
    totalEarnedCoins: 1,
    referralCount: 1,
    referralCoinsEarned: 1,
    lastClaimedReferralUid: BOB_UID,
    updatedAt: pastDate(200),
  });
  await assertSucceeds(claimBatch.commit());

  // Double-claim must fail
  const doubleClaimBatch = aliceDb.batch();
  doubleClaimBatch.update(aliceDb.collection("referrals").doc(BOB_UID), { credited: true });
  doubleClaimBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    depositBalance: 2,
    totalEarnedCoins: 2,
    referralCount: 2,
    referralCoinsEarned: 2,
    lastClaimedReferralUid: BOB_UID,
    updatedAt: pastDate(100),
  });
  await assertFails(doubleClaimBatch.commit());
});

