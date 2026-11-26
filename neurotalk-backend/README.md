# NeuroTalk Backend

Maven + Java 21 + Spring Boot REST API for the NeuroTalk resume-based interview practice application.

The backend is aligned with the API contract in the supplied `neurotalk-frontend` project. It manages accounts, resume uploads, resume-based interview questions, answer submissions, answer feedback, session reports, dashboard history, and stored audio files.

## 1. Technology stack

| Component | Version / Choice | Purpose |
|---|---|---|
| Java | 21 | Application runtime |
| Build | Apache Maven | Dependency management and build |
| Spring Boot | 4.2.0 | Main application framework |
| Spring Web MVC | Spring Boot managed | REST API and multipart uploads |
| Spring Security | Spring Boot managed | Stateless API security |
| Spring Data JPA | Spring Boot managed | Repository and persistence layer |
| Hibernate ORM | 7.4.15.Final (Spring Boot managed) | JPA implementation, no manual override |
| MySQL | MySQL 8.x recommended | Relational database |
| JWT | JJWT 0.13.0 | Access-token generation and validation |
| Resume parsing | Apache PDFBox 3.0.8, Apache POI 6.0.0 | Extract text from PDF and DOCX |
| AI | Google Gemini through an adapter | Questions and answer-content evaluation |
| Speech analysis | Python FastAPI + faster-whisper + librosa | Transcription and audio measurements |

Spring Boot manages compatible versions of Spring, Hibernate, and its starter dependencies. Do not add a separate Hibernate version unless there is a specific tested reason to override the Boot dependency management.

## 2. Project structure

```text
neurotalk-backend/
├── pom.xml
├── README.md
├── .env.example
├── database/
│   └── create_database.sql
├── docs/
│   ├── ARCHITECTURE.md
│   ├── API_CONTRACT.md
│   ├── AI_PROVIDER.md
│   └── FASTAPI_CONTRACT.md
├── speech-service/
│   ├── main.py
│   ├── requirements.txt
│   └── .env.example
└── src/
    ├── main/
    │   ├── java/com/neurotalk/backend/
    │   │   ├── ai/          # Gemini and local demo AI provider
    │   │   ├── answer/      # Answer storage, processing and audio API
    │   │   ├── auth/        # Registration, login and current-user API
    │   │   ├── common/      # API errors and shared exceptions
    │   │   ├── config/      # JWT, security, CORS, async and HTTP clients
    │   │   ├── dashboard/   # Progress summary and trends
    │   │   ├── interview/   # Sessions and questions
    │   │   ├── resume/      # Resume upload, extraction and management
    │   │   ├── speech/      # Python speech-service client and DTOs
    │   │   ├── storage/     # Local file storage
    │   │   └── user/        # User entity and repository
    │   └── resources/application.yml
    └── test/
```

The Java API and Python speech service are separate processes. The Java API is the main backend. The Python service handles audio-specific workloads and is called by the Java API over HTTP.

## 3. Requirements

Install these before running the project:

1. JDK 21.
2. IntelliJ IDEA with Maven support.
3. MySQL Server 8.x and MySQL Workbench (optional, but useful).
4. Python 3.11 or 3.12 only if you want voice transcription and audio metrics.
5. FFmpeg installed and available through the system `PATH` for the Python speech service.

Spring Boot 4.2.0 requires Java 17 or later and supports Java 21. Its dependency BOM manages Hibernate ORM 7.4.15.Final, Spring Framework, Spring Security, and Spring Data versions together. Use Maven 3.6.3 or later. IntelliJ can import the Maven project from `pom.xml` and download its dependencies.

## 4. Create the database

Open MySQL Workbench and run:

```sql
CREATE DATABASE neurotalk
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

The same statement is available in `database/create_database.sql`. The application uses Hibernate `ddl-auto=update` for local development and creates/updates its tables on first startup.

Before running, make sure MySQL is running and the database username/password are correct.

## 5. Run the Java backend in IntelliJ

1. Extract the ZIP file.
2. Open the extracted `neurotalk-backend` folder in IntelliJ IDEA.
3. When IntelliJ asks, select **Open as Project** and allow it to import the Maven project.
4. Set the Project SDK to **JDK 21**: `File → Project Structure → Project SDK`.
5. Wait for Maven to download dependencies.
6. Open `src/main/resources/application.yml` and check the local MySQL defaults. By default the sample configuration uses `root` / `root`. Change it or set environment variables if your MySQL credentials are different.
7. Run `NeuroTalkApplication.java` using the green Run icon.
8. Check `http://localhost:8080/actuator/health`. It should return `{"status":"UP"}` when the app and database have started successfully.

### IntelliJ environment variables

Use `Run → Edit Configurations → Environment variables` to set values without writing secrets into source files. At minimum, set your database password:

```text
DB_USERNAME=root;DB_PASSWORD=YOUR_MYSQL_PASSWORD;AI_PROVIDER=demo
```

The defaults in `application.yml` are for local development only. `.env.example` is a reference list; Spring Boot does not automatically load a `.env` file.

## 6. Run the Python speech service

The Java backend supports typed answers without the Python service. Voice answers need the Python speech service running.

Open a terminal in `neurotalk-backend/speech-service`:

**Windows PowerShell**

```powershell
py -3.11 -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install -r requirements.txt
uvicorn main:app --host 127.0.0.1 --port 8000
```

