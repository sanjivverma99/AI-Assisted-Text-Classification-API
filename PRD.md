# PRD: AI-Assisted Text Classification API (Java)

**Assignment:** Indus Net Technologies Ltd. backend assignment, Option 1 of 2
**Stack chosen:** Java 17+ with Spring Boot 3.5, Maven build
**Status:** Prepared, ready to verify and submit
**Owner:** Ankit Kumar

> Stack note: an earlier draft of this PRD used Node.js/Express. On 23 Dec 2026 Ankit directed "made with java not express", so the project was rebuilt completely in Java with Spring Boot. No Node.js or Express code remains in this project.

---

## 1. Why this option and this stack

Assignment 1 was chosen over Assignment 2 (email template generator) because:

- One input field (`text`) and one POST endpoint.
- Fixed output: one of 4 categories plus a confidence score, so results are easy to test and demo.
- Assignment 2 needs tone handling, free-text generation, response-time logging and a prompt-design write-up, which means more code and more interview questions.

Java with Spring Boot was chosen from the allowed list (.NET, Java, Node.js, PHP) because:

- Java is Ankit's core language and Spring Boot is already in his PuzzleCare project, so the structure (controller, service, DTO, application.properties) is familiar and explainable.
- Spring Boot gives an embedded Tomcat server, JSON conversion with Jackson, and dependency injection with very little setup code.
- Only one production dependency is needed: `spring-boot-starter-web`.

## 2. Problem statement

Customer messages arrive as free text. Someone has to read each one and decide whether it is a complaint, a question, feedback, or something else before it can be routed. This service automates that first decision: send the text to an AI model, get back a category and a confidence score.

## 3. Goal

A small, clean backend service that:

1. Accepts a text string over a REST API.
2. Sends it to an AI model for classification.
3. Returns `{ category, confidence }` where category is exactly one of `Complaint`, `Query`, `Feedback`, `Other`.
4. Never crashes on bad input or AI failure. It validates input, handles errors, and falls back to a simple keyword classifier if the AI call fails, so a live demo cannot break.

## 4. Scope

### In scope

