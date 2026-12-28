# ExamMate V100

> **Your Private Academic World. Offline & Free.**

ExamMate V100 is a privacy-first Android study companion, NotebookLM-style source studio, and zero-API academic tutor built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, and **Room**. It opens directly into your workspace with **no email login, no account creation, no cloud tracking, and no API key required**.

---

## Key Features

### 1. Offline Academic & Exam Tutor (Zero API Key)
- **Built-in Academic Knowledge Base**: Instant, structured, tutor-style explanations for:
  - **Computer Science & Coding**: Python, HTML, CSS, JavaScript, Java, C++, CSE, DSA, SQL & DBMS, Operating Systems, Computer Networks, AI & Machine Learning
  - **Mathematics**: Trigonometry (ratios, identities, standard values table), Calculus, Algebra, Probability & Statistics
  - **Science**: Newton's Laws, Thermodynamics, Electricity & Ohm's Law, Chemistry basics, Photosynthesis, DNA & Cell Biology
  - **Comparisons & Intent Matching**: e.g., `Python vs Java`, `HTML vs CSS`, `JEE vs NEET`, `C++ vs Python`
  - **Exam Preparation Roadmaps**: Step-by-step strategies for **JEE (Main & Advanced)**, **IIT**, **NEET UG**, **UPSC CSE**, **CBSE / ICSE Boards**, and evidence-based study skills
- **Live Step-by-Step Math Solver**: Safe on-device recursive-descent evaluator for arithmetic, powers, logs, trigonometry (`sin`, `cos`, `tan` in degrees), plus step-by-step **linear** (`3x + 7 = 22`) and **quadratic** (`x^2 - 5x + 6 = 0`) equation solvers.
- **Keyless Public Encyclopedia Fallback**: For topics outside the built-in library or your notebooks, ExamMate can optionally look up a clean summary from Wikipedia's open REST API when online — no API key, login, or Gemini quota required.
- **Clean Formatting & Import**: Renders bold headings, inline code, fenced code blocks, and aligned tables, supports importing `.txt` / `.md` files via Android's Storage Access Framework (`OpenDocument`), and lets you copy or share answers to any app.

### 2. Offline NotebookLM Studio
- Create private notebooks stored locally in Room.
- Add **Text**, **Markdown**, **URL references**, **YouTube transcripts**, or import local `.txt` / `.md` files.
- **Strict Source-Only Q&A**: TF-IDF sentence retrieval with exact `[Source Title]` citations and relevance percentages — never invents facts not present in your sources.
- **Studio Generators (0 API)**: Create and save **Summaries**, **Study Guides**, **Structured Notes**, **Glossaries**, **Concept Mind Maps**, and **Practice Worksheets with Answer Keys**.
- Convert any notebook directly into **Active-Recall Flashcards** or an **Offline Practice Quiz**.

### 3. Study Studio
- **Tools**: Notes generator, summarizer, study guide builder, worksheet creator, mind map, glossary extractor, step-by-step doubt solver, essay structure checker, and day-by-day revision planner.
- **Flashcards**: Interactive flip cards with one-tap offline extraction from pasted notes or `Term: definition` lines and mastery tracking.
- **Quizzes**: Offline MCQ practice quizzes extracted from your saved notebook sources, with explanations and local score history.

### 4. Zero-Login Google Apps Hub
Connect and launch 14 Google apps using standard Android Intents, the Share Sheet, `CalendarContract`, and `mailto:` drafts — **without giving ExamMate OAuth access to your private inbox or Drive**:
- **Google Drive, Docs, Sheets, Slides, NotebookLM**
- **Google Calendar** (one-tap event creation from tasks & planner)
- **Google Keep, Tasks, Gmail (composer drafts)**
- **Google Classroom, Meet, YouTube, Search, Maps**

### 5. Productivity, Analytics & Light Gradient UI
- **Projects, Tasks & Planner** with priority tags and Google Calendar export.
- **YouTube Learning** workspace to open lectures, paste transcripts, summarize offline, and send directly to a Notebook.
- **Local Analytics** charting study minutes by subject and quiz accuracy with Jetpack Compose `Canvas`.
- **Memory Center** to save personal exam goals and study preferences locally.
- **Luminous Light Pastel Gradient Theme** (default) with frosted white glass cards, Cyan–Indigo–Violet accents, optional **Dark Cosmic** and **System** theme modes, and adaptive `NavigationBar` / `NavigationRail` layouts.

---

## Privacy & Architecture

- **100% On-Device Storage**: All profiles, chats, notebooks, sources, studio outputs, flashcards, quizzes, tasks, projects, memories, YouTube notes, and study sessions persist locally in `exammate_private_local.db` via **Room**.
- **Zero Login / Zero Cloud Calls for Core Features**: No runtime authentication gate, no Firestore reads/writes, and no `GEMINI_API_KEY` or cloud LLM quota consumption.
- **Honest Scope**: The built-in tutor is an algorithmic/knowledge-base engine plus optional keyless Wikipedia summary lookup—not a hosted frontier LLM.

