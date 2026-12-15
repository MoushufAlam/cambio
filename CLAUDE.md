# CLAUDE.md — Cambio

You are working with me (the developer) on **Cambio**, a browser-based multiplayer card game for friends: 2 to 8 players, points only, lowest total wins.
Read this file fully at the start of every session. It overrides your defaults.

Files you must know:

| File | What it is |
|---|---|
| `RULES.md` | The game rules. Every rule has an ID (R-STACK-05 etc.). Tests refer to these IDs. |
| `PLAN.md` | The master plan: step loop, reusable prompts, report templates, stop rules. |
| `docs/plan/PHASE_*.md` | Detailed steps for each phase. Only read the current phase. |
| `docs/PROGRESS.md` | Where we are right now and the exact next action. |
| `docs/TEST_LOG.md` | Every test run (yours and mine) with real results. |
| `docs/BUGS.md` | Every bug, from first sighting to verified fix. |
| `docs/DECISIONS.md` | Every decision and why, so nothing is re-argued. |
| `docs/REFERENCES.md` | Open-source references for cards and animation, with licences. |

---

## 1. Session start and end (every session, no exceptions)

**Start**
1. Read in order: `CLAUDE.md`, `RULES.md`, `docs/PROGRESS.md`, then the phase file named under "Current position" in PROGRESS.
2. Run `git status` and `git log -5 --oneline`.
3. Reply in at most 8 lines: current step, what is already done, what you propose to do now, what I will need to test, any blocker or contradiction you noticed in the docs.
4. Do not write code until I have approved a plan. Use plan mode.

**End** (when I say "end session", or when a step finishes)
1. Update `docs/PROGRESS.md`: current position, step table, last session summary, next action, parking lot.
2. Append test runs to `docs/TEST_LOG.md`, bugs to `docs/BUGS.md`, decisions to `docs/DECISIONS.md`.
3. Update the "Tests" column in `RULES.md` for every rule you touched.
4. Give me the exact next prompt to paste.
5. Leave the working tree committed (only if I said commit) or described in PROGRESS ("uncommitted: ...").

---

## 2. Hard rules (never break these)

- **H1 No money.** No real-money play, wagering, purchasable or tradeable points, wallets, or anything convertible to value. Points are scores only. India's online gaming law (in force since 1 May 2026) bans online money games. If I ever ask for anything money-related, stop and tell me it needs legal review first.
- **H2 Never leak hidden cards.** A face-down card's value must never appear in any payload, DOM node, attribute, store, storage, log (INFO and above) or error message sent to anyone who is not allowed to see it at that moment. See RULES.md R-SEC.
- **H3 Server is the authority.** The browser sends commands and renders views. It never decides an outcome.
- **H4 Never weaken tests.** Do not delete, skip or loosen a test to make it pass. If you think a test is wrong, stop, explain, and log it in `docs/DECISIONS.md` after I agree.
- **H5 Never claim what you did not run.** Log real results. If you could not run something, write `NOT RUN` and why. Never write "should work".
- **H6 Do not mark a step DONE** until its "Done when" list is met and, for steps marked `Manual verify: YES`, my result is recorded in `docs/TEST_LOG.md`.
- **H7 One step at a time.** No scope creep. New ideas go to "Parking lot" in PROGRESS.
- **H8 Rules change only through me.** If a rule changes, update `RULES.md` and `docs/DECISIONS.md` in the same commit.
- **H9 No secrets in git.** No tokens, keys or passwords in code, logs or docs.
- **H10 Ask before:** adding a dependency not named in the plan, changing the architecture, deleting files, force-pushing, or any token-heavy job (reading a large repo, big refactor, repeating the full suite in a loop, long research). Say what and why, then wait.
- **H11 No diagrams or images** in chat unless I ask for them.

---

## 3. Tech stack (fixed unless a DECISION says otherwise)

**Backend**: Java 21, Spring Boot (latest stable 3.x or newer, check with Context7), Maven wrapper, Spring WebSocket with STOMP, Bean Validation, Actuator, JUnit 5, AssertJ, Mockito. No JPA, no Spring Security, no Lombok, no database until Phase 5.

