# Phase 4 — Chat, reconnect, anti-peek, hardening, release

**Goal:** the social features and the safety net: chat and emotes, rejoining, protection against peeking and cheating, hardening, a bot soak test, deployment and a final 8-player playtest.
**Entry:** Phase 3 exit. **Exit:** step 4.9. **Rough effort:** 5 to 10 sessions. **Tag at exit:** `v0.4-release-candidate`.

**Every step:** branch per step; run the full backend suite, frontend unit tests, build and the Playwright suite; log everything.

---

### Step 4.1 — Chat and emotes

**Manual verify:** YES

**Build:** server: `CHAT_SEND` and `CHAT_EMOTE` commands, `ChatService` (validation: max 200 characters, control characters stripped, trimmed, empty rejected; rate limit 5 messages per 5 seconds per player with a clear error; history of the last 100 messages per room held in memory and sent to a rejoining player), public event `CHAT_MESSAGE`. Client: chat panel (collapsible, unread badge), emoji picker (a simple built-in set or a small well-known library; ask before adding a dependency), quick emotes (a fixed set of 8 to 10) that float over the sender's seat for about 3 seconds. Messages render as plain text only.

**Rules covered:** R-CHAT-01 to R-CHAT-04, R-SEC-07.

**Approve only if:** no HTML is ever rendered (React text nodes only); the rate limiter is its own small class with its own tests; chat uses its own thread-safe structure and never holds the game room lock, so a chat flood cannot delay game commands.

**Claude must run and log:** unit tests for validation and rate limiter; integration test for history on rejoin; Playwright: two players chat and see each other's messages; **XSS test**: send `<img src=x onerror=...>` and `<script>` text; assert no element is injected (DOM query), the text displays literally; emote appears at the right seat; spam is throttled with a visible message.

**You test:** chat between two profiles; send an emoji and an emote; paste a very long message; spam the send button; send text with `<b>bold</b>` and confirm it shows literally; rejoin and see history.

**Done when:** logged.

---

### Step 4.2 — Reconnect and disconnect handling

**Manual verify:** YES

**Build:** client stores `{code, playerId, token}` in `localStorage` keyed by room code; on load or socket drop it reconnects automatically (backoff) and receives a full current view plus chat history; server holds the seat for 10 minutes (R-ROOM-04); disconnected badge for others; turn timer keeps running for a disconnected current player (R-TURN-09), so the table is never blocked; a disconnected player's stack window and power timers behave normally (they simply do not act); an active reveal is re-sent on reconnect only until its `expiresAt`; host migration (R-ROOM-05); if every player disconnects the room is cleaned up after 10 minutes (R-ROOM-06); duplicate connection with the same token replaces the old one (last wins).

**Approve only if:** nothing about reconnect resends hidden values beyond an unexpired reveal; the old connection is closed cleanly when replaced; rejoin never lets another person take over a token without it.

**Claude must run and log:** integration tests: disconnect and reconnect during peek, during own turn, during a power, during a stack window, at round summary, during lobby; host disconnect then migration; token reuse from a second connection replaces the first; reconnect after 10 minutes is refused with a clear message; Playwright: refresh the page in each phase and return to the exact state.

**You test**
1. Refresh the page during each phase (peek, your turn, a power prompt, a stack window).
2. Close the tab, reopen the link, rejoin.
3. Turn off Wi-Fi for 20 seconds and back on during a game.
4. Close a laptop lid for 1 minute (as a friend would) and reopen.
5. Have the host leave and confirm a new host is shown.
6. Open the same player in two tabs; confirm the first tab is told it was replaced.

**Done when:** logged.

---

### Step 4.3 — Anti-peek measures

**Manual verify:** YES

**What we can and cannot do (be honest in the UI and docs):** a web page cannot stop screenshots, screen recording or a phone camera (R-SEC-06). We reduce casual peeking and make it visible.

