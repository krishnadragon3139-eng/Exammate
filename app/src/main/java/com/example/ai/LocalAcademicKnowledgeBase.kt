package com.example.ai

/**
 * Rich, zero-API, 100% offline academic knowledge base & exam strategy mentor.
 * Covers Computer Science, Programming, Math, Physics, Chemistry, Biology,
 * Humanities, Study Skills, and major Global/Indian Exam Preparation roadmaps
 * (JEE Main/Advanced, IIT, NEET, UPSC, SAT, CBSE/ICSE, Coding Interviews).
 *
 * Uses normalized intent detection + keyword/synonym matching + comparison detection
 * so natural questions like "what is python", "explain trigonometry", "how to crack jee",
 * or "python vs java" receive crisp, professor-grade answers instantly offline.
 */
object LocalAcademicKnowledgeBase {

    data class TopicEntry(
        val id: String,
        val title: String,
        val category: String,
        val keywords: List<String>,
        val exactPhrases: List<String> = emptyList(),
        val response: String,
        val followUps: List<String> = emptyList()
    )

    private val stopTokens = setOf(
        "what", "is", "are", "was", "were", "the", "a", "an", "tell", "me", "about", "explain",
        "define", "meaning", "of", "in", "for", "please", "can", "you", "help", "with", "how",
        "to", "do", "i", "should", "best", "way", "give", "notes", "on", "basics", "introduction",
        "brother", "bro", "sir", "maam", "tutor", "ok", "okay", "like", "professional", "simple",
        "words", "understand", "learn", "crack", "prepare", "preparation", "tips", "strategy",
        "roadmap", "guide", "full", "form", "stand"
    )