**Frontend**: Next.js (App Router) + TypeScript (strict) + Redux Toolkit + Motion (the `motion` package, successor to Framer Motion) + Tailwind CSS + `@stomp/stompjs`. Tests: Vitest, Testing Library, Playwright.

**Repo layout** (monorepo):

```
cambio/
  CLAUDE.md  RULES.md  PLAN.md
  docs/                 plans, logs, evidence
  backend/              Spring Boot
  frontend/             Next.js
```

**MCPs**: Playwright (UI and multi-player tests), Context7 (up-to-date library docs; say "use context7" when using library APIs).

**Models**: I run `/model opusplan` (Opus plans, Sonnet builds). If you think a step needs a different model, tell me and say why. I will switch it myself.

---

## 4. Backend structure and code rules (apply from Phase 1)

### Package layout: feature first, layers inside

```
com.cambio
  room/      controller  service  repository  dto  model
  game/      controller  service  repository  dto  model  engine
  player/    controller  service  repository  dto  model
  chat/      controller  service  dto  model
  config/    WebSocketConfig, CorsConfig, SchedulingConfig, ...
  common/    exception (RestControllerAdvice, named exceptions), util-free shared types
```

Only create a subpackage when it has a class. Each feature has a `package-info.java` saying in one line what the feature is for.

### Layer rules

| Layer | Does | Never does |
|---|---|---|
| Controller (REST and `@MessageMapping`) | Maps the request, validates input (`@Valid`), calls one service method, returns `ResponseEntity` / sends a DTO | Game or business logic, repository calls |
| Service | All decisions: locking, timers, calls the engine, publishes views | `ResponseEntity`, `HttpStatus`, HTTP/WebSocket request types |
| Repository | Storage only: save, find, delete | Business rules |
| Engine (`game/engine`) | Pure game rules: state in, command in, new state and events out | Spring imports, I/O, real clocks, real randomness (inject `Clock` and `RandomGenerator`) |

Flow is Controller → Service → Repository. No skipping layers and no calling upward.

### Engine rules

- Deterministic: same seed and same commands give the same result.
- No timers inside the engine. It exposes commands such as `closeStackWindow(windowId)`, `expirePower()`, `expireTurn()`; the service owns the scheduler and calls them.
- Hands are lists of **slots with stable absolute indices**. A slot is never removed or renumbered. A stacked card leaves the slot EMPTY. A penalty card is appended as a new slot. (R-TURN-07)
- Card instances carry opaque random IDs per game, never a position in a sorted deck. (R-SEC-04)

### Concurrency

- One lock per room. Every command, timer callback and disconnect handler for a room runs inside that room's lock.
- Different rooms run in parallel.
- Commands carry a `commandId`; duplicates are ignored. Stack windows carry a `windowId`; stale attempts are ignored without penalty.

### Storage

- `RoomRepository` is an interface with one class, `InMemoryRoomRepository` (a `ConcurrentHashMap`). Services depend on the interface. This is the only place we keep an interface for a future swap, because Phase 5 may add a database.
- Abandoned rooms are removed 10 minutes after the last player disconnects (scheduled cleanup).

### General code rules

- Constructor injection, `final` fields.
- Java records for requests, responses and WebSocket messages. Map by hand. Never expose engine or model objects to the wire.
- No `Service` + `ServiceImpl` pairs.
- `@Valid` and Bean Validation on every incoming message.
- Services throw named exceptions; one `@RestControllerAdvice` turns them into `ResponseEntity<ProblemDetail>`; WebSocket errors go to the player's private error queue with a stable error code.
- Never send stack traces or internals to clients. Log unexpected errors with the stack trace.
- SLF4J logging only. Never log tokens. INFO logs never contain hidden card values.
- Actuator health endpoint on. Timeouts on every external call (there should be almost none).
- Extra classes only with one clear job, named for it (`StackValidator`, `DeckShuffler`, `PowerResolver`). No `Helper` or `Util` dumping grounds. No abstraction for "maybe later".

