# PROGRESS.md

Claude Code: update this file at the end of every session. It is how the project remembers itself.

## Current position

- **Phase:** 2 (Multiplayer) in progress. Phase 1 is DONE and tagged v0.1-engine. Phase 0 still open: 0.5, 0.6, 0.8.
- **Step:** 4.3 anti-peek built (T-0062), owner check left. 4.2 still waits on one answer: should a second tab replace the first? Owner checks of 4.1 and 3.7 open.
- **Phase file to read:** `docs/plan/PHASE_4_RELEASE.md`
- **Overall status:** IN PROGRESS
- **Last updated:** 2026-12-30 by Claude Code
- **Branches:** `main` holds everything up to 4.1 and is pushed to https://github.com/MoushufAlam/cambio (public, owner's choice, D-043).
- **Latest commit:** see `git log -1` on `main`. Backend 351 tests, frontend 168 unit and 64 browser tests pass.
- **Latest tag:** `v0.1-engine`

## Next action (exact)

**Recommended model:** opusplan.

```
I checked hiding and sounds: <your notes>. Second tab: <new tab takes over / keep both>. Then start step 4.4.
```

Still to do with the owner: 0.5 (permissions), 0.6 (orientation check), 0.8 (phase 0 exit).

## Environment (fill in at step 0.1)

| Tool | Version | Date checked |
|---|---|---|
| Java | 21.0.12.1 LTS (Eclipse Temurin) | 2026-12-15 |
| Node | v26.13.1 (LTS) | 2026-12-15 |
| npm | 11.20.0 | 2026-12-15 |
| Git | 2.56.1.windows.1 | 2026-12-15 |
| Claude Code | 2.1.347 (VS Code extension; `claude` is not on PATH) | 2026-12-15 |
| OS | Windows 11 Pro 10.0.26300 | 2026-12-15 |
| Browser(s) | Chrome 158.0.8127.109 | 2026-12-15 |

## Step status

Status values: TODO, PLANNING, BUILDING, TESTING, BLOCKED, DONE.
"Verified by" is who confirmed it works: Claude (automated), Owner (manual), or both.

