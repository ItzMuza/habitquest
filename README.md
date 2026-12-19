# HabitQuest

Gamified habit tracker with a reading library. Spring Boot (REST API) + React (Vite).

## Run

**Option A: one server (like production).** The built React app lives in `src/main/resources/static`.

```
mvn spring-boot:run          # http://localhost:8080
```

**Option B: React dev mode with hot reload.**

```
mvn spring-boot:run          # API on :8080
cd frontend && npm install && npm run dev    # http://localhost:5173 (proxies /api, /login, /logout to :8080)
```

After changing anything in `frontend/`, run `npm run build` to refresh `src/main/resources/static`.

## Part 4: quiz, medals, achievements

- Finish a book (log the last page) and press **Break the bottle** in the library.
- Quiz: 5 random questions from the book's pool. 5 correct = gold (+100 XP), 4 = silver (+60), 3 = bronze (+30).
  Fewer than 3 gives no medal; retry after 5 minutes. A book keeps its first medal.
- Achievements unlock automatically (habits, streaks, books, medals, reading minutes, level) and give bonus XP.
- Seeded books with questions: Atomic Habits, Deep Work, The Midnight Library, The Creative Act
  (add them with exactly this title and author to get a quiz).
- Admin can add questions: `POST /api/admin/books/{bookId}/questions`
  `{"text": "...", "options": ["right", "wrong", "wrong"], "correctIndex": 0}`.
  To make an admin, set `role = 'ADMIN'` for the user in the `users` table.

## API

| Endpoint | What |
|---|---|
| `POST /login`, `POST /logout` | form login (session cookie) |
| `POST /api/auth/register`, `GET /api/me` | account |
| `GET /api/dashboard`, `POST /api/habits`, `POST /api/habits/{id}/toggle`, `DELETE /api/habits/{id}` | habits |
| `GET/POST /api/library`, `POST /api/library/{id}/start`, `POST /api/library/{id}/log`, `DELETE /api/library/{id}` | library |
| `GET/POST /api/library/{id}/quiz` | quiz for a finished book |
| `GET /api/profile`, `GET /api/achievements` | profile, medals, achievements |
