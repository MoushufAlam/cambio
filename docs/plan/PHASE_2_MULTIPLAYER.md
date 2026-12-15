# Phase 2 — Multiplayer with a plain UI

**Goal:** you and your friends finish a full game in real browsers. The UI is ugly on purpose: buttons and boxes, nothing pretty. We prove rooms, real time, timers, stacking races and rules before spending effort on looks.
**Entry:** Phase 1 exit. **Exit:** step 2.10. **Rough effort:** 5 to 10 sessions. **Tag at exit:** `v0.2-playable`.

**Protocol principles (confirm in plans for 2.2 and 2.3; see DECISIONS D-020, D-021)**
- STOMP over WebSocket. Token in the STOMP CONNECT header, never in the URL. A channel interceptor authenticates it and sets the user. Subscriptions to a room's topics are allowed only for that room's players.
- Commands up: `/app/room/{code}/command` with `{commandId, type, payload}`.
- Private views down: `/user/queue/view` with `{version, view}`.
- Public events down: `/topic/room/{code}/events` (no hidden values, used for animation and the event panel).
- Errors down: `/user/queue/errors` with stable error codes.
- Every view has a `version`; the client ignores older ones. Commands have a `commandId`; duplicates are ignored.
- All timers are server owned (peek, power, stack window, turn). Browsers only show countdowns from `expiresAt`/`closesAt` timestamps.
- One lock per room around every command, timer callback and disconnect.

**Every step:** branch per step; Claude runs and logs the full backend suite; steps touching the frontend also run frontend tests.

---

### Step 2.1 — Rooms and guest identity (REST)

**Manual verify:** YES

**Goal:** create and join rooms over REST, with a secret player token.

**Build:** `RoomController`, `RoomService`, `RoomRepository` (interface) and `InMemoryRoomRepository`, `Room` model with players and settings, `RoomCodeGenerator` (5 chars, unambiguous, collision-checked), `PlayerTokenService` (random 128-bit token, constant-time compare), DTO records, `@Valid`, one `@RestControllerAdvice` returning `ProblemDetail`, scheduled cleanup of empty rooms after 10 minutes.

Endpoints (Claude proposes exact paths in plan): create room (host name + settings) → `{code, playerId, token}`; join room (code + name) → `{playerId, token}`; get room info (public lobby info); leave; host updates settings; host starts game is added in 2.3.

**Rules covered:** R-ROOM-01 to R-ROOM-06, R-ROOM-09 (host powers: the host changes settings only before the game and between rounds; added in Phase 1, see RULES.md), R-SETUP-02, R-SETUP-05, R-SEC-03 (token identity), R-SEC-07 (basic limits).

**Approve only if**
- Controllers contain no logic; services contain no HTTP types; repository stores only.
- Joining and capacity are checked inside the room's lock.
- Names are trimmed, 1 to 20 characters; settings are range-checked.
- Tokens never appear in logs or in any response except to their owner.

**Claude must run and log:** MockMvc tests for every endpoint including error cases (room full at 9th join, unknown code, duplicate names handled, invalid settings, join after start); **concurrency test**: 20 threads join an 8-seat room, exactly 8 succeed; host leaving transfers host; cleanup removes an empty room after the time passes (fake clock).

**You test** (use `curl`, or Postman, or the built-in `curl.exe` on Windows; Claude gives exact commands with your port)
1. Create a room as "Asha" with 3 rounds. Expect a 5-character code and a token.
2. Join as "Ravi" with that code. Expect success. Fetch room info: 2 players.
3. Try to join with a wrong code: expect a clear error (404 style).
4. Try 9 joins: the 9th fails with a clear error.
5. Try an empty name: expect a validation error.

**Done when:** all of the above, logged.

---

### Step 2.2 — WebSocket foundation and lobby events

**Manual verify:** YES

**Goal:** a secured STOMP connection and live lobby updates.

**Build:** `WebSocketConfig` (endpoint, prefixes, allowed origins from config, message size limits, heartbeats), `StompAuthInterceptor` (CONNECT with token → user; reject otherwise), subscription authorisation (only your room), lobby events `PLAYER_JOINED`, `PLAYER_LEFT`, `HOST_CHANGED`, `SETTINGS_CHANGED`, connection tracking (`connected` flag per player with disconnect and reconnect events), a **dev console page** (a plain static HTML file served only under the `dev` profile) that connects with a token, subscribes and shows incoming messages.

