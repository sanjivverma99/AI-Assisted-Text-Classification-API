
# AI-Assisted Text Classification API (Java + Spring Boot)

A small backend service that classifies a piece of text into one of four categories: **Complaint**, **Query**, **Feedback**, or **Other**, using an AI model. It returns the category with a confidence score.

Built with **Java 17+ and Spring Boot 3.5** (Maven). The code is split into controllers, DTOs and services, so each file has one clear job.

## How it works

1. The client sends `POST /api/classify` with a text string.
2. The controller validates the input.
3. The classification service sends the text to an AI model with a prompt that defines the four categories and asks for a JSON-only reply.
4. The AI reply is validated (category must be one of the four, confidence must be between 0 and 1) before it is returned.
5. If the AI key is missing, the AI call times out, or the AI returns invalid output, a simple keyword classifier answers instead, so the API never breaks. The server log shows which path answered (`source=ai` or `source=fallback`).

## Setup

Requirements: Java 17 or newer (Java 21/25 also work). Maven does not need to be installed; the project includes the Maven wrapper (`mvnw`).

Copy the environment template and add your AI API key (PowerShell: `Copy-Item .env.example .env`):

```bash
cp .env.example .env
```

```env
PORT=8080
AI_API_KEY=your_key_here
AI_BASE_URL=https://api.groq.com/openai/v1
AI_MODEL=openai/gpt-oss-120b
AI_TIMEOUT_MS=10000
```

Notes:

- Any OpenAI-compatible provider works. The defaults above use Groq. For OpenAI, set `AI_BASE_URL=https://api.openai.com/v1` and an OpenAI model name in `AI_MODEL`.
- Make sure `AI_MODEL` is a model your account can actually use; check your provider's console if calls fail.
- `.env` is listed in `.gitignore` and must never be committed. `application.properties` reads the values from the environment or the local `.env` file.
- Without an API key the service still runs, using the keyword fallback.

Run the tests:

```bash
./mvnw test          # Windows: .\mvnw.cmd test
```

Start the server:

```bash
./mvnw spring-boot:run          # Windows: .\mvnw.cmd spring-boot:run
```

The server starts on `http://localhost:8080`. Open that address in a browser to see the demo page: type a message, press Classify, and it shows the category, confidence and raw JSON by calling the same API. The page is only a visual aid; the assignment deliverable is the API.

## API

### POST /api/classify

Request:

```bash
curl -X POST http://localhost:8080/api/classify \
  -H "Content-Type: application/json" \
  -d '{"text": "My order arrived damaged and nobody replied to my mail"}'
```

Response `200 OK`:

```json
{ "category": "Complaint", "confidence": 0.92 }
```

More examples:

| Input text | Expected category |
|---|---|
| `My order arrived damaged and nobody replied to my mail` | Complaint |
| `What are your delivery charges for Kolkata?` | Query |
| `The new app design looks clean and easy to use` | Feedback |
| `Meeting moved to 4 PM tomorrow` | Other |

### Errors

| Case | Status | Response |
|---|---|---|
| Missing or empty `text` | 400 | `{ "error": "Field 'text' is required and must be a non-empty string" }` |
| `text` longer than 2000 characters | 400 | `{ "error": "Field 'text' must be at most 2000 characters" }` |
| Invalid JSON body | 400 | `{ "error": "Request body must be valid JSON" }` |
| Unknown route | 404 | `{ "error": "Route not found" }` |

### GET /health

Returns `{ "status": "ok" }`. Only used to check the server is running.

## How AI was used

The AI model does the actual classification. The service sends one chat request with `temperature: 0` (for consistent answers) and this system prompt:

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

Design choices worth noting:

- The category definitions and the tie-break rule (unhappy question = Complaint) are written into the prompt, so the model's behaviour is predictable and explainable.
- The user text is sent as a separate user message, not pasted into the instructions.
- The reply is not trusted blindly: code fences are stripped, JSON is parsed with Jackson, the category is checked against the allowed list, and confidence is clamped to 0 to 1.
- If the AI returns a valid category but no confidence, a simple mapping is used: 0.75 for Complaint, Query and Feedback, 0.55 for Other.
- A 10 second timeout plus a keyword fallback means an AI outage degrades the answer quality instead of breaking the API.

## Project structure

```text
src/main/java/com/ankit/classification/
  ClassificationApplication.java     entry point (@SpringBootApplication)
  controller/ClassifyController.java POST /api/classify, input validation
  controller/HealthController.java   GET /health
  dto/ClassifyRequest.java           request record { text }
  dto/ClassifyResponse.java          response record { category, confidence }
  dto/ErrorResponse.java             error record { error }
  service/ClassificationService.java AI-first logic, reply validation, fallback decision
  service/AiService.java             AI provider call (Java HttpClient) and prompt
  service/FallbackClassifier.java    keyword classifier (safety net)
  exception/GlobalExceptionHandler.java  JSON 400/404/500 responses
src/main/resources/application.properties  port and AI settings from env vars
src/main/resources/static/index.html       demo page served at /
src/test/java/...                    JUnit tests (fallback, reply validation, MockMvc API tests)
postman_collection.json              ready-to-import Postman requests
PRD.md                               product requirements and acceptance criteria
EXPLANATION.md                       notes for explaining the project
```

## Tests

```bash
./mvnw test
```

Tests cover the keyword fallback (all four categories, including the unhappy-question tie-break), AI reply validation (code fences, lowercase category, missing confidence, unknown category, non-JSON), and the API endpoints through MockMvc (health, classify examples, 400 and 404 cases). Tests force an empty API key, so they never call a real AI provider.

## Postman

Import `postman_collection.json` into Postman. It contains the health check, one request per category, and the missing-text error case. The `baseUrl` variable defaults to `http://localhost:8080`.


