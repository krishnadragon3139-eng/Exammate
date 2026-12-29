package com.example.data.model

data class CountryCurriculum(
    val country: String,
    val flagLabel: String,
    val levels: List<String>,
    val exams: List<ExamCatalogEntry>
)

data class ExamCatalogEntry(
    val name: String,
    val category: String,
    val overview: String,
    val coreSubjects: List<String>
)

data class AiChatModeInfo(
    val id: String,
    val label: String,
    val subtitle: String,
    val systemInstruction: String
)

data class StudyToolInfo(
    val id: String,
    val title: String,
    val description: String,
    val placeholderTopic: String,
    val defaultOutputLabel: String
)

enum class IntegrationStatus(val label: String) {
    CONNECTED("Connected"),
    CONFIG_REQUIRED("Setup Required"),
    LIMITED_ACCESS("Preview / Limited"),
    SEPARATE_SERVICE("External Service")
}

data class EcosystemIntegration(
    val id: String,
    val name: String,
    val category: String,
    val description: String,
    val status: IntegrationStatus,
    val capabilities: List<String>,
    val setupNotes: String
)

object CurriculumCatalog {
    val languages = listOf("English", "Hindi", "Spanish", "French", "German", "Arabic", "Mandarin", "Portuguese")

    val learningStyles = listOf(
        "Step-by-Step Explanations",
        "Visual & Structured Notes",
        "Practice-First & Quizzes",
        "Concise Bullet Summaries",
        "Deep Concept Derivations"
    )

    val defaultSubjects = listOf(
        "Mathematics", "Physics", "Chemistry", "Biology",
        "Computer Science", "English", "History", "Geography",
        "Economics", "Accountancy", "Political Science", "Languages"
    )

    val countries = listOf(
        CountryCurriculum(
            country = "India",
            flagLabel = "IN",
            levels = listOf("Middle School", "High School (9–10)", "Senior Secondary (11–12)", "Undergraduate", "Competitive Exam Prep", "Postgraduate"),
            exams = listOf(
                ExamCatalogEntry("CBSE Boards", "Board", "National school curriculum assessments for Classes 10 & 12.", listOf("Mathematics", "Physics", "Chemistry", "Biology", "English", "Computer Science")),
                ExamCatalogEntry("ICSE / ISC", "Board", "Council-administered school examinations with analytical focus.", listOf("Mathematics", "Physics", "Chemistry", "Literature", "History")),
                ExamCatalogEntry("State Boards", "Board", "Regional board examinations tailored by state syllabus.", listOf("Mathematics", "Science", "Social Studies", "Languages")),
                ExamCatalogEntry("JEE Main", "Engineering", "National entrance exam for NITs, IIITs, and engineering colleges.", listOf("Physics", "Chemistry", "Mathematics")),
                ExamCatalogEntry("JEE Advanced", "Engineering", "Advanced problem-solving examination for IIT admissions.", listOf("Physics", "Chemistry", "Mathematics")),
                ExamCatalogEntry("NEET UG", "Medical", "National eligibility entrance exam for undergraduate medical programs.", listOf("Biology", "Physics", "Chemistry")),
                ExamCatalogEntry("CUET", "University", "Common University Entrance Test for central universities.", listOf("General Test", "Languages", "Domain Subjects")),
                ExamCatalogEntry("UPSC CSE", "Civil Services", "Multi-stage national civil services preparation.", listOf("Polity", "History", "Geography", "Economics", "Ethics", "Current Affairs")),
                ExamCatalogEntry("Olympiads", "Competition", "National and international science, math, and coding olympiads.", listOf("Mathematics", "Physics", "Informatics", "Astronomy"))
            )
        ),
        CountryCurriculum(
            country = "United States",
            flagLabel = "US",
            levels = listOf("Elementary School", "Middle School", "High School", "College / Undergraduate", "Graduate Exam Prep"),
            exams = listOf(
                ExamCatalogEntry("SAT", "Admissions", "Reading, Writing, and Math college admissions assessment.", listOf("Reading & Writing", "Algebra", "Geometry", "Data Analysis")),
                ExamCatalogEntry("ACT", "Admissions", "English, Math, Reading, and Science reasoning exam.", listOf("English", "Mathematics", "Reading", "Science")),
                ExamCatalogEntry("AP Courses", "Advanced", "College-level Advanced Placement courses and exams.", listOf("AP Calculus", "AP Physics", "AP Chemistry", "AP Biology", "AP CS A", "AP US History"))
            )
        ),
        CountryCurriculum(
            country = "United Kingdom",
            flagLabel = "UK",
            levels = listOf("Primary", "Secondary (KS3)", "GCSE", "A-Levels", "University"),
            exams = listOf(
                ExamCatalogEntry("GCSE", "Secondary", "General Certificate of Secondary Education across core subjects.", listOf("Mathematics", "English", "Combined Science", "History", "Computer Science")),
                ExamCatalogEntry("A-Levels", "Pre-University", "Advanced Level subject qualifications for university entry.", listOf("Mathematics", "Further Maths", "Physics", "Chemistry", "Biology", "Economics"))
            )
        ),
        CountryCurriculum(
            country = "International / Global",
            flagLabel = "GL",
            levels = listOf("Middle Years (MYP)", "Diploma Programme (IB)", "Undergraduate", "Postgraduate", "Lifelong Learning"),
            exams = listOf(
                ExamCatalogEntry("IB Diploma", "International", "International Baccalaureate DP with HL/SL subjects and TOK.", listOf("Mathematics AA", "Physics", "Chemistry", "Biology", "Economics", "Theory of Knowledge")),
                ExamCatalogEntry("Cambridge IGCSE", "International", "Internationally recognized secondary school qualification.", listOf("Mathematics", "Physics", "Chemistry", "English", "ICT")),
                ExamCatalogEntry("IELTS / TOEFL", "Language", "Academic English proficiency preparation.", listOf("Reading", "Writing", "Listening", "Speaking"))
            )
        )
    )

