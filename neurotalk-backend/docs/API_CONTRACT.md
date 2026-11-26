# REST API contract

Base path: `/api`. Requests and responses are JSON except resume/audio multipart uploads and audio streaming. `POST /auth/register` and `POST /auth/login` are public. All other routes require a Bearer JWT.

## Auth

- `POST /auth/register` body: `{ "name": "Alex", "email": "alex@example.com", "password": "at-least-8-characters" }`
- `POST /auth/login` body: `{ "email": "alex@example.com", "password": "..." }`
- `GET /auth/me` returns `{ "id", "name", "email" }`

Register/login return `{ "token", "user": { "id", "name", "email" } }`.

## Resumes

- `GET /resumes` returns an array: `{ id, fileName, sizeBytes, uploadedAt, extractionStatus }`.
- `POST /resumes` accepts multipart field `file`. Supports PDF and DOCX up to 5 MB.
- `GET /resumes/{id}` returns the resume and `extractedText`.
- `DELETE /resumes/{id}` returns 204. Linked sessions remain and keep their original resume name/text snapshot.

`extractionStatus` is `PROCESSING`, `DONE`, or `FAILED`.

## Interview sessions

- `POST /sessions` body: `{ "resumeId": "...", "questionCount": 3 }`; supported question counts are 3 and 5.
- `GET /sessions` returns session list items with `questionCount` and `answeredCount`.
- `GET /sessions/{id}` returns session questions and each question's `answerId`.
- `POST /sessions/{id}/complete` completes a session only after every answer has status `DONE`.
- `GET /sessions/{id}/report` returns `{ id, resumeName, status, createdAt, items: [{ question, answer }] }`.
- `DELETE /sessions/{id}` deletes its answers, recordings, questions and session record.

## Answers

- `POST /sessions/{id}/answers` accepts multipart `questionId` plus exactly one of `audio` or `text`.
- `GET /answers/{id}` returns answer status, pipeline stages, transcript, evaluation and speech metrics.
- `GET /answers/{id}/audio` streams the stored recording. For the supplied frontend, `?access_token=<JWT>` is accepted on this route.

Answer `status`: `PROCESSING`, `DONE`, `FAILED`.

Stage values: `PENDING`, `DONE`, `FAILED`, `SKIPPED`.

For typed answers, transcription and speech stages are `SKIPPED`, and `speech` is `null`.

For audio answers, the speech service returns metrics with keys `pace`, `fillers`, `pauses`, `pitch`, and `energy`. Unreliable readings use `value: null` and `quality: unavailable`.

## Dashboard

`GET /dashboard/summary` returns:

```json
{
  "totalSessions": 4,
  "completedSessions": 2,
  "trend": [
    {"sessionId":"...", "date":"2026-11-24T12:00:00Z", "contentScore":7.2, "pace":132.5}
  ]
}
```

Only completed sessions are included in the trend. Pace is `null` if there are no usable audio pace values for that session.

## Errors

Errors use the frontend-compatible format:

```json
{"code":"RESUME_NOT_READY","message":"This resume does not have readable extracted text."}
```

Resources owned by another user are returned as 404 to avoid disclosing whether another user's ID exists.
