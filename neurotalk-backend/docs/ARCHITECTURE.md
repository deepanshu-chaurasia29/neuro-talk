# NeuroTalk backend architecture

## 1. Layered structure

```text
React frontend (Vite :5173)
        |
        | REST / JSON / multipart
        v
Spring Boot API (:8080)
  ├── Controllers       HTTP boundary and request validation
  ├── Services          use cases and business rules
  ├── Repositories      Spring Data JPA interfaces
  ├── Entities           Hibernate persistence model
  ├── AI adapter         Gemini or local demo provider
  ├── Speech client      HTTP client for Python service
  └── Storage service    local resume/audio file storage
        |                         |
        v                         v
MySQL database                 FastAPI (:8000)
                               ├── faster-whisper transcription
                               └── librosa audio measurements
```

## 2. Dependency direction

- Controllers call services. They do not contain persistence or AI prompt logic.
- Services use repositories and other service interfaces.
- JPA entities are never returned directly from REST controllers.
- The AI provider router selects an implementation of `AiProvider`. The rest of the application depends on that abstraction.
- The Java API calls speech processing through `SpeechAnalysisClient`. The Java domain layer does not import Python code or audio libraries.
- `StorageService` owns local path resolution and rejects paths outside the configured storage root.

## 3. Main persistence model

```text
AppUser 1 ─────── * Resume
AppUser 1 ─────── * InterviewSession
Resume  1 ─────── * InterviewSession (optional link)
InterviewSession 1 ─────── * InterviewQuestion
InterviewQuestion 1 ─────── 0..1 InterviewAnswer
```

A session stores `resumeNameSnapshot` and `resumeTextSnapshot`. This means an existing interview report can still refer to the resume context if the user later deletes the original resume record. Deleting a resume only removes the session's live resume link; it does not delete interview sessions.

Answer evaluation and speech payloads are stored as JSON text columns. This keeps the database model independent of future changes to the evaluation or speech DTOs while the API continues returning structured JSON.

## 4. Answer-processing lifecycle

```text
POST answer (multipart)
       |
       v
Validate owner, session, question and input
       |
       v
Save answer + audio file reference
       |
       v
Return status = PROCESSING
       |
       v
Async worker
       |
       +---- typed answer ---- transcript already present; speech = SKIPPED
       |
       +---- audio answer ---- call FastAPI /analyze
       |                         ├── transcript
       |                         └── acoustic metrics
       v
Evaluate transcript with selected AI provider
       |
       v
Persist stages and final status = DONE
       |
       v
Frontend polling GET /answers/{id} receives final response
```

A failed dependency is represented in the answer stage/status; missing values are not replaced with estimated values. When speech analysis fails, the answer is marked `FAILED` and the user can refresh and replace the failed answer after the service is running.

## 5. Security and ownership

JWT tokens are stateless. The request filter validates the signature and loads the user. Every resource query includes the authenticated user's ID. Audio playback accepts the query token only on the audio streaming route because the browser's native audio element cannot reliably add an Authorization header.

Passwords are BCrypt-hashed. CORS defaults to the supplied Vite origin. For production, replace the development JWT secret, restrict CORS to the deployed frontend, use HTTPS, and move file storage to a protected persistent volume or object store.

## 6. Local-first configuration

Database URLs, credentials, ports, storage directories, Gemini API key/model, AI provider selection, speech-service URL, and timeouts are external configuration. Do not commit passwords or API keys. Local schema creation is handled by Hibernate `ddl-auto=update`; use versioned migrations such as Flyway before production deployment.