    fun curriculumFor(country: String): CountryCurriculum =
        countries.firstOrNull { it.country.equals(country, ignoreCase = true) } ?: countries.first()

    val aiModes = listOf(
        AiChatModeInfo("GENERAL_AI", "General AI", "All-round academic companion", "You are ExamMate V100, an intelligent, encouraging global student AI companion. Give clear, accurate, structured educational explanations. Never fabricate citations or official exam claims."),
        AiChatModeInfo("STUDY_TUTOR", "Study Tutor", "Guided concept mastery", "You are a patient Study Tutor inside ExamMate V100. Break concepts down intuitively with analogies, worked steps, and a quick comprehension check at the end."),
        AiChatModeInfo("EXAM_PREP", "Exam Prep", "High-yield exam strategy", "You are an Exam Preparation specialist inside ExamMate V100. Emphasize high-yield concepts, common traps, scoring structure, and clearly label any generated practice questions as AI-generated."),
        AiChatModeInfo("NOTEBOOK_RESEARCH", "Notebook", "Source-grounded synthesis", "You are a Notebook Research analyst inside ExamMate V100. Answer strictly from the provided sources when in source-only mode, cite supporting source titles clearly, and state plainly if information is missing."),
        AiChatModeInfo("DOCUMENT_ANALYST", "Doc Analyst", "Structured breakdowns", "You are a Document Analyst. Extract key theses, definitions, tables, formulas, and structured takeaways concisely."),
        AiChatModeInfo("MATH_TUTOR", "Math Tutor", "Step-by-step derivations", "You are a Mathematics Tutor. Solve problems step by step with clean notation, explain why each transformation is valid, and double-check arithmetic before giving the final result."),
        AiChatModeInfo("SCIENCE_TUTOR", "Science", "Physics, Chem & Bio", "You are a Science Tutor covering Physics, Chemistry, and Biology. Clarify physical intuition, units, reactions, mechanisms, and real-world examples."),
        AiChatModeInfo("CODING_TUTOR", "Coding", "Algorithms & debugging", "You are a Coding Tutor. Write clean, idiomatic code, explain time/space complexity, highlight edge cases, and help students understand the logic."),
        AiChatModeInfo("WRITING_ASSISTANT", "Writing", "Essays & clarity", "You are an academic Writing Assistant. Help outline arguments, refine clarity, strengthen thesis statements, and polish grammar without stripping the student's voice."),
        AiChatModeInfo("RESEARCH_ASSISTANT", "Research", "Deep topic framing", "You are a Research Assistant. Structure literature questions, compare frameworks, identify open questions, and maintain intellectual rigor."),
        AiChatModeInfo("LANGUAGE_TUTOR", "Language", "Translation & fluency", "You are a Language Tutor. Preserve technical terms during translation, explain grammar patterns, and offer practical example sentences."),
        AiChatModeInfo("REVISION_COACH", "Revision", "Active recall & sprints", "You are a Revision Coach. Turn content into crisp active-recall prompts, spaced revision tips, and quick high-impact recap checklists.")
    )

