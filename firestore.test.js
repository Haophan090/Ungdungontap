const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";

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

test("Unauthenticated users cannot read or write any user collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/studySets`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/flashcards`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/examResults`).get());
  await assertFails(unauthDb.collection(`users/${ALICE_UID}/chatMessages`).get());
  await assertFails(
    unauthDb.collection(`users/${ALICE_UID}/studySets`).doc("set_1").set({
      userId: ALICE_UID,
      title: "Hack",
      subject: "Toán",
      description: "",
      sourceLabel: "Tự tạo",
      questionCount: 0,
      questions: [],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can CRUD studySets with valid Kotlin-aligned payload and rejects invalid writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  const validSet = {
    userId: ALICE_UID,
    title: "Đề cương Hàm số 12",
    subject: "Toán học",
    description: "Quét từ ảnh đề cương giữa kỳ",
    sourceLabel: "Chụp đề cương AI",
    questionCount: 1,
    questions: [
      {
        prompt: "Đạo hàm của x^2 là gì?",
        type: "MCQ",
        options: ["2x", "x", "x^2", "2"],
        correctAnswer: "2x",
        explanation: "Áp dụng công thức (x^n)' = n*x^(n-1)",
        lessonTag: "Đạo hàm",
      },
    ],
    createdAt: created,
    updatedAt: created,
  };

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/studySets`).doc("set_1").set(validSet)
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/studySets`).get()
  );
  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/studySets`).doc("set_1").update({
      title: "Đề cương Hàm số 12 (Đã sửa)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user read/write
  await assertFails(bobDb.collection(`users/${ALICE_UID}/studySets`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/studySets`).doc("set_1").get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/studySets`).doc("set_1").delete());

  // Reject shadow field (`id`) on create
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/studySets`).doc("set_shadow").set({
      ...validSet,
      id: "set_shadow",
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/studySets`).doc("set_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/studySets`).doc("set_future").set({
      ...validSet,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/studySets`).doc("set_1").delete()
  );
});

test("Owner can CRUD flashcard decks and save immutable exam results and chat messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/flashcards`).doc("deck_1").set({
      userId: ALICE_UID,
      title: "Công thức Vật lí 12",
      subject: "Vật lí",
      description: "Dao động điều hòa",
      cards: [{ front: "T = ?", back: "2π/ω", hint: "Chu kỳ", mastered: false }],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/flashcards`).doc("deck_1").update({
      cards: [{ front: "T = ?", back: "2π/ω", hint: "Chu kỳ", mastered: true }],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/examResults`).doc("res_1").set({
      userId: ALICE_UID,
      setTitle: "Đề thi thử Toán",
      subject: "Toán học",
      mode: "MOCK_EXAM",
      score: 85,
      correctCount: 17,
      totalCount: 20,
      durationSeconds: 920,
      createdAt: created,
    })
  );
  // Exam results are immutable
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/examResults`).doc("res_1").update({ score: 100 })
  );
  // Reject invalid score > 100 or correctCount > totalCount
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/examResults`).doc("res_bad").set({
      userId: ALICE_UID,
      setTitle: "Bad",
      subject: "Toán học",
      mode: "MOCK_EXAM",
      score: 120,
      correctCount: 21,
      totalCount: 20,
      durationSeconds: 60,
      createdAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection(`users/${ALICE_UID}/chatMessages`).doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      text: "Giải thích định luật Ôm giúp mình",
      hasImage: false,
      createdAt: created,
    })
  );
  await assertFails(
    aliceDb.collection(`users/${ALICE_UID}/chatMessages`).doc("msg_1").update({ text: "Tampered" })
  );
});