- `POST /api/classify` endpoint (the single endpoint the assignment asks for).
- `GET /health` endpoint, only so we can prove the server is running during a demo.
- A simple demo page at `/` (`src/main/resources/static/index.html`, added 23 Dec 2026 at Ankit's request to see how it looks): type a message, press Classify, see category, confidence and the raw JSON. It only calls the same API; the assignment deliverable is still the API.
- Controller, service and DTO separation (the assignment asks for basic controllers, routing and service structure).
- AI call with the API key read from an environment variable or local `.env` file, never hard-coded.
- Input validation and JSON error responses (minimal error handling, as asked).
- Keyword fallback classifier if the AI key is missing, the AI times out, or the AI returns invalid output.
- README with API example, environment setup and how AI was used.
- Postman collection (optional deliverable in the assignment, included anyway).
- JUnit tests for the fallback classifier, AI reply validation, and the API endpoints.

### Out of scope (deliberately, to keep it explainable)

- No database. Nothing in the assignment asks to store messages.
- No login or JWT. The assignment does not ask for authentication.
- No separate frontend application. This is a backend assignment; the single static demo page above is only a visual aid, Postman or curl remain the API demo.
- No extra categories, no multi-label classification.

## 5. Category definitions

These definitions go into the AI prompt, so the model and the interviewer hear the same rules.

| Category | Meaning | Example |
|---|---|---|
| Complaint | User is unhappy, something is broken, wrong, delayed or missing | "My order arrived damaged and nobody replied to my mail" |
| Query | User is asking for information | "What are your delivery charges for Kolkata?" |
| Feedback | User is sharing an opinion, praise or suggestion, without a problem | "The new app design looks clean and easy to use" |
| Other | None of the above fits | "Meeting moved to 4 PM tomorrow" |

Tie-break rule: if a message is both unhappy and asking a question ("Why has my refund not arrived yet?"), it is a **Complaint**, because the problem matters more than the question form.

## 6. API contract

### Request

```http
POST /api/classify
Content-Type: application/json

{ "text": "My order arrived damaged and nobody replied to my mail" }
```

### Success response (200)

```json
{ "category": "Complaint", "confidence": 0.92 }
```

- `category`: exactly one of `Complaint`, `Query`, `Feedback`, `Other` (capitalised this way).
- `confidence`: number between 0 and 1, rounded to 2 decimals.

### Error responses

| Case | Status | Body |
|---|---|---|
| `text` missing, blank, or body empty | 400 | `{ "error": "Field 'text' is required and must be a non-empty string" }` |
| `text` longer than 2000 characters | 400 | `{ "error": "Field 'text' must be at most 2000 characters" }` |
| Body is not valid JSON | 400 | `{ "error": "Request body must be valid JSON" }` |
| Unknown route | 404 | `{ "error": "Route not found" }` |
| AI failure | 200 | Not an error to the client: keyword fallback answers instead, and the server log shows that fallback was used |

## 7. How AI is used

- Provider: any OpenAI-compatible chat API. Default base URL is Groq (`https://api.groq.com/openai/v1`), which Ankit has already used in another project. Switching to OpenAI is only an environment change (`AI_BASE_URL` + `AI_MODEL` + `AI_API_KEY`), no code change.
- The service sends one chat request with `temperature: 0` so answers are as consistent as possible, using Java's built-in `HttpClient`.
- Prompt design (this is the part to explain in the interview):

```text
You are a text classification service. Classify the user message into
exactly one of these categories: Complaint, Query, Feedback, Other.

Definitions:
- Complaint: the user is unhappy; something is broken, wrong, delayed or missing.
- Query: the user is asking for information.
- Feedback: the user is sharing an opinion, praise or a suggestion, with no problem.
- Other: none of the above fits.

If the message is both unhappy and asking a question, choose Complaint.

Reply with ONLY a JSON object, no extra text, in this exact shape:
{"category": "Complaint", "confidence": 0.92}
confidence is your certainty, a number between 0 and 1.
```

- The user text is sent as a separate user message, never pasted into the instruction, so the message content cannot easily change the instructions.
- The reply is parsed defensively with Jackson: code fences are stripped, JSON is parsed, the category is checked against the allowed list (case-insensitive, then normalised), and confidence is clamped to 0 to 1.
- If the AI returns a valid category but no confidence, our own mapping applies, as the assignment allows: `0.75` for Complaint, Query and Feedback, and `0.55` for Other (Other means "no clear fit", so lower certainty is honest).
- AI call timeout: 10 seconds. On timeout, network error, HTTP error, or invalid AI output, the keyword fallback answers and the server log shows the reason.

## 8. Keyword fallback (demo safety net)

Purpose: the API must still answer correctly in a demo even if the API key is missing or the AI provider is down. It is a safety net, not the main path, and the README says so openly.

Rules, checked in this order (first match wins):

1. **Complaint** keywords: damaged, broken, not working, refund, worst, complaint, issue, problem, delayed, missing, failed, error, unhappy, poor, late, cancelled, wrong.
2. **Query**: ends with `?`, or starts with how, what, when, where, why, can, do, does, is, are, or contains price, charges, timing, available.
3. **Feedback** keywords: great, good, excellent, love, liked, amazing, awesome, suggestion, feedback, happy, satisfied, nice, clean.
4. **Other**: nothing matched.

Fallback confidence: `0.70` when a keyword matched, `0.50` for Other. Lower than a confident AI answer, because keyword matching is weaker, and we say that honestly if asked.

## 9. Project structure

```text
indus-net-text-classification-api-java/
  PRD.md                  this document
  README.md               setup, API example, how AI was used
  EXPLANATION.md          interview notes, file by file
  pom.xml                 Maven build, Spring Boot 3.5, Java 17
  mvnw / mvnw.cmd         Maven wrapper (no Maven install needed)
  .env.example            template, no real key
  .gitignore              target/ and .env ignored
  postman_collection.json
  src/main/java/com/ankit/classification/
    ClassificationApplication.java   entry point, @SpringBootApplication
    controller/
      ClassifyController.java        POST /api/classify, input validation
      HealthController.java          GET /health
    dto/
      ClassifyRequest.java           record, { text }
      ClassifyResponse.java          record, { category, confidence }
      ErrorResponse.java             record, { error }
    service/
      ClassificationService.java     AI-first logic, reply validation, fallback decision
      AiService.java                 AI provider call and prompt
      FallbackClassifier.java        keyword classifier
    exception/
      GlobalExceptionHandler.java    JSON 400/404/500 responses
  src/main/resources/
    application.properties           port and AI settings from env vars
    static/index.html                demo page served at /
  src/test/java/com/ankit/classification/
    FallbackClassifierTest.java
    ClassifyControllerTest.java      MockMvc end-to-end tests
    service/ClassificationServiceTest.java
```

One job per file, so any file can be opened and explained in under a minute.

## 10. Environment variables

| Variable | Required | Default | Meaning |
|---|---|---|---|
| `PORT` | No | `8080` | Port the server listens on |
| `AI_API_KEY` | For AI path | none | API key, kept only in local `.env` or environment |
| `AI_BASE_URL` | No | `https://api.groq.com/openai/v1` | OpenAI-compatible API base URL |
| `AI_MODEL` | No | `openai/gpt-oss-120b` | Model name available on your provider account |
| `AI_TIMEOUT_MS` | No | `10000` | How long to wait for the AI before falling back |

`application.properties` reads these with `${...}` placeholders and imports a local `.env` file if present. The real `.env` is never committed to GitHub; `.env.example` shows the shape with empty values.

## 11. Acceptance criteria (definition of done)

The assignment is done only when every line below is verified, not assumed:

- [x] `./mvnw spring-boot:run` (Windows: `.\mvnw.cmd spring-boot:run`) starts the server with no errors. (verified 23 Dec 2026, packaged jar started, Tomcat up)
- [x] `GET /health` returns `{ "status": "ok" }`. (verified 23 Dec 2026)
- [x] Complaint example returns category `Complaint`. (verified 23 Dec 2026, fallback path)
- [x] Query example returns category `Query`. (verified 23 Dec 2026, MockMvc test)
- [x] Feedback example returns category `Feedback`. (verified 23 Dec 2026, fallback unit test)
- [x] Other example returns category `Other`. (verified 23 Dec 2026, fallback unit test)
- [x] Missing or empty `text` returns 400 with a clear error message. (verified 23 Dec 2026)
- [x] With no API key set, the API still answers via fallback (server log shows fallback was used). (verified 23 Dec 2026 in tests; dummy key in .env also verified env loading and fallback after AI failure)
- [x] With a valid API key set, the API answers via the AI model (server log shows AI was used). (verified 23 Dec 2026 with Ankit's Groq key used transiently, never stored in the project: Complaint 0.99, Query 0.99, Feedback 0.99, Other 0.97, unhappy-question Complaint 0.97, all source=ai; default model changed to openai/gpt-oss-120b because llama-3.3-70b-versatile is no longer available on free Groq accounts)
- [x] `./mvnw test` passes. (verified 23 Dec 2026, 18/18 tests, BUILD SUCCESS)
- [x] README has setup steps, environment variables, API example with sample response, and a "How AI was used" section. (done 23 Dec 2026)
- [ ] Postman collection imports and its requests succeed against the local server.
- [ ] `.env` and `target/` are not in the GitHub repo.
- [ ] GitHub repo is public and the link opens without login.

## 12. Requirement traceability (so nothing from the PDF is missed)

| Assignment requirement | Where it is covered |
|---|---|
| REST API with single POST endpoint | `POST /api/classify` (Section 6) |
| Takes a text string | Request body `{ "text": "..." }` |
| Sends it to an AI model for classification | `AiService.java` (Section 7) |
| Returns category and confidence | Response `{ category, confidence }` |
| Own confidence mapping if AI does not return it | Section 7 mapping rule |
| .NET, Java, Node.js or PHP | Java with Spring Boot chosen (Section 1) |
| Basic controllers, routing, service structure | Section 9 structure |
| Error handling (minimal) | Section 6 error table, `GlobalExceptionHandler.java` |
| Source code in GitHub | Submission checklist (Section 14) |
| README with API example, environment setup, how AI was used | `README.md` |
| Optionally Postman collection | `postman_collection.json` included |

## 13. Risks and how we avoid failing

| Risk | Mitigation |
|---|---|
| No AI API key available at demo time | Keyword fallback answers; get a free Groq key before submission and test the AI path once |
| AI returns text instead of JSON | Defensive parsing, category whitelist check, fallback on invalid output |
| AI provider is slow or down | 10 second timeout, then fallback |
| Model name not available on the account | Model is an env variable; check the provider console and set a model your account can use |
| API key accidentally pushed to GitHub | `.gitignore` covers `.env`; check `git status` before the first push |
| Java version mismatch | `pom.xml` targets Java 17, which runs on Ankit's Java 25 machine as well |
| Interviewer asks a question Ankit cannot answer | `EXPLANATION.md` has file-by-file notes and likely questions with short answers; nothing is in the code that is not in those notes |
| Scope creep (database, login, frontend) | Explicitly out of scope in Section 4; the assignment does not ask for them |

## 14. Next steps, in order

1. **PRD approved** (this document). No code changes after this without updating the PRD.
2. **Scaffold prepared**: project structure, code, README, Postman collection, tests, explanation notes.
3. **Run locally**: `.\mvnw.cmd test`, then `.\mvnw.cmd spring-boot:run`, then test the 4 category examples and the 400 case with curl or Postman. Verify against Section 11.
4. **Add a real AI key**: create `.env` from `.env.example`, put in a Groq (or OpenAI) key, restart, confirm the server log shows the AI path was used.
5. **Push to GitHub**: new public repo, confirm `.env` and `target/` are not in it, open the repo link in a private window to prove it is public.
6. **Submit**: send the GitHub link (and Postman collection if they ask) before the deadline. Deadline still to be confirmed by Ankit.
7. **Prepare to explain**: read `EXPLANATION.md`, run the demo once end to end, keep the 4 example texts ready.

## 15. Open questions for Ankit

- What is the submission deadline, and where is the GitHub link to be sent?
- Do you already have a Groq API key from the earlier project, or should we create a fresh one? (Never paste the key in chat; it goes only in your local `.env`.)