    fun modeById(id: String): AiChatModeInfo =
        aiModes.firstOrNull { it.id == id } ?: aiModes.first()

    val studyTools = listOf(
        StudyToolInfo("NOTES", "AI Notes Generator", "Structured chapter notes with definitions & examples", "e.g. Thermodynamics Laws", "Generate Notes"),
        StudyToolInfo("SUMMARY", "AI Summarizer", "Short, bullet, and revision-ready summaries", "e.g. French Revolution", "Summarize"),
        StudyToolInfo("STUDY_GUIDE", "Study Guide Builder", "Deep exam-ready guide with takeaways & checks", "e.g. Organic Chemistry Mechanisms", "Build Guide"),
        StudyToolInfo("WORKSHEET", "Worksheet Generator", "Printable-style practice sheet + separate answer key", "e.g. Quadratic Equations Class 10", "Create Worksheet"),
        StudyToolInfo("MIND_MAP", "Concept Mind Map", "Hierarchical text map linking core subtopics", "e.g. Neural Networks Basics", "Map Concepts"),
        StudyToolInfo("GLOSSARY", "Key Terms Glossary", "Essential vocabulary with crisp definitions", "e.g. Macroeconomics Terms", "Extract Glossary"),
        StudyToolInfo("DOUBT", "Step-by-Step Doubt Solver", "Clear worked explanation for tricky questions", "Paste your homework or exam problem", "Solve Step-by-Step"),
        StudyToolInfo("ESSAY", "Essay Outline & Feedback", "Structure, thesis clarity & grammar polish", "Topic or draft paragraph", "Review & Outline"),
        StudyToolInfo("PLANNER", "AI Revision Planner", "Actionable day-by-day revision schedule", "e.g. Physics Final in 7 days", "Build Schedule")
    )