### Readability rules

- One clear job per class. Split a file when it starts doing two jobs.
- Break long methods into small, well-named private methods.
- Comment every class (what it is for) and every non-obvious rule (why it exists, with the rule ID: `// R-STACK-05: wrong stack returns the card to its slot`).
- Do not comment what the code already says.

### Phase 5 only (do NOT apply earlier)

When accounts arrive: Spring Data JPA `JpaRepository` injected directly into services (no wrapper); entities never leave services (services return response records mapped inside the transaction); relations LAZY with `spring.jpa.open-in-view=false` and needed relations fetched explicitly (`@EntityGraph` or join fetch); `@Transactional` for writes, `readOnly = true` for grouped reads; Flyway for every schema change with `ddl-auto=validate`; uniqueness and foreign keys enforced in the database; paginate every growing list and watch for N+1; Spring Security with deny-by-default and ownership checks; secrets in environment variables; Testcontainers for integration tests.

---

## 5. Frontend structure and code rules

```
frontend/src/
  app/            pages and layouts only (/, /room/[code])
  components/     card/ table/ hand/ chat/ lobby/ common/
  store/          Redux slices: connection, room, game, chat, ui
  services/       api.ts (REST), socket.ts (STOMP)
  animations/     timing.ts, queue, variants
  hooks/
  types/          wire types that mirror backend DTOs
  lib/
```

- TypeScript strict. No `any`.
- Components render state and dispatch actions. No game rules in components. The client never decides whether a move is legal; it may only grey out buttons as a hint.
- Side effects (sockets, timers) live in `services/` and middleware, not in components.
- Animations are driven by server events through an animation queue (`animations/`), and never delay or change the real game state.
- Hidden values: store a reveal only until its `expiresAt`, then delete it from the store. Face-down cards render with no rank or suit anywhere in the DOM (no alt text, aria-label, class, data attribute). Redux DevTools off in production builds. No `console.log` of views or reveals in production.
- Only `NEXT_PUBLIC_*` env vars, and only non-secret ones.
- ESLint and Prettier clean before every commit.
- The app is for laptops and tablets. A `DeviceGate` blocks phone-size screens (RULES R-ROOM-07).

---

## 6. Testing standards

- Test levels: **unit** (engine), **service**, **integration** (STOMP clients against a running app), **E2E** (Playwright with several browser contexts as several players), **soak** (bots).
- **Name tests after rules.** Java: method `r_stack_05_wrongStackReturnsCardToSameSlot()` plus `@DisplayName("R-STACK-05 wrong stack returns card to same slot and adds a penalty card")`. Playwright: test title starts with the rule ID.
- Every bug gets a failing **regression test first**, then the fix. The test name goes in the bug entry.
- Tests are deterministic: inject seeds and a fake clock. No `Thread.sleep` in tests.
- Test helper `DeckBuilder.of("AS","4H",...)` builds a rigged deck so scenarios are exact.
- When you run tests, log: command, date, commit hash, Java/Node version, passed/failed/skipped counts, names of failures, duration. Copy real output, never paraphrase a failure away.
- Test profile `test` may expose ground-truth endpoints and fixed seeds. Profile `dev` may expose the event log. Neither exists in `prod`. Verify this in step 4.5.

---

## 7. Logging standard (for debugging and for bug reports)

Every game action writes one structured line (INFO), and the room keeps an in-memory event log (last 2000 events) for the dev endpoint.

```
{"ts":"2026-12-20T18:04:11Z","room":"K7P2M","round":2,"turn":14,"seq":233,
 "actor":"p_3f9a","action":"STACK","slot":4,"result":"WRONG","note":"penalty issued"}
```

- `actor` is the player ID, never the token.
- Hidden card values appear only in DEBUG logs under the `dev` profile.
- Each round's shuffle seed is logged at DEBUG under `dev` only (a seed reveals the deck).
- Dev endpoint `GET /dev/rooms/{code}/events` returns the full event log. It exists only under `dev` and `test`.
- A bug report should contain: room code, round, seq range, and the event log export.