**Build:** client detects `visibilitychange`, window `blur`, fullscreen exit (when fullscreen was used) and the PrintScreen key where the browser reports it; on any trigger during a reveal the reveal hides immediately (the store is cleared) and the client sends `SCREEN_LEFT`; the server broadcasts "<name> left the screen during a reveal" to the table; reveal durations stay short (peek 8 s, power views about 3 s, drawn card shown only while deciding); optional host setting "recommend full screen" (a button; not forced, because it is unreliable on tablets); face-down cards use `user-select: none` and no context menu on cards; a short "fair play" note in the lobby describing the limits.

**Rules covered:** R-PEEK-04, R-SEC-06.

**Approve only if:** no promise in the UI of "screenshots are blocked"; the notice does not accuse (neutral wording).

**Claude must run and log:** Playwright simulates tab-hidden and blur during a peek and during a Queen view: the reveal hides, the server event is broadcast, the other player sees the notice; PrintScreen keydown/keyup handled; no reveal text remains in the DOM after hide.

**You test:** during a peek switch tabs, click another window, press PrintScreen, exit full screen; confirm cards hide and the other profile sees the notice. Take a normal screenshot with your OS tool and note honestly whether the page detected it (expected: often not).

**Done when:** logged with your honest notes on what is and is not detected, copied into RULES R-SEC-06's known limits.

---

### Step 4.4 — Leak audit

**Manual verify:** YES (a "try to cheat" session)

**Goal:** prove hidden cards cannot be read from any surface.

**Surfaces audited (record each as pass/fail in a table in TEST_LOG, AUDIT type):**
1. WebSocket frames received by each client during a full game
2. REST responses
3. DOM (all attributes, text, aria, alt, class, data-*)
4. Redux store contents over time (after reveal expiry)
5. `localStorage` and `sessionStorage`
6. Browser console output in the production build
7. Network panel timing and error messages (do error texts reveal anything?)
8. Backend INFO logs (no hidden values, no tokens)
9. Source maps and bundled code in the production build (no secrets, no test endpoints)
10. Dev and test endpoints absent under `prod`

**Build/Do:** an automated audit in Playwright using the `test` profile's ground-truth endpoint (which exists only under `test`): play a scripted game, capture every WS frame and DOM snapshot for each player, and assert that no card identity appears except in reveals that player was entitled to at that time. Static checks for log and storage. A script that lists every route in the `prod` build.

**Approve only if:** ground truth is available only in the `test` profile and verified absent in `prod`.

**Claude must run and log:** the automated audit; results table by surface; any finding becomes a bug (S1 if a leak).

**You test (try to cheat):** play a game and, with DevTools open, try to find another player's hidden card in Network → WS frames, Elements, Application → Storage, Redux DevTools (should be absent in production build), and the console. Spend 20 minutes honestly trying. Report what you found with the template, even if nothing.

**Done when:** every surface is pass; any leak found is fixed with a regression test and re-audited; logged.

---

### Step 4.5 — Hardening

**Manual verify:** NO (you read the report)

**Build/verify:** validation on every command and message; message size limits and per-player command rate limit (R-SEC-07); explicit allowed origins for REST and WebSocket (no `*`); security headers on the frontend (a basic Content-Security-Policy, `X-Content-Type-Options`, `Referrer-Policy`); no stack traces to clients; errors logged with stack traces; dependency checks (`npm audit`, and a Maven dependency vulnerability check if configured; ask before adding a plugin); confirm the `prod` profile has no dev or test endpoints (R-SEC-05); secrets only from environment variables; health endpoint only exposes minimal info.

**Claude must run and log:** negative tests: malformed JSON, oversized message, unknown command type, wrong token, token of another room, acting out of turn, stacking another player's slot, subscribing to another room's topics, command flood (rate limited), wrong origin rejected; `prod` profile scan for `/dev/**`, `/test/**` and the dev console page (expect not found); dependency audit output with any high or critical issues listed.

**Done when:** all negative tests pass; high/critical vulnerabilities resolved or consciously accepted in DECISIONS; logged.

---

### Step 4.6 — Bot soak test

**Manual verify:** NO

**Goal:** many automated games to find crashes, stuck rooms, memory leaks and races no human playtest would hit.

**Build:** a bot client (Java in tests or a Node script; Claude proposes) that connects over the real WebSocket as 2 to 8 players and plays random legal moves including deliberate wrong stacks and simultaneous stacks, disconnects and reconnects. Run 8 bots × 100 games, plus mixed sizes.