| Step | Title | Status | Verified by | Date | Notes |
|---|---|---|---|---|---|
| 0.1 | Install and check tools | DONE | Claude (owner delegated, D-030) | 2026-12-15 | Tools checked. Second Chrome profile NOT CHECKED (needed from Phase 2). |
| 0.2 | Create repo and place files | DONE | Claude (owner delegated, D-030) | 2026-12-15 | Files confirmed on GitHub main (T-0008). |
| 0.3 | Start Claude Code and set model | DONE | Claude (owner delegated, D-030) | 2026-12-15 | Owner set the model. |
| 0.4 | Add MCPs (Playwright, Context7) | DONE | Claude (owner delegated, D-030) | 2026-12-15 | T-0001, T-0002. |
| 0.5 | Permissions | TODO | | | |
| 0.6 | Orientation check | TODO | | | |
| 0.7 | Rules sign-off | DONE | Claude (owner delegated, D-030) | 2026-12-15 | Defaults kept for OQ-01 to OQ-15; owner answered OQ-16 to OQ-18; OQ-19 (host powers) and OQ-20 (judging by card totals) proposed. |
| 0.8 | Phase 0 exit | TODO | | | |
| 1.1 | Backend scaffold | DONE | Claude (owner delegated, D-030) | 2026-12-15 | T-0003, T-0008. |
| 1.2 | Cards, deck, shuffler, values | DONE | Claude (owner delegated, D-030) | 2026-12-15 | T-0004. |
| 1.3 | Game setup and dealing | DONE | Claude | 2026-12-15 | T-0005. Manual verify: NO. |
| 1.4 | Peek and turn flow | DONE | Claude | 2026-12-15 | T-0006. Manual verify: NO. |
| 1.5 | Powers | DONE | Claude (owner delegated, D-030) | 2026-12-15 | T-0007. Owner confirmed who sees what when a power is used (D-033). |
| 1.6 | Stack window and penalties | DONE | Claude (owner delegated, D-030) | 2026-12-15 | T-0009. Owner answers built in (D-031 to D-034). |
| 1.7 | Cambio, scoring, multi-round game | DONE | Claude (owner delegated, D-030) | 2026-12-15 | T-0010. Owner confirmed the scoring rules in OQ-20 (+10 to others for a correct call, +20 to a wrong caller). The owner did not hand-check the example numbers; Claude did. |
| 1.8 | Player views and leak tests | DONE | Claude (owner delegated, D-030, D-040) | 2026-12-15 | T-0011. Claude read the sample payloads itself. Power view lasts 10 s and is hidden when the turn ends (R-POWER-10). |
| 1.9 | Simulator and fuzz tests | DONE | Claude (owner delegated, D-030, D-040) | 2026-12-15 | T-0012. Fuzz found B-0001 (fixed). Claude read the simulator output itself. |
| 1.10 | Phase 1 exit review | DONE | Claude (owner delegated, D-030, D-040) | 2026-12-15 | T-0013. Merged to main and tagged v0.1-engine on the owner's word. |
| 2.1 | Rooms and guest identity (REST) | DONE | Claude (owner delegated, D-030, D-040) | 2026-12-15 | T-0014. Claude ran the curl checks on the real server itself. Merged to main and pushed on the owner's word. |
| 2.2 | WebSocket foundation and lobby events | DONE | Claude (owner delegated, D-030, D-040) | 2026-12-15 | T-0015. Merged. |
| 2.3 | Game commands, timers and views over the wire | DONE | Claude (owner delegated, D-030, D-040) | 2026-12-15 | T-0016. Merged. |
| 2.4 | Frontend scaffold and device gate | DONE | Claude (owner delegated, D-030, D-040) | 2026-12-15 | T-0017. Merged. |
| 2.5 | Lobby UI and socket client | DONE | Claude (owner delegated, D-030, D-040) | 2026-12-16 | T-0020. Merged. |
| 2.5b | Kick, lock, leave button, reconnect countdown (owner request) | DONE | Claude | 2026-12-16 | T-0021, R-ROOM-10, D-050, D-051. Merged. |
| 2.6 | Table UI (functional, plain) | MERGED, MANUAL TEST POSTPONED | Claude | 2026-12-16 | T-0022, T-0023, T-0024, D-052 to D-054. Owner said merge; their round with a second person is still to do. |
| 2.7 | Multi-browser E2E tests | DONE | Claude | 2026-12-16 | T-0026. 14 scenarios, suite green 3 times in a row. |
| 2.8 | Make it reachable for friends | DONE | Claude, owner | 2026-12-28 | T-0027 to T-0030, D-056, D-057, B-0006. A remote friend played; the owner accepted the lock fix. |
| 2.9 | Structured playtests | IN PROGRESS | owner | | T-0030 is an informal Playtest B. Open: A (solo), C (6 to 8), formal logs. |
| 2.10 | Phase 2 exit | TODO | | | |
| 3.1 | Reference study (read only) | TODO | | | |
| 3.2 | Visual foundation | TODO | | | |
| 3.3 | Animation system | TODO | | | |
| 3.4 | Core animations | TODO | | | |
| 3.5 | Rule animations | BUILT, owner to check | | | D-074, D-077, T-0056 |
| 3.6 | Sound and polish (optional) | BUILT, owner to listen | | | D-075, T-0048 |
| 3.7 | Visual QA and playtest | OWNER PLAYTEST LEFT | | | T-0058, B-0015 |
| 3.8 | Phase 3 exit | TODO | | | |
| 4.1 | Chat and emotes | TESTING | Claude (automated); owner check left | 2026-12-30 | T-0059, D-080 |
| 4.2 | Reconnect and disconnect handling | BUILDING | Claude (automated) | 2026-12-30 | T-0061 |
| 4.3 | Anti-peek measures | TESTING | Claude (automated); owner check left | 2026-12-30 | T-0062, D-082 |
| 4.4 | Leak audit | TODO | | | |
| 4.5 | Hardening | TODO | | | |
| 4.6 | Bot soak test | TODO | | | |
| 4.7 | Deployment | TODO | | | |
| 4.8 | Final QA and 8-player playtest | TODO | | | |
| 4.9 | Release checklist and exit | TODO | | | |
| 5.x | Accounts (planned later) | TODO | | | |