```text
app/src/main/java/com/example/
├── MainActivity.kt                     # Edge-to-edge shell, adaptive nav bar/rail
├── ai/
│   ├── LocalAcademicKnowledgeBase.kt   # Offline CS, Math, Science & Exam mentor brain
│   ├── LocalStudyIntelligenceEngine.kt # TF-IDF RAG, math solver, summarizer, generators
│   └── PublicEncyclopediaLookup.kt     # Optional keyless Wikipedia REST summary fallback
├── core/
│   └── GoogleAppsLauncher.kt           # Zero-login Intents for 14 Google apps
├── data/
│   ├── local/                          # Room entities, DAO, database & repository
│   └── model/                          # Curriculum catalog & quiz/card draft models
└── ui/
    ├── components/                     # GlassCard, FormattedTutorText, headers & pills
    ├── screens/                        # Home, Tutor Chat, Notebooks, Study, Apps & Hub
    ├── theme/                          # Light pastel gradient & optional dark themes
    └── viewmodel/                      # Reactive StateFlow ViewModel
```

---

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material Design 3 + Coil + custom local Google Fonts (`Space Grotesk`, `Plus Jakarta Sans`, `JetBrains Mono`)
- **Persistence**: Room + KSP + Kotlin Coroutines & Flow
- **Networking (Optional Fallback Only)**: OkHttp (keyless Wikipedia REST API)
- **Min / Compile / Target SDK**: `24` / `37` / `37`

---

## Getting Started

1. Clone or sync this repository in **Android Studio** (latest version supporting AGP 9 & Kotlin Compose).
2. Let Gradle sync dependencies.
3. Run the `app` configuration on an Android emulator or physical device (API 24+).
4. No `.env` keys or login setup are needed to use the app.

---

## How to Convert This GitHub Repo into an APK & Publish It

You have **4 ways** to turn this repo into a real installable Android app (`.apk` for direct install / sharing, or `.aab` for Google Play Store):

### Method 1: Automatic APK Build on GitHub (No PC Required)
This repo includes a ready-to-use GitHub Actions workflow at `.github/workflows/build-apk.yml`.
1. Push/sync this project to your GitHub repository.
2. Open your repo on GitHub and go to the **Actions** tab.
3. Select the latest **Build Android APK** run (or click **Run workflow** manually).
4. Once it finishes with a green checkmark, scroll down to **Artifacts** and download **`ExamMate-debug-apk`**.
5. Unzip the downloaded file to get `app-debug.apk`, copy it to your Android phone, and tap to install *(enable "Install from unknown sources" if prompted)*.

### Method 2: Build a Signed APK or AAB in Android Studio (Best for Publishing)
Use this method when you want a **signed release** app for public distribution:
1. Open the cloned repository in **Android Studio**.
2. Go to **Build → Generate Signed App Bundle / APK...**
3. Choose:
   - **Android App Bundle (`.aab`)** → for publishing on **Google Play Store** (required).
   - **APK (`.apk`)** → for sharing directly or posting on **GitHub Releases**.
4. Click **Create new...** to generate your private upload keystore (`.jks`) with alias `upload` — **keep this file and its passwords safe and never commit it to GitHub**.
5. Select the **`release`** build variant and click **Finish**.
6. Your finished file is saved inside `app/release/`.

### Method 3: Build from the Command Line (CLI)

**Debug APK** (note: `debug.keystore` is gitignored, so generate or decode it once after cloning):
```bash
# If debug.keystore.base64 is present:
base64 --decode debug.keystore.base64 > debug.keystore

# Or create a fresh local debug keystore:
keytool -genkeypair -v -keystore debug.keystore -storepass android \
  -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 \
  -validity 10000 -dname "CN=Android Debug,O=Android,C=US"

# Build the debug APK:
./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

**Signed Release APK / AAB** (matches `signingConfigs.release` in `app/build.gradle.kts`, key alias `upload`):
```bash
# 1. Create your private release keystore once (keep it OUTSIDE git):
keytool -genkeypair -v -keystore ~/my-upload-key.jks \
  -alias upload -keyalg RSA -keysize 2048 -validity 10000

# 2. Export signing credentials as environment variables and build:
export KEYSTORE_PATH="$HOME/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"

./gradlew assembleRelease   # Signed APK -> app/build/outputs/apk/release/app-release.apk
./gradlew bundleRelease     # Signed AAB -> app/build/outputs/bundle/release/app-release.aab
```

### Method 4: Export Directly from AI Studio
You can also generate APKs/AABs or export a project ZIP directly from the **Settings** menu inside AI Studio without setting up Gradle locally.

---

## How to Publish Publicly

### Option A: Publish Free on GitHub Releases (Direct APK Download)
1. Go to your GitHub repo → **Releases** → **Draft a new release**.
2. Create a version tag (e.g., `v1.0.0`), add release notes, and attach your **signed `app-release.apk`**.
3. Click **Publish release** — anyone can now download and install your app from that public link.

### Option B: Publish on Google Play Store (Official Store Listing)
1. Create a **Google Play Developer** account in [Google Play Console](https://play.google.com/console) (one-time $25 registration fee).
2. Create a new app entry (name, description, category, app icon, screenshots, and a public privacy policy URL stating ExamMate stores data locally on-device with no account login).
3. Upload your **signed `app-release.aab`** (keep the same `applicationId` and upload keystore for all future updates).
4. Complete the Data Safety, Content Rating, and testing requirements (new personal accounts must complete closed testing with testers before production rollout), then submit for review.

---

## Notes on Repository Contents

- `app/google-services.json`, `firestore.rules`, `firebase-blueprint.json`, `firebase.json`, and `firestore.test.js` remain from an earlier cloud-backed prototype and are **not used at runtime** by the current offline app.
- Never commit `.env` files, personal API keys, or release signing keystores (`.jks` / passwords) to a public repository.