**Rules covered:** R-SEC-03, R-ROOM-04, R-ROOM-05.

**Approve only if**
- CONNECT without a valid token is refused.
- A player cannot subscribe to another room's topics or another player's private queue.
- Origins are an explicit allow-list from config, not `*`.
- The dev console page is excluded from `prod`.

**Claude must run and log:** integration tests with a STOMP client: connect with valid token; connect with bad token fails; subscribe to wrong room fails; two clients see joins and leaves; host change; disconnect marks the player disconnected and notifies others; reconnect with the same token restores connected state.

**You test**
1. Create a room with REST (step 2.1), join as a second player.
2. Open the dev console page in two browser tabs (one per player token), connect both.
3. Join a third player via REST: both tabs should show the event.
4. Close one tab: the other should show a disconnect notice.
5. Try to subscribe in the console to a made-up room code: expect a refusal.

**Done when:** logged.

---

### Step 2.3 — Game commands, timers and views over the wire

**Manual verify:** YES

**Goal:** play a full game through the WebSocket using the dev console, with the engine from Phase 1, server timers and per-player views.

**Build:** `GameController` (`@MessageMapping`), `GameService` (lock, engine calls, publishing), `RoomScheduler` (peek end, power expiry, stack window close, turn timeout; each timer callback takes the room lock, checks the window/phase ID is still current, then calls the engine), command types (`START_GAME`, `DRAW_DECK`, `TAKE_DISCARD`, `SWAP`, `DISCARD`, `USE_POWER`, `SKIP_POWER`, `STACK`, `CALL_CAMBIO`, `NEXT_ROUND`, `SCREEN_LEFT`), idempotence by `commandId`, error codes, per-player views with versions, public events, structured action log (CLAUDE.md section 7), dev event-log endpoint (`dev`/`test` only), `test` profile fixed seed option.

**Rules covered:** R-STACK-07, R-STACK-09, R-PEEK-04 (server side), R-TURN-09, R-POWER-05, R-ROOM-08 (a leaving or timed-out player: call the engine's `playerLeft`), R-ROOM-09 (the host's timeout of an absent player: needs one new engine method that puts a player away at once, and `playerLeft` for removal), R-SEC-01 to R-SEC-03, R-SEC-07; all engine rules now reachable over the wire. The service also keeps the active reveals per game (`RevealFactory.update`) and builds views with `ViewProjector` (Phase 1, D-037).

**Approve only if**
- The service never sleeps or blocks on timers; it uses a scheduler.
- A stale timer (for a window that already closed) does nothing.
- Views are produced by the Phase 1 projection only; no ad-hoc DTO leaks card data.
- Rejections go to the acting player only and never reveal why in terms of hidden data (for example, "not your slot" is fine; the actual card is not).

**Claude must run and log**
- Integration test: 3 STOMP clients play a scripted full round with a rigged deck through to Cambio.
- **Stack race test:** 4 clients send stack commands at the same moment for the same window, repeated 100 times: exactly the matching cards leave, no card duplicated or lost, card count stays 52, no exceptions.
- Timer tests with a fake scheduler: peek end, power expiry, stack window close, turn timeout.
- Duplicate `commandId` is ignored.
- Out-of-turn, wrong-player, wrong-phase commands are rejected without state change.
- Leak test over the wire: capture all frames per client and assert no hidden values (the Phase 1 leak test, at wire level).

**You test** (two or three tabs of the dev console, one per player; test profile with the fixed seed so results repeat)
1. Start a game with 3 players. Each console should receive its own peek reveal with an expiry time and, afterwards, nothing.
2. Take a turn: draw from the deck in tab A. Confirm tab B and C see "A drew" but **not** the card.
3. Swap and discard. Confirm the discard top shows in all tabs.
4. Throw a card and, in another tab, send a matching stack within the window. Confirm the stack succeeds. Send a wrong stack: confirm the card is revealed to all, the player gets a penalty slot.
5. Let a stack window expire with no action; confirm the next turn starts.
6. Let a turn time out (set the turn timer low in room settings); confirm the skip.
7. Play until someone calls Cambio; confirm the round summary and scores.

**Done when:** all of the above, logged, plus a saved event log export for the run in `docs/evidence/`.

---

