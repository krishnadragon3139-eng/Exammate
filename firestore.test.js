const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_101";
const BOB_UID = "bob_student_202";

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

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("tasks").doc("t1").set({
      userId: ALICE_UID,
      title: "Sneaky task",
      subject: "Physics",
      dueDateMillis: Date.now(),
      taskType: "STUDY",
      priority: "HIGH",
      completed: false,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("UserProfile: owner create, partial update, reject ghost fields and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      name: "Aarav Sharma",
      country: "India",
      language: "English",
      educationLevel: "High School",
      gradeOrCourse: "Class 12",
      learningStyle: "Visual & Step-by-Step",
      examGoals: ["JEE Main", "CBSE Boards"],
      subjects: ["Physics", "Chemistry", "Mathematics"],
      onboardingCompleted: true,
      defaultModel: "AUTO",
      themeMode: "DARK",
      memoryEnabled: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      themeMode: "LIGHT",
      defaultModel: "HYDROGEN",
      updatedAt: pastDate(1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject ghost field injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject cross-user read and list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Reject future timestamp
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      name: "Bob",
      country: "United States",
      language: "English",
      educationLevel: "High School",
      gradeOrCourse: "Grade 11",
      learningStyle: "Practice-First",
      onboardingCompleted: true,
      defaultModel: "AUTO",
      themeMode: "DARK",
      memoryEnabled: true,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Notebooks, Sources, Outputs: full owner CRUD and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(8000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notebooks").doc("nb_1").set({
      userId: ALICE_UID,
      title: "Electromagnetism Notes",
      description: "Maxwell equations and Gauss law",
      subject: "Physics",
      academicLevel: "Class 12",
      sourceCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Empty subcollection list works without existing() errors
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notebooks").doc("nb_1").collection("sources").get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notebooks").doc("nb_1").collection("sources").doc("src_1").set({
      userId: ALICE_UID,
      title: "Chapter 1 Summary",
      sourceType: "TEXT",
      content: "Gauss law relates electric flux to enclosed charge.",
      status: "READY",
      wordCount: 8,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notebooks").doc("nb_1").collection("outputs").doc("out_1").set({
      userId: ALICE_UID,
      title: "Gauss Law Study Guide",
      outputType: "STUDY_GUIDE",
      content: "# Study Guide\nKey points on electric flux.",
      modelUsed: "gemini-4-hydrogen",
      createdAt: ts,
    })
  );

  // Outputs are immutable
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notebooks").doc("nb_1").collection("outputs").doc("out_1").update({
      title: "Tampered",
    })
  );

  // Reject @DocumentId `id` inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notebooks").doc("nb_2").set({
      id: "nb_2",
      userId: ALICE_UID,
      title: "Bad ID Field",
      subject: "Math",
      academicLevel: "Grade 12",
      sourceCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notebooks").doc("nb_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notebooks").get()
  );
});

test("Conversations & Messages: valid write, partial update, immutable messages", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").set({
      userId: ALICE_UID,
      title: "Newton's Laws Doubt",
      mode: "PHYSICS_TUTOR",
      pinned: false,
      archived: false,
      modelUsed: "gemini-4-hydrogen",
      lastMessagePreview: "Explain F=ma intuitively",
      messageCount: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      text: "Explain F=ma intuitively",
      mode: "PHYSICS_TUTOR",
      modelUsed: "gemini-4-hydrogen",
      citedSourceTitles: [],
      createdAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").collection("messages").doc("msg_1").update({
      text: "Edited",
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("conversations").doc("conv_1").update({
      pinned: true,
      messageCount: 2,
      lastMessagePreview: "Force equals mass times acceleration...",
      updatedAt: pastDate(1000),
    })
  );
});

test("Projects, Flashcards, Quizzes, Tasks, Memories, Sessions, YouTube items", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(6000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1").set({
      userId: ALICE_UID,
      name: "JEE 2027 Physics",
      subject: "Physics",
      archived: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("flashcards").doc("fc_1").set({
      userId: ALICE_UID,
      topic: "Kinematics",
      subject: "Physics",
      question: "What is the slope of a velocity-time graph?",
      answer: "Acceleration",
      difficulty: "EASY",
      mastered: false,
      reviewCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quizzes").doc("qz_1").set({
      userId: ALICE_UID,
      title: "Optics Quick Quiz",
      subject: "Physics",
      examName: "JEE Main",
      totalQuestions: 5,
      correctAnswers: 4,
      aiGenerated: true,
      createdAt: ts,
    })
  );

  // Reject impossible score
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quizzes").doc("qz_bad").set({
      userId: ALICE_UID,
      title: "Bad Quiz",
      subject: "Physics",
      examName: "JEE Main",
      totalQuestions: 5,
      correctAnswers: 7,
      aiGenerated: true,
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("tk_1").set({
      userId: ALICE_UID,
      title: "Revise Thermodynamics",
      subject: "Chemistry",
      dueDateMillis: Date.now() + 86400000,
      taskType: "REVISION",
      priority: "HIGH",
      completed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_1").set({
      userId: ALICE_UID,
      layer: "PROFILE",
      content: "Prefers step-by-step derivations before formulas.",
      provenance: "Student onboarding preference",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("study_sessions").doc("ss_1").set({
      userId: ALICE_UID,
      subject: "Mathematics",
      topic: "Integration by parts",
      durationMinutes: 45,
      sessionType: "PRACTICE",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("youtube_items").doc("yt_1").set({
      userId: ALICE_UID,
      title: "Electrostatics Lecture 1",
      channel: "Physics Hub",
      videoUrl: "https://www.youtube.com/watch?v=example",
      transcript: "Coulomb law describes force between point charges.",
      notes: "Review vector form.",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});
