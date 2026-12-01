# COMP3011 Assignment 1 — Speech-to-Text Web Application

A Spring Boot web application that records audio in the browser, sends it to a Java REST backend,
and returns a text transcription obtained from OpenAI's `gpt-4o-mini-transcribe` model
(`https://api.openai.com/v1/audio/transcriptions`). The backend also exposes administrative and
statistics endpoints as defined in `docs/assignment1api.yaml`.

## Tech Stack

- Java 25
- Spring Boot 4.1.1 (Spring Web MVC, RestClient, Apache HttpClient 5)
- Maven (Maven Wrapper included — no separate Maven install required)

## Requirements

- **JDK 25** installed and on `PATH` (check with `java -version`).
- **Internet access** — required to download Maven dependencies on first build, and at runtime
  to call the OpenAI API.
- A valid **OpenAI API key** with access to `gpt-4o-mini-transcribe`.

## Configuration — OpenAI API Key

The application reads the API key **only** from the `OPENAI_API_KEY` environment variable at
runtime (see `application.yml` / `OpenAiProperties`). It is never hardcoded, logged, or committed
to source control. Step to run it:

**Terminal (macOS/Linux):**

```bash
export OPENAI_API_KEY="sk-...your-key..."
```

**Eclipse / Spring Tool Suite:**
Run As → Run Configurations... → tab Environment
add 'OPENAI_API_KEY=sk-...your-key...'→ Apply.

## Build and Test

```bash
# macOS / Linux
./mvnw test
./mvnw package
```

## Running the Application

**1. Maven Spring Boot plugin (development):**

```bash
./mvnw spring-boot:run
```

**2. Packaged executable JAR:**

```bash
./mvnw package
java -jar target/Assignment1-0.0.1-SNAPSHOT.jar
```

**3. From an IDE (Eclipse / Spring Tool Suite / IntelliJ):**
Set `OPENAI_API_KEY` in the Run Configuration's Environment tab,
then run `Assignment1Application.java` as a Spring Boot App / Java Application.

Once running, open: **http://localhost:8080/**

### Port already in use

**macOS / Linux:**

```bash
lsof -i:8080
kill -9 <PID>
```

## Testing

All tests run offline (`./mvnw test`) using a `FakeSttClient` test double instead of the real
OpenAI API — no `OPENAI_API_KEY` or network access is required to run the test suite.

`Assignment1ApplicationTests.contextLoads` - Confirms the full Spring wiring (controllers, services, config, client beans) is valid end-to-end
result: Application context starts with no exceptions.

`TranscriptionServiceTest.testSttClientAndReturnTranscript` - Verifies `TranscriptionService` correctly delegates to `SttClient` it is givenindependent of any real STT provider.
result: Returns exactly the fake transcript text.

`TranscriptionControllerTest.uploadAudioandReturnFakeTranscript` - Exercises the real `/getAudio` HTTP endpoint (multipart parsing → service → JSON response) using `@WebMvcTest` with a stubbed STT client.
result: `200 OK`, JSON content type, `transcriptionText` field equals the stub value.

`TranscriptionControllerTest.rejectsRequestWithoutAudio` - Verifies the endpoint's input validation when the `audio` part is missing.
result: `400 Bad Request`.

`ShutDownTest.returns202ForShutdownRequest` - Verifies the happy-path contract of `/api/v1/admin/shutdown` against `docs/assignment1api.yaml`.
result:`202 Accepted` with the documented message body.

`ShutDownTest.returns409ForShutdownRequest` - Verifies the conflict path when shutdown is requested a second time.
result: Second call returns `409 Conflict` with the documented `ErrorResponse` fields.

`ShutDownTest.concurrentShutdownCalls` - Non-functional/concurrency test: fires 20 simultaneous shutdown requests to check the request is only honoured once.
result: Exactly one `202`, the other nineteen `409`.

`GlobalStatsEndpointTest.returnsCurrentGlobalTokenTotals` - Verifies token-usage aggregation (`ServerService`) is exposed correctly through `/api/v1/global/stats`.
result: Endpoint returns exactly the token counts that were added.

## Using the Web Page

1. Click **Start Recording** and grant microphone access when prompted.
2. Speak, then click **End Recording**.
3. The recorded audio is uploaded to the backend; the transcription appears on the page
   (typically within a few seconds for short recordings).
4. The page automatically resets and is ready for a new recording.
   docs/assignment1api.yaml

Full OpenAPI contract for the admin/statistics endpoints: [`docs/assignment1api.yaml`](docs/assignment1api.yaml)

````
Quick manual checks:
```bash
curl -i http://localhost:8080/api/v1/admin/uptime
curl -i http://localhost:8080/api/v1/global/stats
curl -i -X POST http://localhost:8080/api/v1/admin/shutdown
````