## Last session summary

2026-12-15: Phase 0 setup (tools, repo, MCPs tested, GitHub). Then, with the owner away, built steps 1.1 to 1.3 on stacked branches using the default answers for the open questions: Spring Boot 4.2.0 scaffold, card/deck/shuffler/values, setup and dealing. 78 automated tests pass; two mutation checks per step showed the tests catch deliberate breakage. Later in the same session: steps 1.4 and 1.5 (turn flow and powers, 123 tests). Nothing from Phase 1 is merged or pushed yet. No bugs.

2026-12-16: step 2.5b from the owner's three complaints: the host can remove a player and lock the room (R-ROOM-10); a Leave room button is in the header; a dropped connection starts a visible countdown (default 60 s, host setting, "Give 60 s more"), the table waits for that player's turn without penalty, then away, then removed after 10 minutes (R-ROOM-04). 295 backend, 83 unit, 19 browser tests.

## Blockers

None.

## Open questions for the owner

See `RULES.md` section 14 (OQ-01 to OQ-15). Answer in step 0.7.

Answered by the owner (D-029): rounds have no maximum; power time is 5 to 30 s.
Still without limits, so the code only refuses nonsense: turn timer (R-TURN-09) is 0 (off) or more; the three penalty values are 0 or more. Say if you want limits.

## Parking lot (ideas and not-now items)

| Date | Idea | Source | Phase it might fit |
|---|---|---|---|
| 2026-12-15 | Blender 3D table, chips, deck box (decided: not now) | owner | after Phase 4 |
| 2026-12-15 | Spectator mode | Claude | after Phase 4 |
| 2026-12-15 | Voice chat (use a call for now) | owner/Claude | after Phase 4 |
| 2026-12-28 | Redesign the timing windows (peek, stack window, power time) to give a little more time; may also change the allowed ranges | owner | Phase 3 (animations change timing anyway) |
| 2026-12-28 | A way back into a room after losing the browser data (private window, other computer): needs some proof of identity, so only with accounts or a rejoin code | Claude | Phase 5 |
| 2026-12-28 | An owner idea for card backs (not yet described); the back is tied to the card style until then | owner | later |
| 2026-12-28 | Phone layout built for real (sketch at /dev/phone); the owner wants it at the very end | owner | after Phase 4 polish, last |
| 2026-12-29 | Steam desktop app (Electron wrapper, $100 fee, server online first; selling needs legal review, H1) | owner | after the game is online and playable |
| 2026-12-15 | Accounts, XP, avatars, match history | owner | Phase 5 |

## Session history