**macOS / Linux**

```bash
python3.11 -m venv .venv
source .venv/bin/activate
pip install -r requirements.txt
uvicorn main:app --host 127.0.0.1 --port 8000
```

Check `http://localhost:8000/health`. The first voice answer downloads the Whisper model configured by `WHISPER_MODEL` (default `small`), so the first request may take longer. The speech service uses FFmpeg to convert browser audio before analysis.

If you only want to test registration, resume upload, question generation, typed answers, reports and dashboard history, you can leave the speech service stopped and use typed answers. An audio answer will be marked failed rather than receiving fabricated transcript or speech values when the speech service is unavailable.

## 7. Connect the supplied React frontend

In the frontend project, open its `.env` file and change it to:

```env
VITE_USE_MOCK=false
VITE_API_BASE=/api
```

The supplied `vite.config.js` already proxies `/api` requests to `http://localhost:8080`. Start the frontend using its normal command:

```bash
npm install
npm run dev
```

Open `http://localhost:5173`. The backend permits this origin by default. If you use a different frontend port, update `CORS_ALLOWED_ORIGINS`.

## 8. AI provider modes

The backend has two modes:

- `AI_PROVIDER=demo`: works without an API key. It uses simple local question/evaluation logic for integration testing. It is **not** the production AI evaluation and its score is only a development placeholder.
- `AI_PROVIDER=gemini`: calls the configured Gemini model. Set `GEMINI_API_KEY` and optionally `GEMINI_MODEL`. The default model setting is configurable and can be changed without recompiling the Java code.

For example:

```text
AI_PROVIDER=gemini;GEMINI_API_KEY=YOUR_GOOGLE_AI_STUDIO_KEY;GEMINI_MODEL=gemini-3.8-flash
```

Do not commit API keys or production JWT secrets to Git. Keep them in IntelliJ run configuration environment variables or a secret manager. The AI provider is behind an interface/router so another provider can be added without changing the session and answer controllers.

## 9. Main API routes

All routes start with `/api`. Except registration and login, they require `Authorization: Bearer <token>`.

| Area | Routes |
|---|---|
| Authentication | `POST /auth/register`, `POST /auth/login`, `GET /auth/me` |
| Resumes | `GET /resumes`, `POST /resumes`, `GET /resumes/{id}`, `DELETE /resumes/{id}` |
| Sessions | `POST /sessions`, `GET /sessions`, `GET /sessions/{id}`, `POST /sessions/{id}/complete`, `GET /sessions/{id}/report`, `DELETE /sessions/{id}` |
| Answers | `POST /sessions/{id}/answers`, `GET /answers/{id}`, `GET /answers/{id}/audio` |
| Dashboard | `GET /dashboard/summary` |

Full methods and response fields are listed in `docs/API_CONTRACT.md`. Errors use the frontend's expected shape: `{ "code": "...", "message": "..." }`.

## 10. File and data handling

- Resume uploads accept PDF or DOCX up to 5 MB.
- Audio uploads are limited to 25 MB by default.
- Files are stored in `./storage` by default, outside the Java source directories.
- The database stores file references and extracted text, not file contents as database blobs.
- Each resume, session and answer is checked against the authenticated user. Another user's ID returns 404.
- Passwords are stored as BCrypt hashes. The browser receives a signed JWT access token.
- Audio is streamed only after ownership validation. The audio endpoint supports the `access_token` query parameter used by the supplied browser audio client.

Back up the `storage/` directory together with the MySQL database if you need to preserve uploaded resumes and recordings.

## 11. Build and test

From the folder containing `pom.xml`:

```bash
mvn clean test
mvn spring-boot:run
```

To create the executable JAR:

```bash
mvn clean package
java -jar target/neurotalk-backend-1.0.0.jar
```

The project requires internet access on the first Maven build to download dependencies. The Python speech model also needs network access on first use unless you pre-cache the model.

## 12. Important behaviour and limitations

- AI-generated questions are grounded in extracted resume text. If extraction fails, the user cannot create a session from that resume.
- Answer content is evaluated separately from speech-delivery measures.
- Typed answers receive content feedback only. Speech fields are skipped, not guessed.
- Audio answers are processed asynchronously. The frontend polls `GET /answers/{id}` while the status is `PROCESSING`.
- If audio processing fails, refresh the interview page and resubmit that question after the speech service is available. The backend permits a failed answer to be replaced.
- The backend stores session-level resume text snapshots so deleting a resume does not erase the context needed for existing interview history.
- Metrics such as pace, pause count, pitch variation and voice energy describe the recording. They are not measurements of confidence, personality, honesty, mental health or employability.
- Video analysis and additional interview scenarios are not implemented in this V1 backend.

## Frontend authentication integration

The supplied React frontend is configured for the live backend using `VITE_USE_MOCK=false` and `VITE_API_BASE=/api`. Start Spring Boot on port 8080 and Vite on port 5173. Vite proxies API calls to Spring Boot.

- Registration: `POST /api/auth/register` with `name`, `email`, and `password`.
- Login: `POST /api/auth/login` with `email` and `password`.
- Current user: `GET /api/auth/me` with a Bearer token.

The frontend stores the JWT returned from registration/login and restores the signed-in user by calling `/api/auth/me` after a page refresh. The root URL `/` returns a public service status message; it is not the application UI.
