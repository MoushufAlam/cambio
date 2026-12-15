# PROGRESS.md

Claude Code: update this file at the end of every session. It is how the project remembers itself.

## Current position

- **Phase:** 1 (Rules engine), started before Phase 0 finished at the owner's request. Phase 0 still open: 0.5, 0.6, 0.8.
- **Step:** 1.8 built and tested, waiting for the owner; next is 1.9
- **Phase file to read:** `docs/plan/PHASE_1_RULES_ENGINE.md`
- **Overall status:** IN PROGRESS
- **Last updated:** 2026-12-15 by Claude Code
- **Branches (not merged, not pushed):** stacked `step/1.1-backend-scaffold` -> `1.2-cards-deck` -> `1.3-setup-dealing` -> `1.4-turn-flow` -> `1.5-powers` -> `1.6-stack-penalties` -> `1.7-cambio-scoring` -> `1.8-views-leak-tests` (current). `main` is at `830a780` and is pushed to https://github.com/MoushufAlam/cambio (private).
- **Latest commit:** see `git log -1` on `step/1.8-views-leak-tests`. 172 backend tests pass.
- **Latest tag:** none

## Next action (exact)

**Recommended model:** sonnet is enough for 1.9 (simulator and fuzz test: mostly mechanical); opusplan is also fine.

Owner (when back, none urgent):
1. Step 1.8: read the two sample payloads in `docs/evidence/T-0011_step-1.8_sample-payloads.txt`: p1's `reveals` shows the 8 of spades in their own slot 3, p2's `reveals` is empty. Confirm p2's payload has no value for p1's hidden cards.
2. OQ-21 is answered (R-POWER-10): a card seen through a power is hidden when the time is up or the turn is over, whichever is first. Only the length is still a default: 8 seconds, like the peek. Tell me if you want another length.

Then paste:

```
Continue with step 1.9 (simulator and fuzz tests) from docs/plan/PHASE_1_RULES_ENGINE.md on a new branch step/1.9-simulator-fuzz, building on step/1.8-views-leak-tests.
```

Still to do with the owner: 0.5 (permissions), 0.6 (orientation check), 0.8 (phase exit).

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
| 1.8 | Player views and leak tests | TESTING | Claude | 2026-12-15 | 172 tests pass (T-0011). Manual verify: YES: read the sample payloads in docs/evidence/T-0011_step-1.8_sample-payloads.txt. |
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
| 4 | 2026-12-15 | 1 / 1.6 | Owner answers (D-030 to D-033); stack window, penalties, timeout penalty, leaving players. 147 tests pass | T-0008, T-0009 | none | Step 1.7 |
| 5 | 2026-12-15 | 1 / 1.7 | Away rule and left players confirmed, host powers recorded (D-034); Cambio, scoring, rounds, standings. 165 tests pass | T-0010 | none | Step 1.8 |
| 6 | 2026-12-15 | 1 / 1.8 | Owner confirmed OQ-19 and OQ-20 (D-035, D-036); player views, event projection, reveals with expiry, leak test. 170 tests pass | T-0011 | none | Step 1.9 |