### Step 2.4 — Frontend scaffold and device gate

**Manual verify:** YES

**Build:** Next.js App Router project in `frontend/` with TypeScript strict, ESLint, Prettier, Tailwind, Redux Toolkit, Vitest and Testing Library, Playwright config; `types/` mirroring backend DTOs; `services/api.ts`; home page (name input, create room with settings, join with code); **DeviceGate** component and logic (phone-size screens see a block message; tablets and laptops pass; decision uses viewport width and pointer type, evaluated on the client).

**Rules covered:** R-ROOM-07, R-ROOM-01 (UI to create).

**Approve only if**
- Dependencies limited to those in CLAUDE.md section 3 (ask before any other).
- Device gate logic is a small pure function with unit tests.
- No game rules in components.

**Claude must run and log:** `npm run lint`, `npm test`, `npm run build`; Playwright checks: viewport 390x844 (phone) shows the block screen; 820x1180 (tablet portrait) and 1366x768 (laptop) show the home page; create-room and join forms call the backend (E2E against the running backend).

**You test**
1. Run backend and frontend. Open `http://localhost:3000` in Chrome.
2. Open DevTools device toolbar and choose an iPhone: expect the block message. Choose iPad: expect the page.
3. Shrink the window width below about 768 px: expect the block message; widen it: expect it to go away.
4. Create a room: expect to be taken to a lobby page with a code (lobby UI comes in 2.5).

**Done when:** logged.

**Note:** the gate is a courtesy, not security. A determined user can bypass it with desktop mode and that is acceptable.

---

### Step 2.5 — Lobby UI and socket client

**Manual verify:** YES

**Build:** `services/socket.ts` (STOMP client, token in CONNECT header, subscribes to the private view/errors queues and public events, simple reconnect with backoff), Redux slices (`connection`, `room`, `game`, `chat` placeholder, `ui`), lobby page at `/room/[code]`: players with connected indicator, host badge, copy code and copy link, host settings (rounds, min circles, peek seconds, stack seconds, power seconds, turn seconds, penalty values), start button (host only, 2 or more players), kick not needed.

Token storage: keep the token in `localStorage` keyed by room code so a refresh can rejoin (full rejoin behaviour is step 4.2). Note for testing: two players in the **same browser profile** share localStorage; use a second Chrome profile or an incognito window per extra player.

**Rules covered:** R-ROOM-01, R-ROOM-03 to R-ROOM-05.

**Claude must run and log:** component tests; Playwright with two browser contexts: host creates, guest joins by code, both see each other; host changes rounds, guest sees it; guest closes the tab, host sees the disconnected indicator; host cannot start with one player; start with two works.

**You test:** two browser windows (profile A and profile B/incognito): create, join, change settings, see live updates, leave, rejoin by refreshing, copy link and open it in the other window.

**Done when:** logged.

---

### Step 2.6 — Table UI (functional, plain)

**Manual verify:** YES

**Goal:** everything playable, nothing pretty. This UI will be restyled in Phase 3, so keep components small and the view-to-UI mapping clean.

**Build:** table page: each player's slots as labelled boxes (slot numbers visible), face-down shown as plain "?" boxes, EMPTY shown as dashed; draw pile with count; discard pile with the top card as text (for example `7 of Hearts`); action buttons that appear only when valid (Draw, Take discard, Swap into slot N, Discard, Call Cambio); power targeting by clicking slots with clear prompts; stack: a button on each of your own occupied slots during the window, with a countdown from `closesAt`; reveal panel with countdown from `expiresAt` that is cleared from the store at expiry; wrong-stack flash panel; scores and round summary; connection indicator; a collapsible **debug event panel** listing public events (kept for later bug reports); Redux DevTools disabled in production builds.

**Rules covered:** all gameplay rules through the UI; R-PEEK-04 (client side comes in 4.3).

**Approve only if**
- The component never decides legality; buttons mirror server-provided `allowedActions` (add this to the view if it is not there).
- Hidden values live in the store only until `expiresAt`.
- Face-down slots have no rank or suit anywhere in the DOM (test with an attribute scan).

**Claude must run and log:** component tests for each state (peek, my turn, awaiting placement, awaiting power, stack window, round over); DOM scan test for leaks; `npm run build` passes.

