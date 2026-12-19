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

## Part 5: items, penalties, duels

- **Missed habits.** When a day is over and a habit that was due was not completed, the user loses 10 XP (the level can drop).
  Only the last 3 days are checked, so a long break is not punished forever. The dashboard shows missed habits with **Use Armor**.
- **Items.** Armor: gives the XP of one missed habit back and the day counts for the streak. Sword: press **Activate Sword**,
  the next completed habit gives double XP. Items drop from broken bottles and duel wins (chances are in the `drop_rules` table:
  gold 50%, silver 35%, bronze 20%, duel win 40%). Status: AVAILABLE, ARMED (Sword ready), IN_BET, USED. Page: `/inventory`.
- **Duel Arena** (`/arena`). Challenge a rival within 3 levels with a deck of 1 to 3 medal books and a bet (up to 20% of your XP,
  up to 2 items). The bet is locked at once. The rival accepts with an equal bet and a deck, and chooses which of your books you answer about;
  you choose one of theirs. Each player answers 5 questions, 20 seconds each, within 24 hours. More correct answers wins, a tie is decided by time.
  The winner takes both bets and may find an item. Declined, draw or no answer in 24 hours: bets are returned.
- Admin: `GET /api/admin/drops`, `PUT /api/admin/drops/{BOTTLE_GOLD|BOTTLE_SILVER|BOTTLE_BRONZE|DUEL_WIN}` with `{"chancePercent": 50}`.
- Duel books need at least 5 quiz questions (the 4 seeded books have them).

## API

| Endpoint | What |
|---|---|
| `POST /login`, `POST /logout` | form login (session cookie) |
| `POST /api/auth/register`, `GET /api/me` | account |
| `GET /api/dashboard`, `POST /api/habits`, `POST /api/habits/{id}/toggle`, `DELETE /api/habits/{id}` | habits |
| `GET/POST /api/library`, `POST /api/library/{id}/start`, `POST /api/library/{id}/log`, `DELETE /api/library/{id}` | library |
| `GET/POST /api/library/{id}/quiz` | quiz for a finished book |
| `GET /api/profile`, `GET /api/achievements` | profile, medals, achievements |
| `GET /api/items`, `POST /api/items/sword/activate`, `POST /api/habits/missed/{id}/armor` | inventory, Sword, Armor |
| `GET /api/duels`, `GET /api/duels/rivals`, `GET /api/duels/options`, `POST /api/duels` | arena, rivals, deck options, challenge |
| `GET /api/duels/{id}`, `POST /api/duels/{id}/respond`, `POST /api/duels/{id}/pick` | one duel, accept or decline, choose the rival's book |
| `GET/POST /api/duels/{id}/play` | get my 5 questions, send my answers |

## Part 6: community feed, admin panel, bonus modes

- **Feed** (`/feed`). Posts, comments and cheers (likes). A medal can be shared from the quiz result and a duel win from the duel result
  (**Share to feed**). Authors delete their own posts and comments; an admin can delete any of them. Tabs: *For you*, *Your activity*.
- **Weekly leaderboard** (bonus, in the feed sidebar). XP from habits and quiz medals, Monday to Sunday. `GET /api/leaderboard/weekly`.
- **Streak Duel** (bonus, tab in the arena). Each player keeps one of their habits for 7 days, more completed days wins 50 XP.
  The result is settled the next time the list is opened. `GET/POST /api/streak-duels`, `POST /api/streak-duels/{id}/respond`.
- **Admin panel** (`/admin`, role ADMIN): overview, books and quiz questions, achievements, drop chances and item statistics,
  players (send Armor or Sword), feed moderation.

| Endpoint | What |
|---|---|
| `GET /api/feed?scope=all|mine&page=0`, `POST /api/feed/posts`, `POST /api/feed/share`, `DELETE /api/feed/posts/{id}` | feed |
| `POST /api/feed/posts/{id}/like`, `GET/POST /api/feed/posts/{id}/comments`, `DELETE /api/feed/comments/{id}` | cheers, comments |
| `GET /api/leaderboard/weekly` | weekly XP ranking |
| `GET /api/streak-duels`, `/players`, `/habits`, `POST /api/streak-duels`, `POST /api/streak-duels/{id}/respond` | streak duels |
| `GET /api/admin/overview`, `/books`, `/achievements`, `/items`, `/users` (+ `POST`, `PUT`, `DELETE` for books and achievements) | admin |
