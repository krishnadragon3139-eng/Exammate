# ExamMate V100

> **Your Entire Academic World. One Intelligent Mate.**

ExamMate V100 is an **online, no-login** Android study ecosystem, NotebookLM-style multimodal Media Studio, and streaming AI tutor built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Firebase AI Logic**, a **keyless Web Reference Explainer**, and on-device **Room** persistence.

---

## Download the Android APK

**[⬇️ Download `ExamMate-debug.apk` (Latest GitHub Release)](https://github.com/krishnadragon3139-eng/Exammate/releases/latest/download/ExamMate-debug.apk)**

> **Download `ExamMate-debug.apk` from the link above (or from the [Releases page](https://github.com/krishnadragon3139-eng/Exammate/releases)) to install ExamMate V100 on your Android phone.**
> *(After syncing this update to GitHub, wait ~2 minutes for the **Build Android APK** workflow in [Actions](https://github.com/krishnadragon3139-eng/Exammate/actions) to finish generating the release file — GitHub blocks large `.apk` binaries from being pushed directly into the `main` branch.)*

### How to Install on Android
1. Tap **Download `ExamMate-debug.apk`** above (or open **Releases** / **Actions → Build Android APK → Artifacts → `ExamMate-debug-apk`**).
2. Open the downloaded **`ExamMate-debug.apk`** file from your browser or **Files** app.
3. If prompted, allow **Install unknown apps** for your browser/file manager.
4. Tap **Install** — ExamMate opens straight into the full workspace with **no sign-in, login, or SHA-1 fingerprint setup required**.

---

## What's New in This Version

- **No Login / No Sign-In Screen**: Opens straight into the full workspace (Home, AI Tutor, Notebooks, Studio, Study Hub, and Hub) with zero Google Sign-In or SHA-1 fingerprint setup.
- **Online AI + Keyless Reference Explainer**: Live Gemini streaming via Firebase AI Logic with automatic failover to **Wikipedia**, **DuckDuckGo Instant Answers**, **Free Dictionary API**, and a built-in **Math Step Solver** (Google Custom Search removed).
- **NotebookLM-Style Multimodal Media Studio**: Added **Video → Text**, **Text → Video**, **Image → Text**, **Text → Image**, **Video → Audio**, and **Audio → Video** across 8 visual genres (**Comic, Anime, Whiteboard, Watercolor, 3D Cartoon, Chalkboard, Editorial, Cinematic**).
- **On-Device Persistence (Room)**: Notebooks, sources, outputs, chats, flashcards, quizzes, tasks, projects, study sessions, YouTube notes, memories, and profile are stored privately on your device using **Room** (SQLite).
- **Auto-Published GitHub Release APK**: `.github/workflows/build-apk.yml` automatically builds and publishes `ExamMate-debug.apk` to GitHub Releases on every push.

---

## Key Features

### 1. Live AI Tutor (No API Key, No Login Required)
- **Streaming Responses**: Powered by `Firebase.ai` using **`gemini-4-hydrogen`** (`ThinkingLevel.LOW`) with automatic failover to **`gemini-3.5-flash-lite`** (`ThinkingLevel.MINIMAL`).
- **Keyless Web Reference Fallback**: On quota limits, rate limits, timeouts, or unconfigured builds, answers automatically flow through `WebReferenceExplainer` (Wikipedia search & full-article extracts, DuckDuckGo Instant Answers, Free Dictionary API) and `MathStepSolver` (arithmetic, trig in degrees, percentages, linear & quadratic equations).
- **No Client-Side API Key Needed**: Do **not** add `GEMINI_API_KEY` or `GOOGLE_CSE_*` keys to `.env` or the APK.
- **Multimodal Vision**: Attach textbook, diagram, or handwritten math photos via Android's zero-permission **Photo Picker** (`PickVisualMedia`) for step-by-step solving.
- **File Import & Rich Formatting**: Import `.txt` / `.md` notes, view formatted headings/code/tables, copy answers, or share directly to Google Apps.

### 2. Multimodal Media Studio (`Studio` Tab)
Create and convert study media right on your phone:
- **Text → Video**: Turn a topic, prompt, or imported notebook source into a structured storyboard, AI-illustrated scenes (`gemini-nano-banana-2.1`), `TextToSpeech` narration (`.wav`), and an assembled **MP4 video** with Ken Burns zoom & captions via on-device `MediaCodec` + `MediaMuxer`.
- **Audio → Video**: Pick an audio recording/voice note, transcribe & storyboard it, generate genre-styled visuals, and assemble a narrated **MP4 video**.
- **Video → Text**: Pick a video clip for study notes, summary, and key takeaways (inline upload `<= 18 MB` with automatic 6-keyframe fallback).
- **Image → Text**: OCR, diagram explanation, and step-by-step problem solving from photos.
- **Text → Image**: Generate or edit educational visuals with `gemini-nano-banana-2.1` in `16:9`, `1:1`, or `9:16`.
- **Video → Audio**: Extract real on-device `.m4a` audio tracks from video files using `MediaExtractor` + `MediaMuxer` (works completely offline).
- **8 Visual Genres**: **Comic**, **Anime**, **Whiteboard**, **Watercolor**, **3D Cartoon**, **Chalkboard**, **Editorial**, and **Cinematic**.
- **Export & Share**: Save generated media via `MediaStore` (API 29+) or share via `FileProvider`.

### 3. NotebookLM-Style Notebooks
- Create local **Room**-backed notebooks with **Text**, **Markdown**, **URL references**, **YouTube transcripts**, or imported `.txt` / `.md` files.
- **Strict Source-Only Mode**: Ask questions grounded strictly in your selected notebook sources with citations.
- **Studio Generators**: Build and save **Summaries**, **Study Guides**, **Structured Notes**, **Glossaries**, **Concept Mind Maps**, and **Worksheets with Answer Keys**.
- Generate structured **Flashcards** and **MCQ Practice Quizzes** directly from notebook sources, or send notebook sources straight into the **Media Studio**.

### 4. Study Hub
- **AI Study Tools**: Notes generator, summarizer, study guide builder, worksheet creator, mind map, glossary extractor, step-by-step doubt solver, essay structure checker, and revision planner.
- **Flashcards**: Interactive flip cards with generation and mastery tracking.
- **Quizzes**: Interactive MCQ quizzes with explanations and local score history.

### 5. Connected Google Apps Hub
Launch 14 Google apps directly using standard Android Intents, the Share Sheet, `CalendarContract`, and `mailto:` drafts:
- **Google Drive, Docs, Sheets, Slides, NotebookLM**
- **Google Calendar** (one-tap event creation from tasks & planner)
- **Google Keep, Tasks, Gmail (composer drafts)**
- **Google Classroom, Meet, YouTube, Search, Maps**

### 6. Editorial Minimalist UI & Layout
- **Hyper-Minimalist Material 3**: Flat neutral near-white (`#FAFAFA`) / near-black (`#0C0C0E`) surfaces, crisp `1.dp` hairline borders, generous whitespace, and a muted slate-blue accent (`#2D5166` light / `#8EB4C9` dark).
- **Collapsible Left Sidebar & Reading Column**: Persistent animated collapsible left sidebar on tablets/wide screens (`ModalNavigationDrawer` on phones) with a centered `740.dp` max reading column.
- **Typography**: Local **Inter** sans-serif paired with **JetBrains Mono** for code blocks and metadata labels.
- **Productivity & Analytics**: Projects, Tasks & Planner (Calendar export), YouTube Learning transcript summaries, Analytics chart, and Memory Center.

---

## Architecture & Project Structure

- **On-Device Database**: All user data is stored locally in **Room** (`exammate_local.db`, version 1) so the app works immediately with zero login. `firestore.rules` remains strictly locked (no public read/write access).
- **Online AI & Reference**: **Firebase AI Logic** (`Firebase.ai`) + **App Check** (no `GEMINI_API_KEY` or sign-in required) with automatic failover to **Wikipedia**, **DuckDuckGo**, **Dictionary**, and **MathStepSolver**.
- **On-Device Media Pipeline**: `MediaExtractor`, `MediaMuxer`, `MediaCodec` (H.264 + AAC), `TextToSpeech`, `MediaStore`, and `FileProvider` with zero broad storage permissions.

```text
.github/workflows/
└── build-apk.yml                 # Auto-builds & publishes ExamMate-debug.apk to GitHub Releases

app/src/main/java/com/example/
├── MainActivity.kt               # App Check init, direct workspace launch, sidebar & reading column
├── ai/
│   ├── ExamMateAiEngine.kt       # Firebase.ai streaming chat, RAG, quizzes, cards + keyless failover
│   ├── MediaAiEngine.kt          # Video/audio/image AI, 8-genre storyboards, gemini-nano-banana-2.1
│   ├── WebReferenceExplainer.kt  # Wikipedia, DuckDuckGo & Free Dictionary keyless explainer
│   └── MathStepSolver.kt         # Safe recursive-descent math & equation step solver
├── core/
│   ├── AppCheckInit.kt           # Debug / reCAPTCHA App Check setup
│   ├── FirestoreErrorHandler.kt  # Structured error logging helper
│   └── GoogleAppsLauncher.kt     # Android Intents for 14 Google apps
├── data/
│   ├── local/                    # Room Entities, DAO & ExamMateDatabase
│   ├── model/                    # Domain models & CurriculumCatalog
│   └── repository/               # On-device Room ExamMateRepository
├── media/
│   ├── MediaExportHelper.kt      # Zero-permission pickers, keyframes, MediaStore & FileProvider
│   └── StudioMediaProcessor.kt   # Video->Audio (.m4a), TTS (.wav) & H.264/AAC MP4 assembler
└── ui/
    ├── components/               # EditorialCard, FloatingGlassBar, HairlineDivider, FormattedTutorText
    ├── screens/                  # Home, Tutor, Notebooks, Study, Apps & Hub
    │   └── studio/               # MediaStudioScreen, StudioConverterPanels, StudioMediaPlayers
    ├── theme/                    # Neutral editorial tokens, Inter + JetBrains Mono
    └── viewmodel/                # ExamMateViewModel & MediaStudioViewModel
```

---

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material Design 3 + local Google Fonts (`Inter`, `JetBrains Mono`)
- **Local Storage**: Room (SQLite via KSP)
- **Online AI & Reference**: Firebase AI Logic (`gemini-4-hydrogen`, `gemini-3.5-flash-lite`, `gemini-nano-banana-2.1`), Firebase App Check, OkHttp, Wikipedia / DuckDuckGo / Free Dictionary APIs, `MathStepSolver`
- **Media Processing**: Android `MediaCodec`, `MediaExtractor`, `MediaMuxer`, `TextToSpeech`, `VideoView` / `MediaPlayer`, `PickVisualMedia`
- **Min / Compile / Target SDK**: `24` / `37` / `37`

---

## How to Build the APK Yourself

### Method 1: Automatic Build on GitHub Actions (No PC Required)
This repo includes `.github/workflows/build-apk.yml`.
1. Open your GitHub repo → **Actions** tab.
2. Select the latest **Build Android APK** run (or click **Run workflow**).
3. Download **`ExamMate-debug.apk`** directly from **Releases** (or unzip `ExamMate-debug-apk` under **Artifacts**) and install it on your Android phone.

> **Tip for Firebase AI Logic in GitHub builds:** Add your `app/google-services.json` contents to a GitHub repository secret named **`GOOGLE_SERVICES_JSON`**. Note that standalone *debug* APKs built outside AI Studio don't receive an App Check debug token intent extra, so if Firebase AI Logic returns HTTP 403 on a debug build, register the device's App Check debug token in Firebase Console or build a signed *release* APK (which uses reCAPTCHA App Check).

### Method 2: Build from the Command Line (CLI)

**Debug APK**:
```bash
# If debug.keystore.base64 is present:
base64 --decode debug.keystore.base64 > debug.keystore

# Or generate a local debug keystore:
keytool -genkeypair -v -keystore debug.keystore -storepass android \
  -alias androiddebugkey -keypass android -keyalg RSA -keysize 2048 \
  -validity 10000 -dname "CN=Android Debug,O=Android,C=US"

./gradlew assembleDebug
# Output: app/build/outputs/apk/debug/app-debug.apk
```

**Signed Release APK / AAB** (matches `signingConfigs.release` in `app/build.gradle.kts`, key alias `upload`):
```bash
keytool -genkeypair -v -keystore ~/my-upload-key.jks \
  -alias upload -keyalg RSA -keysize 2048 -validity 10000

export KEYSTORE_PATH="$HOME/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"

./gradlew assembleRelease   # Signed APK -> app/build/outputs/apk/release/app-release.apk
./gradlew bundleRelease     # Signed AAB -> app/build/outputs/bundle/release/app-release.aab
```

### Method 3: Build in Android Studio or AI Studio
- **Android Studio**: Open the repo → **Build → Generate Signed App Bundle / APK...**
- **AI Studio**: Use the **Settings** menu to export the project ZIP or generate an APK/AAB directly.

---

## Notes on Security
- Never commit `.env` files, personal API keys, or release signing keystores (`.jks` / passwords) to a public repository.
- No `GEMINI_API_KEY` or Google Custom Search API key is needed.
- `firestore.rules` stays locked down; user notes and study data are stored locally on the device via Room.