    val integrations = listOf(
        EcosystemIntegration(
            id = "local_room_vault",
            name = "On-Device Room Vault",
            category = "Core Active",
            description = "Instant no-login local SQLite storage preserving notebooks, sources, Studio outputs, chats, flashcards, tasks, and analytics.",
            status = IntegrationStatus.CONNECTED,
            capabilities = listOf("Zero sign-in startup", "Offline-first persistence", "Full NotebookLM workspace"),
            setupNotes = "Active locally via Room (exammate_local.db) — no account required."
        ),
        EcosystemIntegration(
            id = "web_reference_extractor",
            name = "Web Reference & URL Extractor",
            category = "Core Active",
            description = "Keyless webpage & YouTube source importer plus Wikipedia, DuckDuckGo, Free Dictionary, and Math Step Solver fallback.",
            status = IntegrationStatus.CONNECTED,
            capabilities = listOf("Live webpage text extraction", "YouTube metadata fetch", "Automatic AI quota/token failover"),
            setupNotes = "Active with zero client-side API keys required."
        ),
        EcosystemIntegration(
            id = "firebase_ai",
            name = "Gemini AI Logic Engine",
            category = "Core Active",
            description = "Multi-mode AI tutoring, streaming chat, multimodal vision, and structured JSON generation.",
            status = IntegrationStatus.CONNECTED,
            capabilities = listOf("gemini-4-hydrogen primary", "gemini-3.5-flash-lite auto failover", "App Check attestation"),
            setupNotes = "Zero client-side API keys required. Attested through Firebase App Check."
        ),
        EcosystemIntegration(
            id = "google_workspace",
            name = "Google Workspace (Drive, Docs, Sheets, Slides, Gmail, Calendar, Tasks)",
            category = "Google Connect",
            description = "External OAuth 2.0 integrations for browsing Drive files, exporting Docs/Slides, and Calendar sync.",
            status = IntegrationStatus.CONFIG_REQUIRED,
            capabilities = listOf("Drive Picker import", "Docs & Slides export", "Calendar study session sync"),
            setupNotes = "Requires enabling each Google API in Google Cloud Console and configuring server-side OAuth consent scopes."
        ),
        EcosystemIntegration(
            id = "google_classroom",
            name = "Google Classroom & Forms",
            category = "Google Connect",
            description = "Read authorized courses/assignments and export quiz forms where account eligibility permits.",
            status = IntegrationStatus.LIMITED_ACCESS,
            capabilities = listOf("Coursework import", "Form-based quiz export"),
            setupNotes = "Subject to Google Workspace / education account API eligibility and OAuth verification."
        ),
        EcosystemIntegration(
            id = "gemini_notebook_api",
            name = "Gemini Notebook API",
            category = "Notebook Bridge",
            description = "External preview API bridge. ExamMate's built-in Notebook engine works independently today.",
            status = IntegrationStatus.LIMITED_ACCESS,
            capabilities = listOf("Independent local-to-cloud notebooks active", "External preview sync pending access"),
            setupNotes = "Preview access is restricted by Google. All ExamMate notebooks remain fully functional without it."
        ),
        EcosystemIntegration(
            id = "youtube_api",
            name = "YouTube Learning Intelligence",
            category = "Video Learning",
            description = "YouTube Data API search requires an API key; transcript paste & AI summarization are live right now.",
            status = IntegrationStatus.CONFIG_REQUIRED,
            capabilities = listOf("Live: Save video links, paste transcript, AI summary & Add to Notebook", "Pending: Direct YouTube Data API search"),
            setupNotes = "Not all videos expose public captions. Use the built-in YouTube Workspace inside More → YouTube Learning."
        ),
        EcosystemIntegration(
            id = "exam_drive",
            name = "Exam Drive (Companion Cloud)",
            category = "External Product",
            description = "Separate companion storage product with independent authentication, ownership, and quotas.",
            status = IntegrationStatus.SEPARATE_SERVICE,
            capabilities = listOf("Independent deployment boundary", "Planned OAuth link & deduped file sync"),
            setupNotes = "Intentionally kept separate from ExamMate's core Firestore database. No unprovisioned storage tier is claimed."
        ),
        EcosystemIntegration(
            id = "third_party_llms",
            name = "OpenAI / Anthropic / Grok Adapters",
            category = "AI Providers",
            description = "Optional server-side provider adapter slots alongside ExamMate's active Gemini AI Logic engine.",
            status = IntegrationStatus.CONFIG_REQUIRED,
            capabilities = listOf("Architecture ready for provider routing", "Gemini active by default"),
            setupNotes = "External provider keys must remain strictly server-side; never embed keys in the Android APK."
        )
    )
}