**You test:** with two browser profiles play one short round manually (rounds = 1, 2 players): peek, draw, swap, throw a power card and use it, stack correctly, stack wrongly, call Cambio, read the scores. Report with the REPORT template.

**Done when:** a 2-player round completes by hand with no UI dead ends; logged.

---

### Step 2.7 — Multi-browser E2E tests

**Manual verify:** NO (you read the report)

**Goal:** automated play with several players in several browser contexts, deterministic via the `test` profile fixed seed or rigged deck.

**Build:** Playwright suite with helpers for "player N does X". Scenarios (each titled with its rule IDs): full 3-player round to a correct Cambio; wrong Cambio (tie); correct stack and wrong stack with exact slot assertions; Ace, King, Queen and Jack in play; Queen-shows-Queen-then-stack story; deck exhaustion with reshuffle; automatic Cambio by emptied hand; host changes mid-lobby; 4-player run with simultaneous stacking by three players; a full 2-round game with final ranking.

**Claude must run and log:** the suite (3 runs to detect flakiness; list any flaky test and fix its cause, never add retries to hide it), HTML report location, traces of failures kept out of git.

**You test:** open the Playwright HTML report (`npx playwright show-report`) and look at one passing and (if any) one failing run's trace.

**Done when:** all scenarios pass 3 runs in a row; logged.

---

### Step 2.8 — Make it reachable for friends

**Manual verify:** YES

**Goal:** friends outside your Wi-Fi can open it, without paying for hosting yet.

**Approach:** Claude proposes the simplest of: (a) same Wi-Fi via your laptop's local address (frontend and backend bound to all interfaces, CORS and WebSocket allowed origins set to that address), or (b) a tunnel tool (for example Cloudflare Tunnel or ngrok) that gives an https URL to your running laptop, one for the frontend and one for the backend (or a reverse proxy so both share one address). Claude states the pros, cons, cost and security caveats of its choice and waits for your approval (H10).

**Approve only if:** nothing sensitive is exposed (dev endpoints and the dev console are off or restricted when you share a tunnel; run with the `prod`-like profile for sharing unless a test needs `dev`); the allowed-origins list is updated to the exact public address; the plan says how to shut it down.

**You test:** share the link with one friend on mobile data using a **laptop**; they join the room; you both complete a short round. Note latency feel.

**Done when:** a remote friend completed a round; logged with any lag notes. Your laptop must stay awake and online while friends play.

---

### Step 2.9 — Structured playtests

**Manual verify:** YES (the point of the step)

**Goal:** find rule mismatches, race conditions and UX problems with real people, and record them properly.

**Sessions**
- **Playtest A (solo, 15 to 30 minutes):** you alone with 2 or 3 browser profiles, one full game. Aim to break it: spam stack buttons, refresh mid-turn, close tabs.
- **Playtest B (4 friends, about 45 minutes):** at least 3 rounds. One person is the **scribe** with TEST_LOG Template C open, noting timestamps for anything odd.
- **Playtest C (6 to 8 friends):** at least 1 full round at maximum size. Watch the stack window and turn flow with many people.

**Before each:** note the commit hash (`git rev-parse --short HEAD`), enable the dev event log, tell friends this is rough.
**After each:** fill TEST_LOG Template C, export the event logs of any odd moment to `docs/evidence/`, paste into Claude Code with P-REPORT. Rule feelings go through P-RULE-CHANGE, not bug entries.

**Claude's job after each session:** triage into BUGS.md (severity), RULES change requests into DECISIONS, and propose the order to fix. Then fix with the loop in PLAN.md and ask you to re-test the failing situations.

**Done when:** A, B and C each logged; no S1/S2 open; a list of S3 items exists; you decided whether the rules now feel right.

---

### Step 2.10 — Phase 2 exit

**Do:** paste P-DONE-CHECK for the whole phase and write the Phase 2 test report (Template D).

**Exit checklist:** PLAN.md section 10, plus
- [ ] A full game was completed by real friends (A, B, C logged)
- [ ] Stack race test and wire-level leak test pass
- [ ] All timers covered by tests
- [ ] No dev endpoints reachable in the `prod` profile (check by starting with `prod` and requesting `/dev/...`: expect not found)
- [ ] Rules tables in RULES.md updated with real playtest outcomes

**Tag and merge:** `v0.2-playable`. **Next:** `docs/plan/PHASE_3_LOOKS.md`, step 3.1.
