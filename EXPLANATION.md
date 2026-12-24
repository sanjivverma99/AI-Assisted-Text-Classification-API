# Explanation notes: AI Text Classification API (Java + Spring Boot)

For Ankit. Everything in the code is covered here. If a question is not covered, the honest answer is "that was out of scope for this assignment, here is how I would add it".

## The 30-second explanation

"I built a Java and Spring Boot backend with one POST endpoint, `/api/classify`. The controller validates the text, then the service sends it to an AI model with a prompt that defines four categories: Complaint, Query, Feedback and Other, and asks for a JSON-only reply. I validate the AI's reply with Jackson before returning it, category must be one of the four and confidence between 0 and 1. If the AI key is missing or the AI call fails, a simple keyword classifier answers instead, so the API never breaks. The API key comes from an environment variable, never from code."

## Request flow, step by step

1. `ClassificationApplication` with `@SpringBootApplication` starts embedded Tomcat and creates all beans (controllers and services) through component scanning.
2. `ClassifyController` (`@RestController`, `@RequestMapping("/api")`) receives `POST /api/classify`. Jackson converts the JSON body into the `ClassifyRequest` record automatically because of `@RequestBody`.
3. The controller validates: text must exist, not be blank, and be at most 2000 characters. Bad input returns 400 with `{ "error": "..." }`.
4. `ClassificationService` (`@Service`) is the brain: try AI first, validate the reply, fall back to keywords if anything is wrong.
5. `AiService` (`@Service`) reads settings with `@Value` from `application.properties`, which reads environment variables or the local `.env` file. It calls the AI provider with Java's built-in `HttpClient` and a 10 second timeout.
6. `FallbackClassifier` (`@Service`) is the keyword safety net.
7. The controller returns `ClassifyResponse` as JSON with status 200. `GlobalExceptionHandler` (`@RestControllerAdvice`) turns invalid JSON into 400 and unknown routes into 404, always in the same error shape.

## Annotations you must be able to explain

| Annotation | One-line meaning |
|---|---|
| `@SpringBootApplication` | Entry point: auto-configuration + component scan + configuration in one |
| `@RestController` | Controller whose return values become JSON response bodies |
| `@RequestMapping("/api")` | Base path for all endpoints in this controller |
| `@PostMapping("/classify")` / `@GetMapping("/health")` | Maps HTTP method + path to the method |
| `@RequestBody` | Convert the JSON request body into a Java object (Jackson) |
| `@Service` | Business-logic bean, created and managed by Spring |
| `@Value("${ai.api-key:}")` | Inject a property value, empty string if not set |
| `@RestControllerAdvice` + `@ExceptionHandler` | Central place that converts exceptions into JSON error responses |

Dependency injection here is constructor injection: each class declares what it needs in its constructor and Spring passes the beans. That is the recommended style because dependencies are explicit and easy to test.

## Likely questions and short answers

**Why Java and Spring Boot?**
Java is my core language and Spring Boot is already in my PuzzleCare project. The assignment allowed .NET, Java, Node.js or PHP, and Spring Boot gives me embedded Tomcat, Jackson JSON and dependency injection with one starter dependency.

**Why records for DTOs?**
A record is Java's short immutable data class. `ClassifyRequest(String text)` gives constructor, accessor `text()`, equals and toString in one line, and Jackson can convert JSON to and from records.

**Why is there a fallback if the assignment says use AI?**
The AI is the main path. The fallback only runs if the key is missing, the provider is down, or the reply is invalid. It means a demo or a production outage degrades quality instead of returning errors. The server log always shows which path answered (`source=ai` or `source=fallback`), so it is not hidden.

**How does the prompt work?**
It defines each category in one line, gives a tie-break rule (unhappy plus question means Complaint), and demands JSON only in an exact shape. Temperature is 0 so answers are consistent. The user text goes in a separate user message, not inside the instructions.

**What if the AI returns something weird?**
I do not trust it blindly. I strip code fences, parse JSON with Jackson, check the category against the allowed list, and clamp confidence to 0 to 1. If any check fails, the keyword fallback answers.

**Where does confidence come from?**
The model returns it. If it does not, I use my own mapping, which the assignment allows: 0.75 for the three clear categories, 0.55 for Other, because Other means no clear fit. Fallback answers use 0.70 for a keyword match and 0.50 for Other, lower because keyword matching is weaker.

**How is the API key handled?**
Environment variable `AI_API_KEY`, read through `application.properties` placeholders, with an optional local `.env` file imported by Spring. `.env` is in `.gitignore`, and `.env.example` shows the format without a real key.

**Which AI provider?**
The code calls any OpenAI-compatible chat API using Java's `HttpClient`. Default is Groq; switching to OpenAI is only changing `AI_BASE_URL`, `AI_MODEL` and the key, no code change.

**What is the page at localhost:8080?**
A single static HTML file in `src/main/resources/static/index.html` that Spring Boot serves automatically. Its JavaScript calls `POST /api/classify` and displays the result. It is only a demo aid; the assignment is the backend API, and the page contains no classification logic.

**Why no database or login?**
The assignment asks for a single classification endpoint. Storing messages or adding auth would be scope creep. If needed later, I would add Spring Data JPA with a table for message, category, confidence and timestamp, and JWT auth like I used in my PuzzleCare project.

**How did you test it?**
`./mvnw test` runs JUnit tests: fallback classifier for all four categories including the tie-break, AI reply validation (code fences, lowercase category, missing confidence, unknown category, non-JSON), and MockMvc tests for the endpoints including 400 and 404. Tests force an empty API key so they never call a real provider. I also test manually with Postman.

**What are the limits of this design?**
One category per message, English keyword fallback, confidence is the model's self-estimate and not a measured accuracy. For production I would log predictions, measure accuracy on labelled data, and add rate limiting.

## Demo script (2 minutes)

1. `.\mvnw.cmd spring-boot:run`, show the "Started ClassificationApplication" line.
2. Postman: run Complaint, Query, Feedback, Other examples, show each response.
3. Run the missing-text request, show the 400 error.
4. Point at the server log showing `source=ai`.
5. Optional, if asked about failure handling: stop the server, remove the key from `.env`, restart, run the Complaint example again, show it still answers and the log shows `source=fallback`.

## Things not to claim

- Do not claim the fallback is AI. It is keyword matching, a safety net.
- Do not claim confidence is measured accuracy. It is the model's estimate, or our mapping.
- Do not claim a database, auth, or deployment that does not exist.
