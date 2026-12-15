# Phase 5 — Accounts, XP, avatars (planned later)

**Do not start until:** Phase 4 is released and friends have played it for a while. Then do a real planning session (plan mode) and replace this outline with detailed steps in the same format as the other phase files.

**Goal:** login, profile, XP, avatars and match history, without rewriting the game.

## Why this should not require a rewrite

- The engine only knows a `playerId`. It does not care how that player logged in.
- Identity is checked in one place (the WebSocket CONNECT interceptor and the REST entry). Guest tokens are replaced there by real authentication.
- `RoomRepository` stays in memory for live rooms; users, XP and match history go to a database.
- Each finished game already produces a clean `GameResult` (players, round scores, final ranking, winner) in Phase 1.

## Outline of steps (to be detailed later)

| Step | Title | Notes |
|---|---|---|
| 5.1 | Decide scope | Login methods (email/password, Google, both?), what a profile holds, what XP means. Keep it points-only; no money (H1). |
| 5.2 | Database setup | PostgreSQL, Flyway migrations, `ddl-auto=validate`, Testcontainers for tests. |
| 5.3 | Users | `user/` feature: entity, `JpaRepository`, service, controller, DTO records; services return response records, entities never leave services. |
| 5.4 | Spring Security + JWT | Learn alongside: deny by default, password hashing, token expiry and refresh, ownership checks. Replace guest identity at the single entry point; keep guest play as an option if wanted. |
| 5.5 | Match history and XP | Save `GameResult` to the database after each game; XP rules (for example per round survived, per win); idempotent so a retried save does not double-count. |
| 5.6 | Avatars | Presets first; uploads later with size, type and content checks and safe storage. |
| 5.7 | Profile UI | Profile page, stats, history, avatar picker. |
| 5.8 | Regression | Phases 1 to 4 suites must still pass; leak audit and negative tests re-run with authentication; migration plan for existing guest rooms. |
| 5.9 | Security review | Rate limits on login, lockout rules, secrets, CORS, cookie/token storage choice and CSRF consequences. |

## Rules for this phase

Use the "Phase 5 only" section of CLAUDE.md (JPA, Flyway, Spring Security, lazy loading, transactions, pagination). Also:

- Passwords are never logged and never stored unhashed.
- No hidden-card data ever goes to the database in a form a profile page could read.
- Any new UI that shows other players' data respects privacy (show only what is public at a table).

## Exit (draft)

Tag `v1.1-accounts`. Same exit checklist as PLAN.md section 10.