**Assert:** every game reaches GAME_OVER; no exceptions in server logs; invariants (52 cards, slots stable) hold; all rooms are cleaned up afterwards; memory returns near baseline after games (record heap before and after); p95 command-to-view latency recorded.

**Claude must run and log:** the soak run with counts, duration, failures, latency numbers, memory numbers. Failures become S1/S2 bugs with the seed or event log attached.

**Done when:** 100 consecutive 8-player games finish with zero failures; logged.

---

### Step 4.7 — Deployment

**Manual verify:** YES

**Goal:** a public (or invite-only) URL friends can open any time, not just when your laptop is on.

**Prompt:** `Work on step 4.7. Plan mode. Propose two hosting options with monthly cost, setup effort, limits (sleeping free tiers, WebSocket support, single instance), and risks. Do not choose or create accounts; wait for my decision.`

**Needs from you:** choose a host (Claude's options will include a small VPS and a container platform; free tiers that sleep make WebSockets awkward), buy or choose a domain if you want one (optional), create the account yourself (Claude never handles your passwords).

**Build:** Dockerfiles for backend and frontend; environment configuration (`prod` profile, allowed origins, public WebSocket URL, ports); HTTPS and WSS (required by browsers on https pages); health checks; log retention basics; a short `docs/DEPLOY.md` with exact steps and a rollback; one running instance only (rooms are in memory, so restarts end games: document this and the best time to deploy).

**Approve only if:** no secrets in the repo or images; `prod` profile verified; the plan states what happens to live games during a deploy.

**Claude must run and log:** a local container build and run with the `prod` profile; the smoke test list below against the deployed URL.

**You test (smoke test on the deployed URL)**
1. Open the URL on a laptop; create a room; join from a second device (laptop or tablet) on another network.
2. Play a short round with chat.
3. Open the URL on a phone: expect the block screen.
4. Request `/dev/...` and `/actuator/env`: expect not found or denied.
5. Refresh mid-game: rejoin works over WSS.

**Done when:** smoke test passes on the live URL; `docs/DEPLOY.md` exists; logged.

---

### Step 4.8 — Final QA and 8-player playtest

**Manual verify:** YES

**Do**
1. Claude runs the complete regression: backend suite, frontend suite, Playwright suite 3 times, the fuzz test, the leak audit, the bot soak. All logged.
2. You organise an **8-player playtest** on the deployed URL: a full game of at least 3 rounds with chat, stacking races, one deliberate disconnect and rejoin, one deliberate wrong Cambio. A scribe fills Template C.
3. Run a second, smaller playtest (4 players) on tablets, to check touch.
4. Claude triages everything into BUGS.md; fix S1/S2; re-run; re-test the fixed situations yourself.

**Done when:** an 8-player game finished; no S1/S2 open; S3 list agreed; logged.

---

### Step 4.9 — Release checklist and exit

**Release checklist**
- [ ] All rules in RULES.md tagged [C] (or consciously [D]) with tests listed
- [ ] Full automated suites green on the release commit (hash recorded)
- [ ] Fuzz (2000 seeds), soak (100 × 8 players), leak audit, negative tests all passed
- [ ] Anti-peek behaviour documented with its limits
- [ ] No open S1 or S2 bugs; S3 list recorded
- [ ] `prod` has no dev or test endpoints (verified on the live URL)
- [ ] No secrets in git history (ask Claude to scan; rotate anything found)
- [ ] `docs/DEPLOY.md` written; rollback tested once
- [ ] THIRD_PARTY_NOTICES.md complete and matches REFERENCES.md
- [ ] No money features anywhere (H1)
- [ ] Known limitations written in a README section (restart ends games, screenshots cannot be blocked, phones blocked, single server)
- [ ] PROGRESS and phase test report written; DECISIONS up to date

**Tag and merge:** `v0.4-release-candidate`, then after one week of real use with no S1/S2, tag `v1.0`.
**Next:** parking lot review, then `docs/plan/PHASE_5_ACCOUNTS.md` planning.
