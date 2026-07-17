# Smart Apply & Gap Analyzer

A full tool that:
1. **Parses an uploaded resume** (PDF/DOCX) and extracts skills, education, experience.
2. **Matches it against a job description** — shows match %, matched skills, and missing skills, each paired with a free resource link to learn it.
3. **Generates a tailored AI cover letter** for that specific job, using any free LLM API (Groq / OpenRouter).
4. **Exports the cover letter as PDF or DOCX** so it's ready to send.

This project has **two parts** that run separately and talk to each other over HTTP:

```
project-root/
├── backend/     <- Java Spring Boot API (does all the real work)
└── frontend/    <- Plain HTML/CSS/JS webpage (the UI you see in the browser)
```

You need to **run both** for the app to actually work: backend first, then open the frontend.

---

## Quick start (both parts)

### Prerequisites
- Java 17+ and Maven 3.8+ (for the backend)
- MySQL 8+ running locally
- A free LLM API key from **[Groq](https://console.groq.com)** (sign up, generate a key — takes 2 minutes)
- Any modern browser (for the frontend) — no Node.js/npm needed at all

### 1. Start the backend
```bash
cd backend
```
Open `src/main/resources/application.properties` and fill in:
```properties
spring.datasource.password=YOUR_MYSQL_PASSWORD
llm.api.key=YOUR_FREE_GROQ_API_KEY
```
Then run:
```bash
mvn spring-boot:run
```
Wait for: `Smart Apply & Gap Analyzer is running!` — it's now live at `http://localhost:8080`.

### 2. Open the frontend
The frontend is just static files — no build step. Two ways to open it:

**Easiest:** double-click `frontend/index.html` to open it directly in your browser.

**Recommended (avoids some browser file:// restrictions):** serve it with any static server, e.g.:
```bash
cd frontend
python3 -m http.server 5500
```
Then visit `http://localhost:5500` in your browser.

That's it — the navbar has 4 steps: **Upload → Match → Cover Letter → Export**. Walk through them in order.

> If the backend runs somewhere other than `localhost:8080`, click the ⚙️ icon in the frontend navbar and update the Backend URL.

---

## Folder structure (full detail)

```
project-root/
│
├── backend/                                     ── Java Spring Boot API ──
│   ├── pom.xml                                   Maven build file (all dependencies)
│   ├── .gitignore
│   └── src
│       ├── main
│       │   ├── java/com/smartapply/analyzer
│       │   │   ├── SmartApplyApplication.java    Main entry point (starts the server)
│       │   │   │
│       │   │   ├── config/
│       │   │   │   ├── AppConfig.java            RestTemplate bean (for calling the LLM API)
│       │   │   │   └── CorsConfig.java           Lets the frontend (different port) call these APIs
│       │   │   │
│       │   │   ├── controller/                   REST endpoints (the "front door")
│       │   │   │   ├── ResumeController.java          POST /api/resume/upload
│       │   │   │   ├── JobMatchController.java         POST /api/match
│       │   │   │   ├── CoverLetterController.java      POST /api/cover-letter/generate
│       │   │   │   └── ExportController.java           GET  /api/export/pdf|docx/{id}
│       │   │   │
│       │   │   ├── service/                      All business logic
│       │   │   │   ├── ResumeParserService.java        Orchestrates upload -> parse -> save
│       │   │   │   ├── SkillExtractionService.java     Pulls skills/education/experience from text
│       │   │   │   ├── JobMatchingService.java         The actual "gap analyzer" logic
│       │   │   │   ├── LlmClientService.java           Generic client for any free LLM API
│       │   │   │   ├── CoverLetterService.java         Builds the prompt + calls the LLM
│       │   │   │   └── ExportService.java              Renders PDF (PDFBox) / DOCX (POI)
│       │   │   │
│       │   │   ├── entity/                       Database tables
│       │   │   │   ├── Resume.java                     table: resumes
│       │   │   │   └── JobAnalysis.java                table: job_analyses
│       │   │   │
│       │   │   ├── repository/                   Data access (Spring Data JPA)
│       │   │   │   ├── ResumeRepository.java
│       │   │   │   └── JobAnalysisRepository.java
│       │   │   │
│       │   │   ├── dto/                          Request/response shapes for the REST API
│       │   │   │   ├── ResumeParseResponse.java
│       │   │   │   ├── JobMatchRequest.java / JobMatchResponse.java
│       │   │   │   ├── SkillGap.java
│       │   │   │   └── CoverLetterRequest.java / CoverLetterResponse.java
│       │   │   │
│       │   │   ├── util/                         Small reusable helpers (no Spring annotations)
│       │   │   │   ├── TextExtractorUtil.java          PDF/DOCX -> plain text
│       │   │   │   ├── SkillsDatabase.java              ~150 known skills + matcher
│       │   │   │   └── LearningResourceMapper.java      missing skill -> free resource link
│       │   │   │
│       │   │   └── exception/                    Clean, consistent error handling
│       │   │       ├── ResourceNotFoundException.java
│       │   │       └── GlobalExceptionHandler.java
│       │   │
│       │   └── resources/
│       │       ├── application.properties               YOUR real config — fill this in
│       │       └── application.properties.example        Template copy, safe for GitHub
│       │
│       └── test/java/com/smartapply/analyzer
│           └── SmartApplyApplicationTests.java   Basic smoke test
│
└── frontend/                                    ── Plain HTML/CSS/JS UI ──
    ├── index.html      The whole app skeleton: navbar + 4 step-panels
    ├── style.css        All styling (design tokens at the top of the file)
    └── app.js            All logic: tab switching + the 4 fetch() calls to the backend
```

**Why is the backend a separate thing from the frontend?** This is standard practice for real
web apps: the backend is a pure API that doesn't care who calls it (a browser, a mobile app,
Postman, anything). The frontend is just one possible "face" for that API. You could swap the
frontend for a totally different one later without touching a single line of backend code.

---

## Recent quality improvements (internal logic only — no API/structure changes)

- **Resume parsing**: PDF extraction now reads text in true visual order (fixes
  scrambled multi-column/Canva-style layouts) and DOCX extraction now also reads
  table cells (fixes two-column Word templates). All extracted text is cleaned
  (broken line-wraps rejoined, extra spaces/blank lines collapsed).
- **Education extraction**: now locates the actual "Education" section of the
  resume first, and only falls back to whole-word degree-keyword scanning if no
  section is found — no more random unrelated text being reported as "education".
- **Experience extraction**: freshers with projects, internships, hackathons, or
  freelance work now get a meaningful summary (e.g. *"Fresher with hands-on
  experience: 3 projects, 1 internship"*) instead of always "Fresher / Not mentioned".
- **Skill extraction**: recognizes common aliases (ReactJS = React, SpringBoot =
  Spring Boot, NodeJS = Node.js, RESTful API = REST API, etc.), matches whole
  words only (so "Java" no longer wrongly matches inside "JavaScript"), removes
  duplicates, and returns a clean sorted list.
- **Job matching**: resume and job-description skills are compared using the
  same alias-aware dictionary, so spelling differences never cause a false
  "missing skill". A fallback similarity score kicks in for job descriptions
  that don't mention any recognized skill keywords, so the score is never a
  meaningless flat 0%.
- **Cover letter generation**: rewritten prompt instructs the AI to write in
  plain, natural, human language, ground every claim only in the candidate's
  real resume facts, never invent skills/experience, and frame any skill gap
  honestly and positively.

---

## How the 4 resume features map to code

| Feature | Backend code | Frontend step |
|---|---|---|
| Automatic resume parsing (skills, education, experience) | `ResumeParserService` + `SkillExtractionService` | Step 01 — Upload |
| Job matching based on extracted skills | `JobMatchingService` | Step 02 — Match |
| "Where do I learn this missing skill" | `LearningResourceMapper` | Step 02 — Match (gap list) |
| AI-powered cover letter generator | `CoverLetterService` + `LlmClientService` | Step 03 — Cover Letter |
| PDF and DOCX export | `ExportService` | Step 04 — Export |

**Design choice worth knowing:** skill matching is done with a **keyword dictionary**
(`SkillsDatabase.java`), NOT the LLM. This keeps "why doesn't my resume match" fully transparent,
instant, and free. The LLM is used only where creativity actually matters — writing the letter.

---

## API reference (for testing with Postman/curl directly)

### 1. Upload resume
```bash
curl -F "file=@/path/to/resume.pdf" http://localhost:8080/api/resume/upload
```

### 2. Match against a job description
```bash
curl -X POST http://localhost:8080/api/match \
  -H "Content-Type: application/json" \
  -d '{"resumeId": 1, "jobDescription": "Looking for a Java developer with Spring Boot, AWS, Docker."}'
```

### 3. Generate cover letter
```bash
curl -X POST http://localhost:8080/api/cover-letter/generate \
  -H "Content-Type: application/json" \
  -d '{"analysisId": 1, "applicantName": "Harsha", "companyName": "Acme Corp", "roleTitle": "Backend Developer"}'
```

### 4. Download
```bash
curl -OJ http://localhost:8080/api/export/pdf/1
curl -OJ http://localhost:8080/api/export/docx/1
```

---

## Troubleshooting

- **Frontend shows "Could not reach the backend"** → Make sure `mvn spring-boot:run` is actually
  running and printed the startup banner, and that the Backend URL in the frontend's ⚙️ settings
  matches (default `http://localhost:8080`).
- **CORS error in the browser console** → Already handled by `CorsConfig.java` in the backend.
  If you still see this, double-check the backend actually restarted after any changes.
- **MySQL connection error on startup** → Check `spring.datasource.username` / `password` in
  `application.properties`, and that MySQL is actually running (`mysql -u root -p` to test).
- **Cover letter generation fails** → Check `llm.api.key` in `application.properties` is a real,
  valid key from Groq/OpenRouter.

---

## Extending this project
- **Add more skills**: add entries to the list in `backend/.../util/SkillsDatabase.java`.
- **Add more learning resources**: add entries to the map in `LearningResourceMapper.java`.
- **Switch LLM provider**: change `llm.api.base-url` / `llm.api.model` in `application.properties`.
- **Real job listing suggestions**: hook up a job-search API (Adzuna, RapidAPI job boards) inside
  `JobMatchingService` to recommend live listings, not just analyze one pasted JD.
