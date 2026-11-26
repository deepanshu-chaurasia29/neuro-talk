# NeuroTalk frontend (React + Vite)

This frontend is configured to use the real Spring Boot backend by default.

## Run

1. Start MySQL.
2. Start `NeuroTalkApplication` from the backend project in IntelliJ IDEA.
3. In this folder run:

```bash
npm install
npm run dev
```

4. Open http://localhost:5173 and use the Register or Log in screen.

The `.env` file uses `VITE_USE_MOCK=false` and `VITE_API_BASE=/api`. Vite proxies `/api` to `http://localhost:8080`. Restart the Vite dev server after changing `.env`.

## Authentication behaviour

- Registration sends `{ name, email, password }` to `POST /api/auth/register`.
- Login sends `{ email, password }` to `POST /api/auth/login`.
- The returned JWT is stored in browser local storage and sent as `Authorization: Bearer <token>` for protected requests.
- On page refresh, the frontend calls `GET /api/auth/me` to restore the signed-in user.
- Logout clears the stored token.

See `API.md` for the complete frontend/backend API contract.