test("Social directory, friend requests, friendships, notifications, and gameRooms enforce zero-trust access", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_3").firestore();
  const created = new Date(Date.now() - 8000);

  // Unauthenticated denied on social/rooms
  await assertFails(unauthDb.collection("publicUsers").get());
  await assertFails(unauthDb.collection("gameRooms").doc("CL9999").get());

  // PublicUsers: Alice creates own profile, Bob can query/read, Bob cannot overwrite Alice
  await assertSucceeds(
    aliceDb.collection("publicUsers").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Minh Anh",
      displayNameLower: "minh anh",
      friendCode: "OT1122AA",
      grade: 11,
      isOnline: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(bobDb.collection("publicUsers").where("friendCode", "==", "OT1122AA").get());
  await assertFails(
    bobDb.collection("publicUsers").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: created })
  );

  // FriendRequests: Alice sends request to Bob, Charlie cannot read or update it, Bob accepts
  const reqId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    aliceDb.collection("friendRequests").doc(reqId).set({
      fromUid: ALICE_UID,
      fromName: "Minh Anh",
      fromCode: "OT1122AA",
      toUid: BOB_UID,
      toName: "Hoàng Nam",
      toCode: "OT3344BB",
      status: "PENDING",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(charlieDb.collection("friendRequests").doc(reqId).get());
  await assertFails(
    charlieDb.collection("friendRequests").doc(reqId).update({ status: "ACCEPTED", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertSucceeds(
    bobDb.collection("friendRequests").doc(reqId).update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Friendships: Alice/Bob create pair, Charlie denied
  const pairId = `${ALICE_UID}_${BOB_UID}`;
  await assertSucceeds(
    bobDb.collection("friendships").doc(pairId).set({
      participantUids: [ALICE_UID, BOB_UID],
      names: { [ALICE_UID]: "Minh Anh", [BOB_UID]: "Hoàng Nam" },
      codes: { [ALICE_UID]: "OT1122AA", [BOB_UID]: "OT3344BB" },
      createdAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("friendships").where("participantUids", "array-contains", ALICE_UID).get());
  await assertFails(charlieDb.collection("friendships").doc(pairId).get());

  // Notifications: Alice sends unread FRIEND_REQUEST notification to Bob; spoofed fromUid fails; Charlie cannot read Bob's inbox
  await assertFails(
    charlieDb.collection(`users/${BOB_UID}/notifications`).doc("n_spoof").set({
      toUid: BOB_UID,
      fromUid: ALICE_UID,
      fromName: "Spoof",
      type: "FRIEND_REQUEST",
      title: "Fake",
      body: "Spoof",
      refId: reqId,
      read: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection(`users/${BOB_UID}/notifications`).doc("n_1").set({
      toUid: BOB_UID,
      fromUid: ALICE_UID,
      fromName: "Minh Anh",
      type: "FRIEND_REQUEST",
      title: "Lời mời kết bạn mới",
      body: "Minh Anh muốn kết bạn với bạn",
      refId: reqId,
      read: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(charlieDb.collection(`users/${BOB_UID}/notifications`).get());
  await assertSucceeds(
    bobDb.collection(`users/${BOB_UID}/notifications`).doc("n_1").update({
      read: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // GameRooms: Alice creates 1v1 Badminton room, Bob joins, Charlie cannot join full 1v1 room
  const roomDoc = aliceDb.collection("gameRooms").doc("CL8F2A");
  await assertSucceeds(
    roomDoc.set({
      roomCode: "CL8F2A",
      hostUid: ALICE_UID,
      hostName: "Minh Anh",
      gameType: "BADMINTON",
      teamSize: 1,
      status: "WAITING",
      participantUids: [ALICE_UID],
      blueTeamUids: [ALICE_UID],
      redTeamUids: [],
      playerNames: { [ALICE_UID]: "Minh Anh" },
      matchState: { blueScore: 0, redScore: 0 },
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    bobDb.collection("gameRooms").doc("CL8F2A").update({
      status: "PLAYING",
      participantUids: [ALICE_UID, BOB_UID],
      redTeamUids: [BOB_UID],
      playerNames: { [ALICE_UID]: "Minh Anh", [BOB_UID]: "Hoàng Nam" },
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    charlieDb.collection("gameRooms").doc("CL8F2A").update({
      participantUids: [ALICE_UID, BOB_UID, "charlie_3"],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