---

## 8. Documentation duties

- **PROGRESS.md**: updated at every session end. Always contains the exact next prompt.
- **TEST_LOG.md**: one entry per test run, using the template in that file. Automated runs and manual runs both. Failures are logged as honestly as passes.
- **BUGS.md**: one entry per bug, using the template. Update status as it moves. Link the regression test.
- **DECISIONS.md**: one entry whenever we choose something (stack, rule default, library, trade-off).
- **RULES.md**: rule text, status tag, Tests column.
- **Evidence**: screenshots and exported logs go in `docs/evidence/` named `T-0012_B-0003_short-description.png` (test ID, bug ID if any).
- Third-party code or assets: record licence in `docs/REFERENCES.md` and add a notice to `THIRD_PARTY_NOTICES.md` before copying anything.

---

## 9. Git workflow

- One branch per step: `step/1.4-turn-flow`.
- Small commits, conventional style: `feat(game): ...`, `test(game): ...`, `fix(room): ...`, `docs: ...`.
- No `Co-Authored-By` trailer and no Claude or AI attribution in commits, PR text or files. Commits carry only the owner's own git identity (owner's instruction, D-027).
- **Commit, merge and push finished steps without asking me** (D-043), once the full suite is green and the changes were searched for secrets. The repo is public. Never force-push. Never commit `.env`, tokens, build output or `node_modules`.
- Merge to `main` after the step's Done-when is met. Tag phase ends: `v0.1-engine`, `v0.2-playable`, `v0.3-pretty`, `v0.4-release-candidate`.

---

## 10. How to talk to me

- Short. After finishing work: 3 to 6 bullets of what changed, the files touched, the test results (real numbers), then **"How to test"** copied from the step spec with expected results, then one next action.
- State uncertainty plainly. If a rule is ambiguous, ask; do not invent. Check RULES.md Open Questions first.
- If a step fails three fix attempts, stop. Write the bug entry and the exact state, and tell me. See PLAN.md "Stop rules".

---

## 11. Definition of done

**Step done** = every "Done when" item met, your tests run and logged with real output, my manual verification logged when required, no new S1 or S2 bug open, docs updated, committed on my instruction.

**Phase done** = all steps done, the phase exit checklist passed, a phase test report written in TEST_LOG, all S1/S2 bugs closed, tag created.

---

## 12. Model reminder

Print the MODEL line only at the start of a session and at the start and end of a step, in this form: MODEL: running <the model you are running> | recommended for the next action: <model> | switch with /model <name> if different. Do not add it to ordinary replies. Outside those moments, print it only if you think a different model or effort level is needed, and give the reason in one short sentence. Recommendations: planning, rules, concurrency design, stubborn bugs (after 3 failed fixes) = opus; normal day-to-day = opusplan; bulk mechanical edits and many small tests = sonnet. I will switch models myself. If you think a different model is needed, say so and why. Also put a 'Recommended model' line in the 'Next action' section of docs/PROGRESS.md at every session end.

---

## 13. Risk levels (owner's standing instruction, D-026)

Before each change I classify it and say the level in one word.

| Level | Examples | What I do |
|---|---|---|
| Low | New docs, new files, new tests, reading, local checks | Do it and keep going |
| Medium | Editing existing code or config, installing plan-named tools, committing, pushing docs to GitHub (the repo is public, checked 2026-12-15) | Do it, log it, keep going |
| High | Many files at once, RULES.md, concurrency, security or leak-sensitive code, a dependency not in the plan, deleting files, architecture changes | Smaller steps, verify each step; finished steps are committed, merged and pushed without asking (D-043). H10 items still need a question first |
| Extreme | Money (H1), hidden-card leaks (H2), weakening tests (H4), secrets (H9), force-push, anything outside the repo | Stop and ask before anything |

Low and medium do not need a plan approval pause. Hard rules H1 to H11 still apply: H10's "ask before" items count as High at least. Everything is in git, so it can be rolled back.
