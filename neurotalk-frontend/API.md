# NeuroTalk REST API contract (for the Spring Boot backend)

Base path: `/api`. JSON unless noted. Auth: `Authorization: Bearer <JWT>` on everything except register/login.
Errors: HTTP 4xx/5xx with `{ "code": "RESUME_INVALID", "message": "Human-readable text" }`. 401 = token missing/expired.
Every resource is user-owned: return 404 for another user's id.

## Auth
| Method | Path | Body | Response |
|---|---|---|---|
| POST | /auth/register | `{name,email,password}` | `{token, user:{id,name,email}}` |
| POST | /auth/login | `{email,password}` | `{token, user}` |
| GET | /auth/me | – | `user` |

## Resumes
| Method | Path | Notes |
|---|---|---|
| GET | /resumes | `[{id,fileName,sizeBytes,uploadedAt,extractionStatus}]` (status: PROCESSING, DONE, FAILED) |
| POST | /resumes | multipart, field `file` (PDF/DOCX, ≤5 MB) → resume object |
| GET | /resumes/{id} | resume + `extractedText` |
| DELETE | /resumes/{id} | 204 |

## Sessions
| Method | Path | Notes |
|---|---|---|
| POST | /sessions | `{resumeId, questionCount}` → `{id,resumeId,resumeName,status,createdAt,questions:[{id,order,text,answerId|null}]}`. Calls the AI provider; may take several seconds. |
| GET | /sessions | `[{id,resumeName,status,createdAt,questionCount,answeredCount}]` (status: IN_PROGRESS, COMPLETED) |
| GET | /sessions/{id} | session with questions |
| POST | /sessions/{id}/complete | → session |
| GET | /sessions/{id}/report | session + `items:[{question, answer|null}]` |
| DELETE | /sessions/{id} | 204 (also deletes recordings) |

## Answers
| Method | Path | Notes |
|---|---|---|
| POST | /sessions/{id}/answers | multipart: `questionId`, and either `audio` (webm) or `text`. Returns answer with `status` PROCESSING or DONE. |
| GET | /answers/{id} | Frontend polls every 1.5 s while `status == "PROCESSING"` |
| GET | /answers/{id}/audio | Streams the recording (frontend appends `?access_token=` – or switch to a fetch+blob approach) |

### Answer object
```json
{
  "id": "a1", "questionId": "q1", "inputType": "AUDIO", "status": "DONE",
  "stages": { "transcription": "DONE", "evaluation": "DONE", "speech": "DONE" },
  "transcript": "…",
  "evaluation": {
    "score": 7,
    "criteria": { "relevance": 4, "clarity": 4, "completeness": 3, "evidence": 3 },
    "strengths": ["…"], "improvements": ["…"], "suggestions": ["…"]
  },
  "speech": {
    "durationSec": 62,
    "metrics": [
      { "key": "pace", "label": "Speaking pace", "value": 142, "unit": "words/min", "quality": "ok" },
      { "key": "energy", "label": "Voice energy", "value": null, "unit": "dB", "quality": "unavailable", "note": "Recording too noisy." }
    ],
    "fillers": [{ "t": 6.2, "word": "um" }],
    "pauses": [{ "start": 10.1, "end": 11.4 }]
  }
}
```
Stage values: PENDING, DONE, FAILED, SKIPPED. Metric keys used by the UI: `pace, fillers, pauses, pitch, energy`. `quality`: `ok | low | unavailable`. Never send guessed values – use `value:null` + `quality:"unavailable"`.
For typed answers: `speech: null`, `stages.transcription/speech = "SKIPPED"`.

## Dashboard
`GET /dashboard/summary` → `{ totalSessions, completedSessions, trend:[{sessionId,date,contentScore,pace}] }`

## CORS / dev
Vite proxies `/api` → `http://localhost:8080`. In Spring, allow origin `http://localhost:5173` if you call the API directly.