    private fun normalize(text: String): String =
        text.lowercase()
            .replace(Regex("[^a-z0-9+\\s#]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun extractCoreTokens(text: String): Set<String> =
        normalize(text).split(" ")
            .filter { it.length >= 2 && it !in stopTokens }
            .toSet()

    fun findAnswer(rawPrompt: String): LocalTutorResult? {
        val norm = normalize(rawPrompt)
        if (norm.length < 2) return null
        val rawTokens = norm.split(" ").filter { it.isNotBlank() }.toSet()
        val coreTokens = extractCoreTokens(rawPrompt)

        // Special handling: "full form of cse", "python vs java", "html vs css", "jee vs neet"
        findComparison(norm)?.let {
            return LocalTutorResult(
                answer = it,
                engineBadge = "Offline Academic Tutor • 0 API"
            )
        }

        // Special handling: explicit greeting
        if (norm in setOf("hi", "hello", "hey", "hii", "namaste", "good morning", "good evening", "good afternoon")) {
            return LocalTutorResult(
                answer = buildString {
                    appendLine("**Hello! I'm your ExamMate Offline Tutor** (0 API • 100% private).")
                    appendLine()
                    appendLine("Ask me any academic topic, exam strategy, or math problem right away — for example:")
                    appendLine("• `What is Python?`  • `What is HTML?`  • `What is CSE?`")
                    appendLine("• `What is trigonometry?`  • `Explain Newton's laws`")
                    appendLine("• `How to crack JEE?`  • `How to crack IIT?`  • `NEET preparation strategy`")
                    appendLine("• Or type an equation like `x^2 - 5x + 6 = 0` or `3x + 7 = 22`")
                },
                engineBadge = "Offline Academic Tutor • 0 API"
            )
        }

        // Special handling: "who are you" / "can you work without api"
        if (norm.contains("who are you") || norm.contains("what can you do") || norm.contains("without api")) {
            return LocalTutorResult(
                answer = buildString {
                    appendLine("**ExamMate Offline Tutor — How I Work (0 API Key)**")
                    appendLine()
                    appendLine("1. **Built-in Academic & Exam Brain**: Instant professor-style answers for CSE, Python, HTML, CSS, JS, Java, C++, DSA, Trigonometry, Calculus, Physics, Chemistry, Biology, JEE, IIT, NEET, UPSC, SAT, Boards & Study Skills — **works 100% offline**.")
                    appendLine("2. **Step-by-Step Math Solver**: Evaluates scientific expressions, linear equations, and quadratic equations with discriminant & roots.")
                    appendLine("3. **NotebookLM Cited Search**: Searches your own uploaded notes & files with TF-IDF citations.")
                    appendLine("4. **Keyless Public Encyclopedia**: For rare topics outside my offline library, I can fetch a clean summary from public Wikipedia without any API key, login, or Gemini quota (when internet is available).")
                },
                engineBadge = "Offline Academic Tutor • 0 API"
            )
        }

        // Score every entry carefully
        var bestEntry: TopicEntry? = null
        var bestScore = 0.0

        for (entry in entries) {
            var score = 0.0

            // Strong boost for exact phrase match
            for (phrase in entry.exactPhrases) {
                if (norm.contains(phrase)) {
                    score += 12.0 + phrase.length * 0.1
                }
            }

            // Keyword matches (exact token match beats substring)
            for (kw in entry.keywords) {
                val kwNorm = normalize(kw)
                when {
                    kwNorm.contains(" ") && norm.contains(kwNorm) -> score += 8.0
                    kwNorm in coreTokens -> score += 6.0
                    kwNorm in rawTokens -> score += 4.5
                    kwNorm.length >= 4 && coreTokens.any { it.startsWith(kwNorm) || kwNorm.startsWith(it) && it.length >= 4 } -> score += 3.0
                }
            }

            // Small bonus when user asks "how to crack / prepare" and entry is an exam guide
            if ((norm.contains("crack") || norm.contains("prepare") || norm.contains("roadmap") || norm.contains("rank")) &&
                entry.category == "Exam Strategy" && score > 0.0
            ) {
                score += 4.0
            }

            if (score > bestScore) {
                bestScore = score
                bestEntry = entry
            }
        }

        if (bestEntry == null || bestScore < 4.5) return null

        val answer = buildString {
            appendLine(bestEntry.response.trim())
            if (bestEntry.followUps.isNotEmpty()) {
                appendLine()
                appendLine("**Suggested next questions:**")
                bestEntry.followUps.forEach { appendLine("• $it") }
            }
        }
        return LocalTutorResult(
            answer = answer,
            engineBadge = "Offline ${bestEntry.category} Tutor • 0 API"
        )
    }

    private fun findComparison(norm: String): String? {
        if (!norm.contains(" vs ") && !norm.contains("difference between") && !norm.contains("compare ")) return null
        return when {
            norm.contains("python") && norm.contains("java") -> """
**Python vs Java — Clear Comparison**

| Feature | Python | Java |
|---|---|---|
| Syntax | Short, English-like, minimal boilerplate | Verbose, strict braces & types |
| Typing | Dynamically typed | Statically typed |
| Speed | Slower runtime (interpreted) | Faster runtime (JVM JIT compiled) |
| Best For | AI/ML, Data Science, Automation, Beginners | Enterprise Backend, Android, Large Systems |
| Learning Curve | Very beginner-friendly | Moderate (teaches strong OOP early) |

**Tutor Verdict:** Start with **Python** for rapid problem-solving, scripting, or AI/ML. Choose **Java** if you want deep OOP foundations, enterprise backend jobs, or classic Android development.
""".trimIndent()

            norm.contains("html") && norm.contains("css") -> """
**HTML vs CSS — How They Work Together**

• **HTML (HyperText Markup Language)** = **Structure / Skeleton**. Defines headings (`<h1>`), paragraphs (`<p>`), links (`<a>`), images (`<img>`), forms, and sections.
• **CSS (Cascading Style Sheets)** = **Design / Skin**. Controls colors, fonts, spacing, borders, flexbox/grid layouts, dark mode, and animations.
• **JavaScript** (bonus!) = **Behavior / Brain**. Handles clicks, form validation, API calls, and interactive updates.

**Memory trick:** Imagine a house — HTML builds the walls and rooms, CSS paints and decorates it, JavaScript powers the lights and switches.
""".trimIndent()

            norm.contains("jee") && norm.contains("neet") -> """
**JEE vs NEET — Quick Breakdown**

| Feature | JEE (Main / Advanced) | NEET UG |
|---|---|---|
| Career Path | Engineering / IIT / NIT / B.Tech | Medical / MBBS / BDS / AIIMS |
| Core Subjects | Physics, Chemistry, **Mathematics** | Physics, Chemistry, **Biology** (50% weight!) |
| Exam Focus | Deep problem-solving & numericals | NCERT precision, speed & accuracy |
| Strategy Key | Practice multi-concept problems | Memorize every NCERT line & diagram |

**Tip:** Both share Physics & Chemistry, so strong fundamentals in those two subjects help in either path!
""".trimIndent()

            norm.contains("c++") && norm.contains("python") -> """
**C++ vs Python — Which Should You Pick?**

• **C++**: Ultra-fast compiled language, manual memory control, STL library — the #1 choice for **competitive programming, DSA contests, game engines, and operating systems**.
• **Python**: Concise, readable, massive ecosystem (NumPy, Pandas, PyTorch) — the #1 choice for **beginners, AI/ML, data science, and automation**.

**Smart CSE path:** Learn **Python** to think fast, and **C++** (or Java) to master speed, pointers, and DSA interviews.
""".trimIndent()

            else -> null
        }
    }

    private val entries: List<TopicEntry> = listOf(
        // ==================== COMPUTER SCIENCE & PROGRAMMING ====================
        TopicEntry(
            id = "python",
            title = "Python",
            category = "CS",
            keywords = listOf("python", "py", "django", "flask", "pandas", "numpy", "pytorch"),
            exactPhrases = listOf("what is python", "python programming", "learn python"),
            response = """
**What is Python? (Beginner-to-Pro Guide)**

**Python** is a high-level, interpreted, general-purpose programming language created by **Guido van Rossum** in 1991. It is famous for its **clean, English-like readability** — you can focus on solving problems instead of wrestling with complex symbols.

**Why Python is #1 for students & engineers:**
• **Easy to learn:** No semicolons or curly braces; indentation defines code blocks.
• **Versatile:** Powers **AI / Machine Learning** (PyTorch, TensorFlow), **Data Science** (Pandas, NumPy), **Web Backends** (Django, FastAPI), **Automation**, and **Cybersecurity**.
• **Huge library ecosystem:** Over 500,000+ ready-to-use packages on PyPI.
• **Cross-platform:** Runs on Windows, macOS, Linux, and cloud servers.

**Your First Python Example:**
```python
def greet(name):
    return f"Welcome to ExamMate, {name}!"

scores = [92, 85, 98]
print(greet("Scholar"))
print("Average:", sum(scores) / len(scores))
```

**Core Concepts to Master (in order):**
1. Variables, data types (`int`, `float`, `str`, `bool`), input/output
2. Conditionals (`if / elif / else`) and loops (`for`, `while`)
3. Collections: `list`, `tuple`, `set`, `dict`
4. Functions, lambda expressions & recursion
5. Object-Oriented Programming (`class`, inheritance, encapsulation)
6. File handling, exceptions & APIs
7. Problem solving / DSA or a specialization (AI, Web, Automation)

**Common Beginner Mistake:** Watching tutorials without coding. After every concept, build a tiny script (calculator, quiz game, to-do list).
""",
            followUps = listOf("Python vs Java", "What is Data Structures and Algorithms?", "What is AI and Machine Learning?")
        ),

        TopicEntry(
            id = "html",
            title = "HTML",
            category = "CS",
            keywords = listOf("html", "html5", "webpage", "markup", "tag", "tags"),
            exactPhrases = listOf("what is html", "html5", "hypertext markup language"),
            response = """
**What is HTML? (HyperText Markup Language)**

**HTML** is the **standard markup language used to structure every web page** on the internet. Created by **Tim Berners-Lee**, it tells browsers (Chrome, Firefox, Safari) *what* content is on a page — headings, paragraphs, images, links, tables, buttons, and forms.

**Important:** HTML is a **markup language**, NOT a programming language (it defines structure rather than logic/loops).

**How a Modern HTML5 Page Looks:**
```html
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <title>My First Page</title>
</head>
<body>
  <header>
    <h1>Hello, Web!</h1>
  </header>
  <main>
    <p>This paragraph is structured using <strong>HTML5</strong>.</p>
    <a href="https://example.com">Visit Website</a>
  </main>
</body>
</html>
```

**Essential HTML Tags Every Student Should Know:**
• **Structure:** `<html>`, `<head>`, `<body>`, `<header>`, `<nav>`, `<main>`, `<section>`, `<footer>`
• **Text:** `<h1>`–`<h6>`, `<p>`, `<strong>`, `<em>`, `<br>`
• **Media & Links:** `<a href="">`, `<img src="" alt="">`, `<video>`, `<audio>`
• **Lists & Tables:** `<ul>`, `<ol>`, `<li>`, `<table>`, `<tr>`, `<th>`, `<td>`
• **Forms:** `<form>`, `<input>`, `<label>`, `<textarea>`, `<button>`

**How HTML fits with the Web:**
• **HTML** = Structure (skeleton)
• **CSS** = Styling (colors, fonts, layout)
• **JavaScript** = Interactivity (logic, clicks, APIs)

**Exam / Interview Tip:** Always mention **semantic HTML** (`<article>`, `<nav>`, `<main>`) — it improves SEO and screen-reader accessibility!
""",
            followUps = listOf("HTML vs CSS", "What is CSS?", "What is JavaScript?")
        ),

        TopicEntry(
            id = "css",
            title = "CSS",
            category = "CS",
            keywords = listOf("css", "css3", "flexbox", "stylesheet", "styling"),
            exactPhrases = listOf("what is css", "cascading style sheets"),
            response = """
**What is CSS? (Cascading Style Sheets)**

**CSS** is the styling language that controls **how HTML elements look on screen** — colors, typography, spacing, backgrounds, responsive layouts, and animations.

**Simple Example:**
```css
.card {
  background: linear-gradient(135deg, #e0f2fe, #ede9fe);
  padding: 20px;
  border-radius: 16px;
  display: flex;
  justify-content: space-between;
}
```

**Core CSS Pillars to Master:**
1. **Box Model:** `content` → `padding` → `border` → `margin`
2. **Selectors & Specificity:** element, `.class`, `#id`, inline styles
3. **Flexbox:** 1D alignment (rows or columns)
4. **CSS Grid:** 2D page layouts
5. **Responsive Design:** Media queries (`@media`) and relative units (`rem`, `%`, `vw`)
6. **Animations:** `transition` and `@keyframes`

**Golden Rule:** Use `box-sizing: border-box;` early so padding never breaks your layout widths!
""",
            followUps = listOf("HTML vs CSS", "What is JavaScript?")
        ),

        TopicEntry(
            id = "javascript",
            title = "JavaScript",
            category = "CS",
            keywords = listOf("javascript", "js", "nodejs", "react", "typescript", "dom"),
            exactPhrases = listOf("what is javascript", "what is js"),
            response = """
**What is JavaScript (JS)?**

**JavaScript** is the **programming language of the web** that makes websites interactive — handling button clicks, live search, form validation, animations, games, and real-time data updates. With **Node.js**, JavaScript also runs on servers.

**Quick Example:**
```javascript
const scores = [88, 94, 79];
const avg = scores.reduce((a, b) => a + b, 0) / scores.length;
console.log("Average score: " + avg.toFixed(1));
```

**Key Concepts:**
• `let` & `const` (avoid `var`)
• Functions & arrow functions `() => {}`
• Arrays & objects (`map`, `filter`, `reduce`)
• DOM manipulation (`document.querySelector`, `addEventListener`)
• Async JS: **Promises**, `async / await`, and `fetch()`
• Modern stack: **TypeScript**, **React / Next.js**, **Node.js / Express**

**Note:** Java and JavaScript are completely different languages — only the names sound similar!
""",
            followUps = listOf("What is HTML?", "What is Python?")
        ),

        TopicEntry(
            id = "cse",
            title = "CSE",
            category = "CS",
            keywords = listOf("cse", "computer science engineering", "btech cse", "cs branch", "computer science"),
            exactPhrases = listOf("what is cse", "full form of cse", "about cse", "computer science and engineering"),
            response = """
**What is CSE? (Computer Science & Engineering)**

**CSE** stands for **Computer Science & Engineering** — an undergraduate (B.Tech / B.E.) and postgraduate engineering branch that combines **computer software foundations**, **algorithms**, and **computer hardware systems** to design real-world technology.

*(Note: In Indian civil services exams, **CSE** can also mean **Civil Services Examination (UPSC)** — ask "How to crack UPSC" if you meant that!)*

**Core Subjects Taught in B.Tech CSE:**
• **Programming Foundations:** C, C++, Python, Java
• **Data Structures & Algorithms (DSA):** Arrays, Trees, Graphs, Dynamic Programming
• **Operating Systems (OS):** Processes, Threads, Scheduling, Deadlocks, Memory
• **Database Management (DBMS):** SQL, Normalization, Indexing, Transactions
• **Computer Networks (CN):** OSI/TCP-IP, HTTP/HTTPS, DNS, Routing
• **Computer Architecture & Digital Logic:** CPUs, Registers, Cache, Logic Gates
• **Software Engineering & Discrete Mathematics**
• **Electives:** AI/ML, Cloud Computing, Cybersecurity, Mobile/Web Dev, Blockchain

**Top Career Paths after CSE:**
• Software Development Engineer (SDE) — Backend, Frontend, Full-Stack, Android/iOS
• AI / Machine Learning Engineer & Data Scientist
• Cloud / DevOps / Site Reliability Engineer
• Cybersecurity Analyst / Ethical Hacker
• Systems & Embedded Software Engineer
• Product Manager or Tech Startup Founder

**How to Excel in CSE (Even from Year 1):**
1. Master **one core language** (C++, Java, or Python) deeply.
2. Practice **DSA consistently** (start easy → medium → patterns).
3. Build **3–4 real deployed projects** (don't just clone tutorials).
4. Understand core CS subjects (**OS, DBMS, CN**) — they dominate interviews.
5. Contribute to GitHub, do internships, and learn to read documentation.
""",
            followUps = listOf("What is Data Structures and Algorithms?", "How to crack IIT?", "What is AI and Machine Learning?")
        ),

        TopicEntry(
            id = "dsa",
            title = "Data Structures and Algorithms",
            category = "CS",
            keywords = listOf("dsa", "data structure", "data structures", "algorithm", "algorithms", "leetcode", "big o", "complexity"),
            exactPhrases = listOf("what is dsa", "how to learn dsa", "data structures and algorithms"),
            response = """
**What is DSA? (Data Structures & Algorithms)**

• **Data Structure** = *How data is organized* in memory (Arrays, Linked Lists, Stacks, Queues, Hash Maps, Trees, Graphs, Heaps).
• **Algorithm** = *Step-by-step procedure* to process that data efficiently (Sorting, Binary Search, BFS/DFS, Recursion, Dynamic Programming, Greedy).

**Why DSA Matters:**
Writing code that *works* is easy; writing code that handles **1 million users in milliseconds** requires DSA and **Big-O Time/Space Complexity** analysis.

**Common Big-O Speeds (Fastest → Slowest):**
1. `O(1)` — Constant (hash map lookup, array index)
2. `O(log n)` — Logarithmic (binary search)
3. `O(n)` — Linear (single loop)
4. `O(n log n)` — Linearithmic (merge sort, quick sort avg)
5. `O(n²)` — Quadratic (nested loops)
6. `O(2ⁿ)` — Exponential (naive recursion)

**Step-by-Step Study Order:**
Arrays & Strings → Hashing → Two Pointers / Sliding Window → Recursion & Backtracking → Binary Search → Linked List / Stack / Queue → Trees & BST → Heaps → Graphs (BFS/DFS/Dijkstra) → Dynamic Programming.
""",
            followUps = listOf("What is CSE?", "What is Python?")
        ),

        TopicEntry(
            id = "java",
            title = "Java",
            category = "CS",
            keywords = listOf("java", "jvm", "oop", "spring", "springboot", "object oriented"),
            exactPhrases = listOf("what is java", "what is oop"),
            response = """
**What is Java?**

**Java** is a strongly-typed, object-oriented programming language built around **"Write Once, Run Anywhere"** — Java code compiles to **bytecode** that runs on the **JVM (Java Virtual Machine)** on any OS.

**4 Pillars of Object-Oriented Programming (OOP):**
1. **Encapsulation:** Hide internal data behind methods (`private` fields + getters/setters).
2. **Abstraction:** Show *what* an object does, hide *how* (`interface`, `abstract class`).
3. **Inheritance:** Child classes reuse parent features (`extends`).
4. **Polymorphism:** One interface, multiple behaviors (overloading & overriding).

**Where Java Shines:** Banking & enterprise backends (Spring Boot), distributed systems, Android ecosystem, and coding interviews.
""",
            followUps = listOf("Python vs Java", "What is CSE?")
        ),

        TopicEntry(
            id = "cpp",
            title = "C++",
            category = "CS",
            keywords = listOf("c++", "cpp", "pointers", "stl", "c language"),
            exactPhrases = listOf("what is c++", "what is cpp", "what is c"),
            response = """
**What is C / C++?**

• **C** is a foundational procedural language created by Dennis Ritchie — fast, close to hardware, used in OS kernels (Linux), compilers, and embedded devices.
• **C++** (Bjarne Stroustrup) extends C with **Object-Oriented Programming**, **templates**, and the **STL (Standard Template Library)** (`vector`, `map`, `set`, `priority_queue`).

**Why top competitive programmers pick C++:**
• Near-hardware execution speed (~10–50× faster than Python in tight loops)
• Built-in STL saves huge time during contests
• Teaches memory management, stack vs heap, and pointers deeply

**First Example:**
```cpp
#include <iostream>
using namespace std;
int main() {
    cout << "Hello ExamMate!" << endl;
    return 0;
}
```
""",
            followUps = listOf("C++ vs Python", "What is Data Structures and Algorithms?")
        ),

        TopicEntry(
            id = "sql_dbms",
            title = "SQL & DBMS",
            category = "CS",
            keywords = listOf("sql", "dbms", "database", "mysql", "postgresql", "nosql", "normalization", "acid"),
            exactPhrases = listOf("what is sql", "what is dbms", "what is database"),
            response = """
**What is DBMS & SQL?**

• **DBMS (Database Management System):** Software that stores, secures, indexes, and retrieves data reliably (e.g., PostgreSQL, MySQL, SQLite/Room, MongoDB).
• **SQL (Structured Query Language):** Standard language to query relational tables.

**Essential SQL Commands:**
• **DDL (Schema):** `CREATE`, `ALTER`, `DROP`
• **DML (Data):** `SELECT`, `INSERT`, `UPDATE`, `DELETE`
• **Example:** `SELECT name, score FROM students WHERE score >= 90 ORDER BY score DESC;`

**ACID Properties (Interview Favorite!):**
• **A**tomicity — All-or-nothing transactions
• **C**onsistency — Data rules remain valid
• **I**solation — Concurrent transactions don't collide
• **D**urability — Saved changes survive crashes
""",
            followUps = listOf("What is CSE?", "What is Operating System?")
        ),

        TopicEntry(
            id = "os_cn",
            title = "Operating Systems",
            category = "CS",
            keywords = listOf("operating system", "deadlock", "paging", "thread", "process", "linux", "kernel"),
            exactPhrases = listOf("what is operating system", "what is os"),
            response = """
**What is an Operating System (OS)?**

An **OS** (Android, Linux, Windows, macOS, iOS) is the **master system software** that manages hardware (CPU, RAM, disk, network) and gives apps a safe, smooth environment to run.

**Core OS Jobs:**
• **Process & Thread Scheduling:** Round-Robin, FCFS, SJF, Priority
• **Memory Management:** Virtual memory, paging, segmentation, cache
• **File Systems:** Organizing directories, permissions, and storage blocks
• **Concurrency & Deadlocks:** Mutexes, semaphores; the 4 Coffman conditions (Mutual Exclusion, Hold & Wait, No Preemption, Circular Wait)
• **Security & Hardware Drivers**
""",
            followUps = listOf("What is Computer Networks?", "What is CSE?")
        ),

        TopicEntry(
            id = "networks",
            title = "Computer Networks",
            category = "CS",
            keywords = listOf("computer network", "computer networks", "osi", "tcp", "udp", "http", "https", "dns", "ip address"),
            exactPhrases = listOf("what is computer network", "osi model", "tcp vs udp"),
            response = """
**What are Computer Networks?**

Computer networks connect devices so they can exchange data reliably over cables, Wi-Fi, or fiber optics (forming the Internet).

**7-Layer OSI Model (Memory tip: *Please Do Not Throw Sausage Pizza Away*):**
7. Application (HTTP/HTTPS, DNS, SMTP)
6. Presentation (Encryption, TLS, Compression)
5. Session (Dialog control)
4. Transport (**TCP** reliable / **UDP** fast)
3. Network (IP addressing & Routing)
2. Data Link (MAC address, Ethernet, Wi-Fi)
1. Physical (Cables, radio signals, bits)

**TCP vs UDP:**
• **TCP:** Reliable, ordered, handshake (websites, emails, banking)
• **UDP:** Low-latency, no handshake (video calls, gaming, DNS)
""",
            followUps = listOf("What is Operating System?", "What is SQL & DBMS?")
        ),

        TopicEntry(
            id = "ai_ml",
            title = "AI & Machine Learning",
            category = "CS",
            keywords = listOf("artificial intelligence", "machine learning", "deep learning", "neural network", "llm", "chatgpt", "ai"),
            exactPhrases = listOf("what is ai", "what is machine learning", "what is ml", "what is deep learning"),
            response = """
**What is AI & Machine Learning?**

Think of them as nested circles:
• **AI (Artificial Intelligence):** Any computer system performing tasks needing human-like intelligence (reasoning, vision, speech, planning).
• **ML (Machine Learning):** A subset of AI where computers *learn patterns from data* instead of being explicitly hard-coded.
  - *Supervised Learning:* Labeled data (spam filter, house prices)
  - *Unsupervised Learning:* Unlabeled clusters (customer grouping)
  - *Reinforcement Learning:* Rewards & penalties (game AI, robotics)
• **Deep Learning:** ML powered by multi-layer **Neural Networks** (image recognition, voice, LLMs).
• **LLMs (Large Language Models):** Transformer networks trained on huge text corpora to predict and generate language.

**Math Needed for ML:** Linear Algebra, Probability & Statistics, Calculus (gradients/derivatives), and Python (NumPy, Pandas, PyTorch).
""",
            followUps = listOf("What is Python?", "What is CSE?", "What is Calculus?")
        ),

        // ==================== MATHEMATICS ====================
        TopicEntry(
            id = "trigonometry",
            title = "Trigonometry",
            category = "Math",
            keywords = listOf("trigonometry", "trigo", "trig", "sin", "cos", "tan", "cosec", "sec", "cot", "sohcahtoa", "radians"),
            exactPhrases = listOf("what is trigonometry", "trigonometry formulas", "trigonometric identities", "trigo basics"),
            response = """
**What is Trigonometry? (Complete Concept Guide)**

**Trigonometry** (from Greek *trigonon* = triangle + *metron* = measure) is the branch of mathematics that studies the **relationships between the angles and side lengths of triangles** — and extends to **waves, circles, physics, engineering, and astronomy**.

**1. The 6 Basic Ratios (Right-Angled Triangle — *SOH CAH TOA*):**
For an angle θ with **P**erpendicular (Opposite), **B**ase (Adjacent), **H**ypotenuse:
• `sin θ = P / H`   |   `cosec θ = H / P = 1 / sin θ`
• `cos θ = B / H`   |   `sec θ = H / B = 1 / cos θ`
• `tan θ = P / B = sin θ / cos θ`   |   `cot θ = B / P = 1 / tan θ`

**2. Must-Memorize Standard Values Table:**
| Angle | 0° | 30° | 45° | 60° | 90° |
|---|---|---|---|---|---|
| **sin θ** | 0 | 1/2 | 1/√2 | √3/2 | 1 |
| **cos θ** | 1 | √3/2 | 1/√2 | 1/2 | 0 |
| **tan θ** | 0 | 1/√3 | 1 | √3 | Undefined |

*(Easy trick: sin follows `√0/2, √1/2, √2/2, √3/2, √4/2`, and cos is just reverse!)*

**3. The 3 Fundamental Pythagorean Identities:**
• `sin²θ + cos²θ = 1`
• `1 + tan²θ = sec²θ`
• `1 + cot²θ = cosec²θ`

**4. Angle Addition & Double-Angle Formulas (High-Yield for JEE/SAT!):**
• `sin(A ± B) = sinA cosB ± cosA sinB`
• `cos(A ± B) = cosA cosB ∓ sinA sinB`
• `sin 2θ = 2 sinθ cosθ`
• `cos 2θ = cos²θ - sin²θ = 2cos²θ - 1 = 1 - 2sin²θ`

**5. Sign Rule (ASTC — *All Silver Tea Cups*):**
• Quadrant I (0–90°): **All** positive
• Quadrant II (90–180°): **S**in & cosec positive
• Quadrant III (180–270°): **T**an & cot positive
• Quadrant IV (270–360°): **C**os & sec positive

**Real-Life Uses:** Measuring building/mountain heights, satellite GPS, sound & light waves, bridges, computer graphics, and AC electricity!

*Try typing `sin(30) + cos(60)` right here — I'll compute it live!*
""",
            followUps = listOf("What is Calculus?", "How to crack JEE?", "sin(30) + cos(60)")
        ),

        TopicEntry(
            id = "calculus",
            title = "Calculus",
            category = "Math",
            keywords = listOf("calculus", "derivative", "derivatives", "differentiation", "integral", "integration", "limits"),
            exactPhrases = listOf("what is calculus", "differentiation vs integration"),
            response = """
**What is Calculus? (The Math of Change)**

**Calculus** studies *continuous change* and is split into two twin superpowers:
• **Differential Calculus (Derivatives `dy/dx`):** Instantaneous rate of change / slope of a curve (e.g., velocity is the derivative of position).
• **Integral Calculus (Integrals `∫`):** Accumulated total / area under a curve (e.g., distance is the integral of velocity).

**Key Derivative Rules:**
• `d/dx (xⁿ) = n·xⁿ⁻¹`
• `d/dx (sin x) = cos x`  |  `d/dx (cos x) = -sin x`
• `d/dx (eˣ) = eˣ`  |  `d/dx (ln x) = 1/x`
• **Chain Rule:** `d/dx [f(g(x))] = f'(g(x)) · g'(x)`

**Key Integral Rules:**
• `∫ xⁿ dx = xⁿ⁺¹ / (n+1) + C` *(for n ≠ -1)*
• `∫ (1/x) dx = ln|x| + C`
• `∫ eˣ dx = eˣ + C`

**Exam Tip:** Master **Limits** first, then Practice Derivatives daily — Integration becomes 3× easier once differentiation is automatic!
""",
            followUps = listOf("What is Trigonometry?", "How to crack JEE?")
        ),

        TopicEntry(
            id = "algebra",
            title = "Algebra",
            category = "Math",
            keywords = listOf("algebra", "quadratic", "linear equation", "polynomial", "discriminant", "factorization"),
            exactPhrases = listOf("what is algebra", "quadratic formula"),
            response = """
**What is Algebra?**

**Algebra** uses symbols (`x`, `y`, `a`, `b`) to represent unknown numbers and generalize patterns into equations and formulas.

**Essential Identities:**
• `(a + b)² = a² + 2ab + b²`
• `(a - b)² = a² - 2ab + b²`
• `a² - b² = (a - b)(a + b)`
• `(a + b)³ = a³ + b³ + 3ab(a + b)`

**Quadratic Equation `ax² + bx + c = 0`:**
• **Formula:** `x = (-b ± √(b² - 4ac)) / 2a`
• **Discriminant `D = b² - 4ac`:** `D > 0` (2 real roots), `D = 0` (1 repeated root), `D < 0` (complex roots).
• **Sum of roots:** `-b/a`  |  **Product of roots:** `c/a`

*Try typing `x^2 - 5x + 6 = 0` or `3x + 7 = 22` in chat for a live step-by-step solution!*
""",
            followUps = listOf("x^2 - 5x + 6 = 0", "What is Trigonometry?")
        ),

        TopicEntry(
            id = "probability",
            title = "Probability & Statistics",
            category = "Math",
            keywords = listOf("probability", "statistics", "bayes", "mean", "median", "mode", "variance", "permutation", "combination"),
            exactPhrases = listOf("what is probability", "what is statistics"),
            response = """
**Probability & Statistics — High-Yield Guide**

• **Probability:** `P(E) = Favorable Outcomes / Total Outcomes` (`0 ≤ P(E) ≤ 1`)
• **Complement Rule:** `P(not E) = 1 - P(E)`
• **Addition Rule:** `P(A ∪ B) = P(A) + P(B) - P(A ∩ B)`
• **Conditional Probability:** `P(A | B) = P(A ∩ B) / P(B)`
• **Bayes' Theorem:** `P(A | B) = [P(B | A) · P(A)] / P(B)`

**Permutations vs Combinations:**
• **Permutation `nPr = n! / (n-r)!`:** Order MATTERS (passwords, rankings).
• **Combination `nCr = n! / [r!(n-r)!]`:** Order DOES NOT matter (teams, committees).

**Statistics:** Mean (average), Median (middle value), Mode (most frequent), Variance (`σ²` = spread from mean).
""",
            followUps = listOf("What is Algebra?", "What is Calculus?")
        ),

        // ==================== EXAM PREPARATION & CAREER ====================
        TopicEntry(
            id = "jee",
            title = "How to Crack JEE",
            category = "Exam Strategy",
            keywords = listOf("jee", "jee main", "jee mains", "jee advanced", "nta", "nit", "iiit"),
            exactPhrases = listOf("how to crack jee", "jee preparation", "crack jee", "prepare for jee", "jee strategy", "jee roadmap"),
            response = """
**How to Crack JEE (Main & Advanced) — Mentor Roadmap**

Cracking JEE is **not about studying 16 hours blindly** — it is about **consistency, concept depth, PYQ mastery, and calm exam temperament**.

**1. Phase-Wise Preparation Plan:**
• **Phase 1 — Build Ironclad Basics:** Master every concept & derivation from Class 11 & 12. Never memorize formulas without knowing *when* they apply.
• **Phase 2 — Focused Problem Solving:** Solve easy → moderate → advanced problems. Prioritize understanding **why** a solution works over quantity.
• **Phase 3 — PYQ Mastery (Golden Key!):** Solve the last **10–15 years of JEE Main & Advanced PYQs** chapter-wise, then full-paper timed.
• **Phase 4 — Full Mock Tests & Error Log:** Take 1–2 full CBT mocks every week; spend **more time analyzing mistakes** than writing the test!

**2. Subject-Wise Winning Strategy:**
• **Chemistry (Highest ROI / Fastest Scorer):**
  - *Inorganic:* Treat **NCERT line-by-line** as sacred.
  - *Organic:* Master GOC, Isomerism, Reaction Mechanisms & Named Reactions.
  - *Physical:* Drill numerical speed (Mole, Thermo, Electro, Equilibrium).
• **Physics (Logic + Visualization):**
  - Visualize FBDs, circuits & ray diagrams first.
  - High-yield: Modern Physics, Electrostatics, Current Electricity, Optics, Kinematics, Rotation, Thermo.
• **Mathematics (Practice + Selection):**
  - Accuracy matters more than attempting everything.
  - High-yield: Calculus, Coordinate Geometry, Matrices/Determinants, Vectors & 3D, Sequences, Probability.

**3. Golden Books (Avoid Book Hoarding!):**
Stick to **1 theory source + 1 practice sheet/book + PYQs**:
• *Physics:* NCERT + H.C. Verma + Coaching Module / DC Pandey
• *Chemistry:* NCERT + MS Chouhan (Organic) + N Avasthi (Physical)
• *Math:* NCERT + Cengage / Coaching Module / Black Book (Adv)

**4. Daily 6–8 Hour Sustainable Routine:**
• 2 hrs Concept learning + active note-making
• 3–4 hrs Timed problem solving (mix of all 3 subjects)
• 1 hr Revision of **previous chapters + Error Notebook**
• 7–7.5 hrs sleep — a tired brain loses silly-mistake marks!

**5 Biggest Traps to Avoid:**
1. Neglecting Class 11 basics during Class 12
2. Skipping NCERT Chemistry
3. Reading solutions immediately without fighting a problem for 10 mins
4. Comparing mock scores with friends instead of tracking *your own* improvement
5. Not keeping a dedicated **Mistake & Formula Notebook**
""",
            followUps = listOf("How to crack IIT?", "Best study routine & active recall tips", "What is CSE?")
        ),

        TopicEntry(
            id = "iit",
            title = "How to Crack IIT",
            category = "Exam Strategy",
            keywords = listOf("iit", "iit jee", "iit bombay", "iit delhi", "iit madras", "iitian", "josaa"),
            exactPhrases = listOf("how to crack iit", "crack iit", "get into iit", "iit roadmap", "prepare for iit"),
            response = """
**How to Crack IIT (Complete Step-by-Step Pathway)**

Getting into an **IIT (Indian Institute of Technology)** for B.Tech happens through **two back-to-back national exams**:

**Step 1 — Clear JEE Main (Qualifying Stage)**
• Aim safely inside the **top ~2.5 lakh candidates** (even better: **99+ percentile** to secure top NITs/IIITs as backup!).
• Focus on **speed, accuracy, NCERT Chemistry, and broad syllabus coverage**.

**Step 2 — Excel in JEE Advanced (IIT Selection Stage)**
• Only **2 attempts total** (Class 12 year + the immediately following year).
• Unlike JEE Main, Advanced tests **multi-concept integration**, novel question framing, integer/numerical precision, and matrix-match reasoning.
• Solve **fewer questions deeply**: understand *3 different ways* to crack a tough problem rather than rushing 100 formula-plug problems.

**Step 3 — Target High-Leverage Skills That Separate IITians:**
• **Strong Fundamentals:** Rotation, Electrostatics, Optics, Calculus, Conics, Reaction Mechanisms, Thermodynamics.
• **Smart Question Selection:** In JEE Advanced, even **45–55% net score** frequently earns a strong rank — skip ego traps and grab every solvable problem first!
• **Paper-1 & Paper-2 Stamina:** Practice 6-hour full-day mock simulations (morning + afternoon) so fatigue doesn't ruin Paper 2.
• **Zero Backlogs:** Dedicate every Sunday exclusively to clearing pending topics & revising error logs.
• **Mental Health & Discipline:** Treat preparation like a marathon — 1% daily progress beats occasional 14-hour panic bursts.

**Step 4 — JoSAA Counseling**
Once Advanced results release, rank choices smartly by **branch interest + IIT ecosystem + placements** (CSE, EE, MnC, Mech, Aero, Chem, etc.).

**Remember:** Consistent effort over 12–24 months + calm analysis of mistakes beats raw genius every single time!
""",
            followUps = listOf("How to crack JEE?", "What is CSE?", "JEE vs NEET")
        ),

        TopicEntry(
            id = "neet",
            title = "How to Crack NEET",
            category = "Exam Strategy",
            keywords = listOf("neet", "mbbs", "aiims", "medical exam", "neet ug"),
            exactPhrases = listOf("how to crack neet", "crack neet", "neet strategy", "neet preparation"),
            response = """
**How to Crack NEET UG — Topper Blueprint**

**NEET Exam Structure:** 180 MCQs (720 marks): **Biology 360 marks (50%)**, Chemistry 180, Physics 180.

**Winning Formula:**
1. **Biology = Your Rank Anchor (target 335–350+/360):** Read NCERT **10+ times** — every line, table, diagram caption, and scientist box is directly testable!
2. **Chemistry (target 160+):** Memorize Inorganic NCERT strictly, master Organic mechanisms & named reactions, practice Physical numericals daily.
3. **Physics (the rank differentiator!):** Don't fear Physics — build strong concepts in Mechanics, Modern Physics, Optics, Electrostatics, and Current Electricity. Practice 40–50 timed MCQs/day.
4. **Mocks & OMR Practice:** Always practice bubbling OMR sheets under 3-hour time pressure to eliminate silly mistakes and negative marking (`-1`).
5. **Maintain an Error Copy:** Write every wrong MCQ + the exact NCERT line it came from.
""",
            followUps = listOf("JEE vs NEET", "Best study routine & active recall tips")
        ),

        TopicEntry(
            id = "upsc",
            title = "How to Crack UPSC CSE",
            category = "Exam Strategy",
            keywords = listOf("upsc", "ias", "ips", "civil services", "prelims", "mains"),
            exactPhrases = listOf("how to crack upsc", "upsc preparation", "crack ias"),
            response = """
**How to Crack UPSC Civil Services (IAS/IPS/IFS)**

**3 Stages:**
1. **Prelims** (Objective): GS Paper I (Polity, Economy, History, Geo, Environment, Sci-Tech, Current Affairs) + CSAT (qualifying).
2. **Mains** (Written): Essay, GS I–IV (incl. Ethics), Optional Subject (500 marks!), Languages.
3. **Personality Test (Interview):** Calm honesty, balanced judgment, administrative awareness.

**Core Strategy:**
• **Start with NCERTs (Classes 6–12)** before standard references (Laxmikanth for Polity, Spectrum for Modern History, Economic Survey/Budget).
• **Read 1 newspaper daily** (45–60 min max) — tie news to GS syllabus topics.
• **Limited books, multiple revisions** + daily answer writing (structure: Intro → Body with facts/diagrams → Balanced Conclusion).
• Choose an **Optional** you genuinely enjoy and can score high in!
""",
            followUps = listOf("Best study routine & active recall tips")
        ),

        TopicEntry(
            id = "boards",
            title = "Board Exams (CBSE / ICSE)",
            category = "Exam Strategy",
            keywords = listOf("cbse", "icse", "board exam", "board exams", "class 10", "class 12"),
            exactPhrases = listOf("how to score 95", "board exam tips", "prepare for boards"),
            response = """
**How to Score 95%+ in Board Exams (CBSE / ICSE / State)**

1. **NCERT / Textbook First:** 90%+ of board questions directly reflect textbook concepts, examples, and back exercises.
2. **Master Step-Marking Presentation:** Write given data, formula, clear boxed final answer, labeled diagrams (with pencil), and bullet points with underlined keywords.
3. **Last 5 Years Sample Papers:** Time yourself strictly for 3 hours to build writing speed and identify repeated question patterns.
4. **Revise Formulas & Definitions Weekly:** Short 1-page cheat sheets per chapter save massive stress before exam day.
""",
            followUps = listOf("Best study routine & active recall tips", "How to crack JEE?")
        ),

        TopicEntry(
            id = "study_tips",
            title = "How to Study Effectively",
            category = "Study Skills",
            keywords = listOf("study tips", "procrastination", "focus", "memory", "active recall", "spaced repetition", "pomodoro", "timetable", "routine", "concentrate"),
            exactPhrases = listOf("how to study", "study effectively", "improve memory", "stop procrastinating", "how to focus"),
            response = """
**Science-Backed Study System (Used by Top Rankers)**

1. **Active Recall > Re-Reading:** Close the book and write/explain what you remember. Testing yourself builds 3× stronger memory than highlighting!
2. **Spaced Repetition:** Review a new topic on **Day 1 → Day 3 → Day 7 → Day 21** (use ExamMate's **Study → Flashcards** tab!).
3. **Pomodoro Focus Sprints:** Study deeply for **50 minutes** (phone in another room!), rest **10 minutes** (walk/water, NO scrolling!).
4. **Feynman Technique:** Try explaining any hard concept as if teaching a 12-year-old — wherever you stumble is your exact gap.
5. **Sleep & Hydration:** Memory consolidates during deep sleep. Cutting sleep from 7.5h to 4h destroys recall and problem-solving speed.
6. **Plan Tomorrow Tonight:** Write 3 specific priorities (`"Solve 20 Electrostatics PYQs"`, not `"Study Physics"`).
""",
            followUps = listOf("Create a 7-day study plan", "How to crack JEE?")
        ),

        // ==================== SCIENCE (PHYSICS, CHEM, BIO) ====================
        TopicEntry(
            id = "newton_laws",
            title = "Newton's Laws of Motion",
            category = "Physics",
            keywords = listOf("newton", "newtons laws", "inertia", "force", "momentum", "f=ma", "mechanics"),
            exactPhrases = listOf("newtons laws", "newton s laws", "laws of motion"),
            response = """
**Newton's Three Laws of Motion**

1. **First Law (Inertia):** An object stays at rest or constant velocity unless acted on by a *net external force*. (Why passengers jerk forward when a bus brakes!)
2. **Second Law (`F = dp/dt = m·a`):** Net force equals mass × acceleration (rate of change of momentum). Always draw a **Free Body Diagram (FBD)** before applying `ΣF = ma`!
3. **Third Law (Action–Reaction):** For every action force, there is an equal and opposite reaction force — **acting on TWO different bodies** (so they never cancel each other!).

**SI Unit of Force:** Newton (`1 N = 1 kg·m/s²`).
""",
            followUps = listOf("What is Thermodynamics?", "What is Trigonometry?")
        ),

        TopicEntry(
            id = "thermodynamics",
            title = "Thermodynamics",
            category = "Physics",
            keywords = listOf("thermodynamics", "entropy", "enthalpy", "heat", "carnot", "isothermal", "adiabatic"),
            exactPhrases = listOf("what is thermodynamics", "laws of thermodynamics"),
            response = """
**Thermodynamics — The Science of Heat & Energy**

• **Zeroth Law:** Defines temperature & thermal equilibrium (`A=B` and `B=C` ⇒ `A=C`).
• **First Law (Energy Conservation):** `ΔU = Q - W` (physics convention) or `ΔU = Q + W` (chemistry convention — watch the sign!).
• **Second Law:** Heat naturally flows hot → cold; entropy (`ΔS`) of an isolated system increases. Carnot efficiency: `η = 1 - T_cold / T_hot` *(temperatures MUST be in Kelvin!)*.
• **Key Processes:** Isothermal (`T` const), Adiabatic (`Q = 0`), Isobaric (`P` const), Isochoric (`V` const, `W = 0`).
""",
            followUps = listOf("What is Newton's Laws of Motion?", "How to crack JEE?")
        ),

        TopicEntry(
            id = "optics_electricity",
            title = "Electricity & Ohm's Law",
            category = "Physics",
            keywords = listOf("electricity", "ohm", "ohms law", "resistance", "voltage", "current", "kirchhoff", "circuit"),
            exactPhrases = listOf("what is ohms law", "ohm s law", "what is electricity"),
            response = """
**Current Electricity & Ohm's Law**

• **Ohm's Law:** `V = I · R` (at constant temperature, voltage across a conductor is proportional to current).
• **Power:** `P = V·I = I²R = V²/R` (SI unit: Watt).
• **Resistors in Series:** `R_eq = R₁ + R₂ + ...` (same current)
• **Resistors in Parallel:** `1/R_eq = 1/R₁ + 1/R₂ + ...` (same voltage)
• **Kirchhoff's Laws:** KCL (`ΣI_in = ΣI_out` — charge conserved), KVL (`ΣΔV = 0` — energy conserved).
""",
            followUps = listOf("What is Newton's Laws of Motion?", "How to crack JEE?")
        ),

        TopicEntry(
            id = "photosynthesis",
            title = "Photosynthesis",
            category = "Biology",
            keywords = listOf("photosynthesis", "chlorophyll", "chloroplast", "glucose", "light reaction", "calvin cycle"),
            exactPhrases = listOf("what is photosynthesis"),
            response = """
**What is Photosynthesis?**

**Photosynthesis** is the process by which green plants, algae, and cyanobacteria convert **sunlight, water, and CO₂** into **glucose (chemical energy)** and release **oxygen**.

**Balanced Equation:**
`6CO₂ + 6H₂O + Light Energy → C₆H₁₂O₆ + 6O₂`

**2 Main Stages (inside the Chloroplast):**
1. **Light-Dependent Reactions (Thylakoid):** Chlorophyll absorbs light, splits water (`H₂O`), releases `O₂`, and generates **ATP + NADPH**.
2. **Calvin Cycle / Light-Independent (Stroma):** Uses ATP + NADPH to fix `CO₂` into glucose via the enzyme **RuBisCO**.
""",
            followUps = listOf("What is DNA & Genetics?", "How to crack NEET?")
        ),

        TopicEntry(
            id = "dna_genetics",
            title = "DNA & Cell Biology",
            category = "Biology",
            keywords = listOf("dna", "rna", "genetics", "cell", "mitochondria", "ribosome", "chromosome", "gene"),
            exactPhrases = listOf("what is dna", "what is cell", "what is genetics"),
            response = """
**DNA, Genes & the Cell — Core Biology**

• **Cell:** The basic structural and functional unit of life.
  - *Nucleus:* Stores DNA (control center)
  - *Mitochondria:* Powerhouse (ATP synthesis)
  - *Ribosomes:* Protein factories
• **DNA (Deoxyribonucleic Acid):** Double-helix molecule carrying genetic instructions.
  - Base pairing: **A ↔ T** (2 H-bonds), **G ↔ C** (3 H-bonds). In RNA, **U** replaces **T**.
• **Central Dogma:** `DNA → (Transcription) → mRNA → (Translation) → Protein`.
""",
            followUps = listOf("What is Photosynthesis?", "How to crack NEET?")
        ),

        TopicEntry(
            id = "chemistry_basics",
            title = "Atoms, Mole Concept & Bonding",
            category = "Chemistry",
            keywords = listOf("atom", "molecule", "mole concept", "avogadro", "periodic table", "chemical bonding", "covalent", "ionic", "chemistry"),
            exactPhrases = listOf("what is chemistry", "what is mole concept", "what is chemical bonding"),
            response = """
**Core Chemistry Foundations**

• **Atom Structure:** Nucleus (**protons `+`** & **neutrons `0`**) surrounded by **electrons `-`** in quantized orbitals (`s, p, d, f`).
• **Mole Concept:** `1 mole = 6.022 × 10²³ particles` (Avogadro's Number).
  - `Moles (n) = Mass / Molar Mass = Volume at STP (L) / 22.4`
• **Chemical Bonding:**
  - *Ionic Bond:* Complete electron transfer (metal + non-metal, e.g., `NaCl`)
  - *Covalent Bond:* Shared electron pairs (non-metals, e.g., `H₂O`, `CH₄`)
  - *Metallic Bond:* Sea of delocalized electrons
• **Periodic Trends (Left → Right):** Atomic radius decreases, ionization energy & electronegativity increase.
""",
            followUps = listOf("What is Thermodynamics?", "How to crack JEE?", "How to crack NEET?")
        )
    )
}