| # | Date | Phase/Step | What was done | Tests run (T-ids) | Bugs (B-ids) | Next |
|---|---|---|---|---|---|---|
| 0 | 2026-12-15 | planning | Rules, plan and docs written in the Claude chat | — | — | Step 0.1 |
| 1 | 2026-12-15 | 0 / 0.1 to 0.4 | Tool check, repo, model reminder rule, MCPs tested, GitHub repo recreated with commits cleaned of the Claude co-author line | T-0001, T-0002 | none | Phase 1 |
| 2 | 2026-12-15 | 1 / 1.1 to 1.3 | Backend scaffold, cards/deck/shuffler/values, setup and dealing. 78 automated tests pass. Built before the 0.7 sign-off at the owner's request | T-0003 to T-0005 | none | Step 1.4 |
| 3 | 2026-12-15 | 1 / 1.4 to 1.5 | Power time range and no round maximum (D-029); peek end, turn flow, reshuffle, timeouts, away players; the four powers. 123 tests pass | T-0006, T-0007 | none | Step 1.6 (use Opus) |
| 4 | 2026-12-15 | 1 / 1.6 | Owner answers (D-030 to D-033); stack window, penalties, timeout penalty, leaving players. 147 tests pass | T-0008, T-0009 | none | Step 1.7 |
| 5 | 2026-12-15 | 1 / 1.7 | Away rule and left players confirmed, host powers recorded (D-034); Cambio, scoring, rounds, standings. 165 tests pass | T-0010 | none | Step 1.8 |
| 6 | 2026-12-15 | 1 / 1.8 | Owner confirmed OQ-19 and OQ-20 (D-035, D-036); player views, event projection, reveals with expiry, leak test. 170 tests pass | T-0011 | none | Step 1.9 |
| 7 | 2026-12-15 | 1 / 1.8 to 1.9 | Power view 10 s and hidden when the turn ends (D-038, D-039); working style (D-040); player views and leak test; simulator and 2000-game fuzz, which found and fixed B-0001. 176 tests pass | T-0011, T-0012 | B-0001 | Step 1.10 |
| 8 | 2026-12-15 | 1 / 1.10 | Phase 1 exit review: rule coverage table complete (67 of 83 rules tested, 16 mapped to later steps), money guard test, Phase 2 plan extended for R-ROOM-08 and R-ROOM-09, Phase 1 report. 177 tests pass | T-0013 | none | Owner says merge and tag, then Phase 2 step 2.1 |
| 9 | 2026-12-15 | 2 / 2.1 | Phase 1 merged, tagged v0.1-engine and pushed. Step 2.1: rooms over REST (create, join, info, leave, host settings), hashed tokens, per-room lock, cleanup of empty rooms, rate limits, error format. Real-server curl run. 209 tests pass | T-0014 | none | Step 2.2 |
| 10 | 2026-12-15 | 2 / 2.2 | GitGuardian alert: player tokens in an evidence file redacted (B-0002), repo found to be public. Step 2.2: secured socket, live lobby, connection tracking, dev console. 222 tests pass | T-0015 | B-0002 | Step 2.3 |
| 11 | 2026-12-15 | 2 / 2.3 | Repo stays public; merge and push without asking (D-043). Step 2.3: the whole game over the socket with timers, private views, host timeout, action log, playable dev console. 248 tests pass | T-0016 | B-0003 | Step 2.4 |
| 12 | 2026-12-15 | 2 / 2.4 | Frontend scaffold: home page with create and join forms, device gate, API service, store; backend CORS allow-list. Backend 250 tests, frontend 24 unit + 9 browser tests pass | T-0017 | none | Step 2.5 |
| 13 | 2026-12-16 | 2 / 2.4b | Owner approved the working site and asked for a better look: researched three game sites, new felt-table theme, card fan, avatars, invite code tiles, self-refreshing room page (D-047). Frontend 30 unit + 9 browser tests pass | T-0018 | none | Step 2.5 |
| 14 | 2026-12-16 | 2 / 2.4d | Owner asked for random seating: new rule R-SETUP-07 (join order, drawn at the start, drawn every round), host setting in the create form, engine, REST, events. Backend 265 tests, frontend 31 unit + 9 browser tests pass | T-0019 | none | Step 2.5 |
| 15 | 2026-12-16 | 2 / 2.5 | Live lobby over the socket: players online or offline, host settings, Start, invite link, reconnect on refresh. Backend 265 tests, frontend 73 unit + 16 browser tests pass | T-0020 | none | Step 2.6 |
| 16 | 2026-12-16 | 2 / 2.5b | Owner: no kick, no leave button, what if someone drops. Remove + Lock room, Leave button, disconnect countdown with host extra time, Step away. Backend 295, frontend 83 unit + 19 browser tests | T-0021 | none | Step 2.6 |
