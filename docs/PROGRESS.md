# PROGRESS.md

Claude Code: update this file at the end of every session. It is how the project remembers itself.

## Current position

- **Phase:** 1 (Rules engine), started before Phase 0 finished at the owner's request. Phase 0 still open: 0.5 to 0.8.
- **Step:** 1.5 built and tested (steps 1.1 to 1.5 all TESTING, waiting for owner checks); next is 1.6
- **Phase file to read:** `docs/plan/PHASE_1_RULES_ENGINE.md`
- **Overall status:** IN PROGRESS
- **Last updated:** 2026-12-15 by Claude Code
- **Branches (not merged, not pushed):** stacked `step/1.1-backend-scaffold` -> `1.2-cards-deck` -> `1.3-setup-dealing` -> `1.4-turn-flow` -> `1.5-powers` (current). `main` is at `830a780` and is pushed to https://github.com/MoushufAlam/cambio (private).
- **Latest commit:** see `git log -1` on `step/1.5-powers`. 123 backend tests pass.
- **Latest tag:** none

## Next action (exact)

**Recommended model:** opus for step 1.6 (stacking and penalties: the plan calls it the most delicate part, and it is rules and ordering design). Switch with `/model opus`, then go back to `/model opusplan` after.

Paste this to continue:

```
Continue with step 1.6 (stack window and penalties) from docs/plan/PHASE_1_RULES_ENGINE.md on a new branch step/1.6-stack-penalties, building on step/1.5-powers. Use the default answers for OQ-03, OQ-04 and OQ-11. Ask me about anything in R-STACK or R-PEN that is unclear before you invent it.
```

Owner checks waiting (none urgent, in this order):
1. Step 1.5 (Manual verify: YES): read the 6 key assertions in `docs/TEST_LOG.md` entry T-0007 and say if they match how you play. The test names are in `backend/src/test/java/com/cambio/game/engine/PowerTest.java`.
2. Step 1.1 light check: `cd backend`, `./mvnw test`, `./mvnw spring-boot:run`, open http://localhost:8080/actuator/health (expect status UP, plus a "groups" part, which is normal), Ctrl+C.
3. Skim the test names of 1.2 to 1.4 and confirm the card values (Ace 1, 2 to 10, J/Q/K 10).
4. Open https://github.com/MoushufAlam/cambio and confirm CLAUDE.md, RULES.md, PLAN.md, docs/ are there (closes 0.2).
5. Step 0.7: answer OQ-01 to OQ-18 in RULES.md section 14 ("Accept" is fine). New since last time: OQ-16 (timeout while holding a card), OQ-17 (how an away player returns), OQ-18 (does the table see who looked at which slot). Steps 1.2 to 1.5 used the defaults, so a changed answer means rework there.
6. Steps 0.5 (permissions) and 0.6 (orientation check) are still to do with you.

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
| 0.1 | Install and check tools | TESTING | Claude | 2026-12-15 | All tools found. `claude` is not on PATH; the copy inside the VS Code extension prints 2.1.347. Needs owner confirmation. Second Chrome profile NOT CHECKED (needed from Phase 2). |
| 0.2 | Create repo and place files | TESTING | Claude | 2026-12-15 | Done: repo, `.gitignore`, files, commits, pushed to GitHub. Left: owner confirms the GitHub page shows CLAUDE.md, RULES.md, PLAN.md and docs/. |
| 0.3 | Start Claude Code and set model | TESTING | Claude | 2026-12-15 | Files listed, Environment table filled. Left: owner sets `/model opusplan` (session ran on Opus 5.5). |
| 0.4 | Add MCPs (Playwright, Context7) | TESTING | Claude | 2026-12-15 | Both added and tested: example.com title "Example Domain", Context7 returned STOMP docs (T-0001, T-0002). Waiting for the owner to confirm. |
| 0.5 | Permissions | TODO | | | |
| 0.6 | Orientation check | TODO | | | |
| 0.7 | Rules sign-off | TODO | | | |
| 0.8 | Phase 0 exit | TODO | | | |
| 1.1 | Backend scaffold | TESTING | Claude | 2026-12-15 | Automated checks pass (T-0003). Waiting for the owner's light manual check. Built before 0.7 sign-off at the owner's request. |
| 1.2 | Cards, deck, shuffler, values | TESTING | Claude | 2026-12-15 | 34 tests pass (T-0004). Owner to skim test names and confirm the value table. Uses default OQ-07 (no jokers), provisional until 0.7. |
| 1.3 | Game setup and dealing | TESTING | Claude | 2026-12-15 | 78 tests pass (T-0005). Manual verify: NO. Provisional on OQ-01, OQ-02, OQ-13. |
| 1.4 | Peek and turn flow | TESTING | Claude | 2026-12-15 | 106 tests pass (T-0006). Manual verify: NO. Open questions OQ-16, OQ-17 use defaults. Built on Sonnet at the owner's instruction to proceed. |
| 1.5 | Powers | TESTING | Claude | 2026-12-15 | 123 tests pass (T-0007). Manual verify: YES. Owner: read the 6 key assertions in T-0007 and confirm. Uses defaults OQ-06, 08, 10, 18. |
| 1.6 | Stack window and penalties | TODO | | | |
| 1.7 | Cambio, scoring, multi-round game | TODO | | | |
| 1.8 | Player views and leak tests | TODO | | | |
| 1.9 | Simulator and fuzz tests | TODO | | | |
| 1.10 | Phase 1 exit review | TODO | | | |
| 2.1 | Rooms and guest identity (REST) | TODO | | | |
| 2.2 | WebSocket foundation and lobby events | TODO | | | |
| 2.3 | Game commands, timers and views over the wire | TODO | | | |
| 2.4 | Frontend scaffold and device gate | TODO | | | |
| 2.5 | Lobby UI and socket client | TODO | | | |
| 2.6 | Table UI (functional, plain) | TODO | | | |
| 2.7 | Multi-browser E2E tests | TODO | | | |
| 2.8 | Make it reachable for friends | TODO | | | |
| 2.9 | Structured playtests | TODO | | | |
| 2.10 | Phase 2 exit | TODO | | | |
| 3.1 | Reference study (read only) | TODO | | | |
| 3.2 | Visual foundation | TODO | | | |
| 3.3 | Animation system | TODO | | | |
| 3.4 | Core animations | TODO | | | |
| 3.5 | Rule animations | TODO | | | |
| 3.6 | Sound and polish (optional) | TODO | | | |
| 3.7 | Visual QA and playtest | TODO | | | |
| 3.8 | Phase 3 exit | TODO | | | |
| 4.1 | Chat and emotes | TODO | | | |
| 4.2 | Reconnect and disconnect handling | TODO | | | |
| 4.3 | Anti-peek measures | TODO | | | |
| 4.4 | Leak audit | TODO | | | |
| 4.5 | Hardening | TODO | | | |
| 4.6 | Bot soak test | TODO | | | |
| 4.7 | Deployment | TODO | | | |
| 4.8 | Final QA and 8-player playtest | TODO | | | |
| 4.9 | Release checklist and exit | TODO | | | |
| 5.x | Accounts (planned later) | TODO | | | |

