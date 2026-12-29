# ExamMate V100 — NotebookLM 2.0 Edition

> **Understand anything. Zero sign-in required.**

ExamMate V100 is an **online, no-login** Android NotebookLM 2.0 workspace, multimodal Studio, and streaming AI tutor built with **Kotlin**, **Jetpack Compose**, **Material Design 3**, **Firebase AI Logic**, a **keyless Web Reference & URL Extractor**, and on-device **Room** persistence.

---

## Download the Android APK

**[⬇️ Download `ExamMate.apk` (Recommended Release Build)](https://github.com/krishnadragon3139-eng/Exammate/releases/latest/download/ExamMate.apk)**

- Alternate build: [`ExamMate-debug.apk`](https://github.com/krishnadragon3139-eng/Exammate/releases/latest/download/ExamMate-debug.apk) (or browse the [Releases page](https://github.com/krishnadragon3139-eng/Exammate/releases))
- *(After syncing updates to GitHub, wait ~2 minutes for the **Build Android APK** workflow in [Actions](https://github.com/krishnadragon3139-eng/Exammate/actions) to finish generating the latest `ExamMate.apk` release asset.)*

### How to Install on Android
1. Tap **Download `ExamMate.apk`** above (uses release App Check attestation on phones).
2. Open **`ExamMate.apk`** from your browser or **Files** app.
3. If prompted, allow **Install unknown apps** for your browser or file manager.
4. Tap **Install** — ExamMate opens straight into your NotebookLM workspace with **no sign-in, login, or SHA-1 fingerprint setup required**.

---

## What's New in This Version

- **True NotebookLM 2.0 Workspace (`Notebooks` Tab)**:
  - **Sources**: Checkboxes to include/exclude individual sources, **Select all**, inline source reader, and a unified **+ Add sources** sheet for **Website URLs** (live webpage text extraction), **YouTube links**, **Pasted text**, and **`.txt` / `.md` files**.
  - **Grounded Chat**: **Notebook Guide** overview card + clickable suggested questions, clickable **`[1] Source Title`** citations, **`Save to note`** on any answer, and **Strict source-only** mode.
  - **Studio**: Two-host **Audio Overview** Deep Dive (`.wav` podcast synthesis + inline Play/Pause/Scrub player), **Video Overview** (jumps into Media Studio pre-loaded with your notebook), plus **Study Guide**, **Briefing Doc**, **Mind Map**, **Glossary**, **Worksheet**, **Key Notes**, **Flashcards**, **Practice Quiz**, and saved Studio notes.
- **Status Bar Spacing Fix**: Edge-to-edge top bar now properly respects Android `statusBars` and display cutouts so the menu button (`≡`), title, and `V100` badge never collide with the clock or battery icons.
- **Resilient Online Tutor & Signed Release APK**: `ExamMate.apk` now ships as a signed release build with reCAPTCHA App Check, plus automatic failover to the **Keyless Web Reference Explainer** (Wikipedia, DuckDuckGo, Free Dictionary, and `MathStepSolver`) whenever Firebase App Check or quota limits trigger.
- **Clean On-Device Storage (Room)**: All notebooks, sources, Studio outputs, chats, flashcards, quizzes, tasks, projects, and memories persist privately on-device with zero login walls.

---

## Key Features

### 1. NotebookLM 2.0 Notebooks
- **Multi-Source Notebooks**: Import live **Website URLs** (`WebReferenceExplainer.fetchUrlAsSource`), **YouTube** video info/transcripts, pasted lecture notes, or `.txt`/`.md` files.
- **Source Checkboxes**: Toggle which sources feed into **Chat** and **Studio** generators in real time.
- **Audio Overview & Video Overview**: Generate a two-host **Alex & Maya** Deep Dive `.wav` podcast inside any notebook or launch a narrated **MP4 Video Overview** across 8 visual styles.
- **Save to Note**: Pin any AI chat response or custom note directly into the notebook's Studio shelf.

### 2. Live AI Tutor (`Tutor` Tab)
- **Streaming Responses**: Powered by `Firebase.ai` (`gemini-4-hydrogen` primary, `gemini-3.5-flash-lite` auto failover) with **no client-side `GEMINI_API_KEY` required**.
- **Automatic Online Fallback**: On App Check attestation mismatches, rate limits, or transient errors, queries automatically resolve via **Wikipedia**, **DuckDuckGo Instant Answers**, **Free Dictionary API**, and **MathStepSolver**.
- **Multimodal Vision**: Attach textbook, diagram, or handwritten problem photos via Android's zero-permission **Photo Picker** (`PickVisualMedia`).

### 3. Multimodal Media Studio (`Studio` Tab)
Create and convert study media directly on your phone:
- **Text → Video** & **Audio → Video**: Structured storyboards, AI visuals (`gemini-nano-banana-2.1`) or your selected photos, `TextToSpeech` narration (`.wav`), and rendered **H.264/AAC MP4** videos.
- **Video → Text**, **Image → Text**, **Text → Image**, and offline **Video → Audio (`.m4a`)**.
- **8 Visual Genres**: **Whiteboard**, **Comic**, **Anime**, **Watercolor**, **3D Cartoon**, **Chalkboard**, **Editorial**, and **Cinematic**.

### 4. Study Hub & Connected Google Apps
- **Study Hub**: 9 AI study tools, interactive flip **Flashcards**, and MCQ **Quizzes** with explanations and local score history.
- **Connected Google Apps**: One-tap intents for 14 Google apps (Drive, Docs, Sheets, Slides, NotebookLM, Calendar event export, Keep, Tasks, Gmail drafts, Classroom, Meet, YouTube, Search, Maps).

---

## Architecture & Project Structure

```text
.github/workflows/
└── build-apk.yml                 # Builds & publishes ExamMate.apk + ExamMate-debug.apk

app/src/main/java/com/example/
├── MainActivity.kt               # App Check init, safe status-bar insets, sidebar & tabs
├── ai/
│   ├── ExamMateAiEngine.kt       # Firebase.ai streaming, Notebook overview/audio & failover
│   ├── MediaAiEngine.kt          # Storyboards, video/image/audio AI + storyboard fallback
│   ├── WebReferenceExplainer.kt  # URL extractor, Wikipedia/DuckDuckGo/Dictionary & fallbacks
│   └── MathStepSolver.kt         # Safe recursive-descent math & equation step solver
├── core/
│   ├── AppCheckInit.kt           # Debug / reCAPTCHA App Check initialization
│   ├── FirestoreErrorHandler.kt  # Error logging helper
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
    ├── screens/                  # Home, Tutor, Notebooks (Sources/Chat/Studio), Study, Hub
    │   └── studio/               # MediaStudioScreen, StudioConverterPanels, StudioMediaPlayers
    ├── theme/                    # Neutral editorial tokens, Inter + JetBrains Mono
    └── viewmodel/                # ExamMateViewModel & MediaStudioViewModel
```

---

## How to Build the APK Yourself

### Method 1: Automatic Build on GitHub Actions (No PC Required)
1. Push or sync changes to GitHub (`main` branch).
2. Open **Actions → Build Android APK** and wait ~2 minutes.
3. Download **`ExamMate.apk`** from **Releases** (or `ExamMate-release-apk` under **Artifacts**).

> Ensure your `app/google-services.json` is present (or stored in GitHub Repository secret **`GOOGLE_SERVICES_JSON`**).

### Method 2: Build Locally (CLI)
```bash
# Release APK (matches signingConfigs.release in app/build.gradle.kts, alias "upload")
keytool -genkeypair -v -keystore ~/my-upload-key.jks \
  -alias upload -keyalg RSA -keysize 2048 -validity 10000

export KEYSTORE_PATH="$HOME/my-upload-key.jks"
export STORE_PASSWORD="your-store-password"
export KEY_PASSWORD="your-key-password"

./gradlew assembleRelease   # Output: app/build/outputs/apk/release/app-release.apk
./gradlew assembleDebug     # Output: app/build/outputs/apk/debug/app-debug.apk
```