## Last session summary

2026-12-15: Phase 0 setup (tools, repo, MCPs tested, GitHub). Then, with the owner away, built steps 1.1 to 1.3 on stacked branches using the default answers for the open questions: Spring Boot 4.2.0 scaffold, card/deck/shuffler/values, setup and dealing. 78 automated tests pass; two mutation checks per step showed the tests catch deliberate breakage. Later in the same session: steps 1.4 and 1.5 (turn flow and powers, 123 tests). Nothing from Phase 1 is merged or pushed yet. No bugs.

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
| 2026-12-15 | Accounts, XP, avatars, match history | owner | Phase 5 |

## Session history

| # | Date | Phase/Step | What was done | Tests run (T-ids) | Bugs (B-ids) | Next |
|---|---|---|---|---|---|---|
| 0 | 2026-12-15 | planning | Rules, plan and docs written in the Claude chat | — | — | Step 0.1 |
| 1 | 2026-12-15 | 0 / 0.1 to 0.4 | Tool check, repo, model reminder rule, MCPs tested, GitHub repo recreated with commits cleaned of the Claude co-author line | T-0001, T-0002 | none | Phase 1 |
| 2 | 2026-12-15 | 1 / 1.1 to 1.3 | Backend scaffold, cards/deck/shuffler/values, setup and dealing. 78 automated tests pass. Built before the 0.7 sign-off at the owner's request | T-0003 to T-0005 | none | Step 1.4 |
| 3 | 2026-12-15 | 1 / 1.4 to 1.5 | Power time range and no round maximum (D-029); peek end, turn flow, reshuffle, timeouts, away players; the four powers. 123 tests pass | T-0006, T-0007 | none | Step 1.6 (use Opus) |
