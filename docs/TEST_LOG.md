# TEST_LOG.md

Every test run is recorded here: automated runs by Claude Code and manual runs by the owner. Failures are logged as honestly as passes. Newest entries go at the bottom of the "Entries" section.

## How to read this log

- **T-0001, T-0002, ...** are test entry IDs. Never reuse or renumber.
- **Type:** UNIT, SERVICE, INTEGRATION, E2E, SOAK, MANUAL, PLAYTEST, AUDIT.
- **Tester:** CLAUDE (automated run by Claude Code), OWNER (manual), CI (if added later).
- **Result:** PASS, FAIL, PARTIAL, BLOCKED, NOT RUN.
- Evidence files live in `docs/evidence/`.

## Run index (one line per entry)

| ID | Date | Step | Type | Tester | Result | Bugs raised | Commit |
|---|---|---|---|---|---|---|---|
| T-0001 | 2026-12-15 | 0.4 | AUDIT | CLAUDE | PARTIAL | none | 26d8ccd |
| T-0002 | 2026-12-15 | 0.4 | AUDIT | CLAUDE | PASS | none | 36155ba |
| T-0003 | 2026-12-15 | 1.1 | SERVICE | CLAUDE | PASS | none | step/1.1 branch |
| T-0004 | 2026-12-15 | 1.2 | UNIT | CLAUDE | PASS | none | step/1.2 branch |
| T-0005 | 2026-12-15 | 1.3 | UNIT | CLAUDE | PASS | none | step/1.3 branch |
| T-0006 | 2026-12-15 | 1.4 | UNIT | CLAUDE | PASS | none | step/1.4 branch |
| T-0007 | 2026-12-15 | 1.5 | UNIT | CLAUDE | PASS | none | step/1.5 branch |
| T-0008 | 2026-12-15 | 0.2, 1.1 | AUDIT | CLAUDE (delegated) | PASS | none | 199c9a4 |
| T-0009 | 2026-12-15 | 1.6 | UNIT | CLAUDE | PASS | none | step/1.6 branch |
| T-0010 | 2026-12-15 | 1.7 | UNIT | CLAUDE | PASS | none | step/1.7 branch |
| T-0011 | 2026-12-15 | 1.8 | AUDIT | CLAUDE | PASS | none | step/1.8 branch |
| T-0012 | 2026-12-15 | 1.9 | SOAK | CLAUDE | PASS | B-0001 | step/1.9 branch |
| T-0013 | 2026-12-15 | 1.10 | AUDIT | CLAUDE | PASS | none | step/1.10 branch |
| T-0014 | 2026-12-15 | 2.1 | INTEGRATION | CLAUDE | PASS | B-0002 (found later by the owner) | step/2.1 branch |
| T-0015 | 2026-12-15 | 2.2 | INTEGRATION | CLAUDE | PASS | none | step/2.2 branch |
| T-0016 | 2026-12-15 | 2.3 | INTEGRATION | CLAUDE | PASS | B-0003 | step/2.3 branch |
| T-0017 | 2026-12-15 | 2.4 | E2E | CLAUDE | PASS | none | step/2.4 branch |
| T-0018 | 2026-12-16 | 2.4b | E2E | CLAUDE | PASS | none | step/2.4b branch |
| T-0019 | 2026-12-16 | 2.4d | INTEGRATION | CLAUDE | PASS | none | step/2.4d branch |
| T-0020 | 2026-12-16 | 2.5 | E2E | CLAUDE | PASS | none | step/2.5 branch |

## Templates

### Template A — automated run (Claude fills in)

```
### T-0000 — <short title>
- Date/time:
- Step / phase:
- Type: UNIT | SERVICE | INTEGRATION | E2E | SOAK | AUDIT
- Tester: CLAUDE
- Commit: <short hash>   Branch:
- Environment: Java <v>, Node <v>, OS, profile (test/dev)
- Command(s) run:
- Rules covered: R-...
- Counts: passed N, failed N, skipped N   Duration:
- Failures (names and first error line):
- Result: PASS | FAIL | PARTIAL
- Evidence / output location:
- Bugs raised: B-...
- Notes:
```

### Template B — manual test (owner's REPORT, logged by Claude)

```
### T-0000 — <short title>
- Date/time:
- Step / phase:
- Type: MANUAL
- Tester: OWNER
- Commit:    Browser/OS:    Players:    Room code:
- What was done (in order):
- Expected (rule IDs):
- Actual:
- Result: PASS | FAIL | PARTIAL
- Evidence:
- Bugs raised: B-...
- Follow-up / what to do next:
```

### Template C — playtest session report (for group playtests)

```
### T-0000 — Playtest: <date> <n players>
- Build: commit <hash>, deployed at <url or local>
- Players and devices (names or initials, laptop/tablet, browser):
- Scribe:
- Rounds played / game finished? (Y/N):
- Rules that felt wrong compared with how we play (rule IDs, what felt wrong):
- Bugs seen (one line each, times if known):
- Confusing UX moments:
- Lag or desync moments (who, when, what):
- Stack window feel (too short / right / too long, and who was too slow):
- Reveal and anti-peek behaviour (anything odd):
- Fun rating 1 to 5 (each player) and why:
- Top 3 things to fix next:
- Bugs raised: B-...   Rule change requests: ...
```

### Template D — phase test report (written at each phase exit)

```
## Phase <n> test report — <date>
- Commit / tag:
- Automated: total tests, passed, failed, skipped; coverage if measured
- Manual: list of T-ids and results
- Playtests: T-ids
- Rules covered / not yet covered (from RULES.md):
- Bugs: opened N, closed N, open S1/S2 (must be 0), open S3 list
- Known limitations accepted:
- Sign-off (owner): yes/no, date
```

## Entries

### T-0001 — MCP setup check (Playwright, Context7)
- Date/time: 2026-12-15
- Step / phase: 0.4 / Phase 0
- Type: AUDIT
- Tester: CLAUDE
- Commit: 26d8ccd   Branch: main
- Environment: Node v26.13.1, Windows 11, Claude Code 2.1.347
- Command(s) run: `claude mcp add playwright -- npx @playwright/mcp@latest`; `claude mcp add context7 -- npx -y @upstash/context7-mcp`; `claude mcp list`
- Result of `mcp list`: playwright ✔ Connected, context7 ✔ Connected (stored in local user config, scope local, outside the repo)
- NOT RUN: "open https://example.com and report the page title" (Playwright) and the Context7 STOMP question. The tools are not loaded in the session that added them; they appear after a new session starts.
- Result: PARTIAL
- Bugs raised: none

(Entries start here. Example below shows the level of detail expected. Delete the example once real entries exist.)

### T-0002 — MCP functional tests (Playwright, Context7)
- Date/time: 2026-12-15
- Step / phase: 0.4 / Phase 0
- Type: AUDIT
- Tester: CLAUDE (owner still to confirm, step is Manual verify: YES)
- Commit: 36155ba   Branch: main
- Environment: Node v26.13.1, Windows 11, new session after VS Code restart
- Playwright: navigated to https://example.com, page title returned: "Example Domain". Result: PASS.
- Context7: resolved `/spring-projects/spring-framework`, queried STOMP over WebSocket configuration; returned current docs (`@EnableWebSocketMessageBroker`, `WebSocketTransportRegistration` with message size limit default 64K and time-to-first-message default 60 s, source links to the spring-framework repo). Result: PASS. Note: the answer did not show the full `WebSocketConfiguration` snippet (an unexpanded include in the docs); the Spring Boot version was not checked.
- Result: PASS
- Bugs raised: none

### T-0003 — Backend scaffold: tests and health check
- Date/time: 2026-12-15
- Step / phase: 1.1 / Phase 1
- Type: SERVICE
- Tester: CLAUDE
- Commit: see `git log` on branch step/1.1-backend-scaffold
- Environment: Java 21.0.12.1, Maven 3.9.16 (wrapper), Spring Boot 4.2.0, Windows 11
- Command(s) run: `cd backend && ./mvnw test`; `./mvnw -q package -DskipTests`; `java -jar target/cambio-backend-0.0.1-SNAPSHOT.jar`; `curl http://localhost:8080/actuator/health`
- Rules covered: none (scaffold)
- Counts: passed 1, failed 0, skipped 0   Duration: 6.6 s
- Health: HTTP 200 `{"groups":["liveness","readiness"],"status":"UP"}`; `/actuator/env` HTTP 404; app stopped, port 8080 free afterwards
- Failures: first run failed because the parent version `4.2.0.RELEASE` (Initializr's name) does not exist on Maven Central; fixed to `4.2.0`.
- Result: PASS
- Bugs raised: none
- Notes: owner manual check for 1.1 (light) still to do.

### T-0004 — Cards, deck, shuffler, values
- Date/time: 2026-12-15
- Step / phase: 1.2 / Phase 1
- Type: UNIT
- Tester: CLAUDE
- Commit: see `git log` on branch step/1.2-cards-deck
- Environment: Java 21.0.12.1, Maven wrapper, Spring Boot 4.2.0, Windows 11
- Command(s) run: `cd backend && ./mvnw test`
- Rules covered: R-SETUP-01, R-SCORE-01, R-DECK-04, R-SEC-04
- Counts: passed 34, failed 0, skipped 0 (CardValueTest 15, DeckFactoryTest 7, DeckShufflerTest 6, DeckBuilderTest 3, EngineIsolationTest 2, context smoke 1)
- Failures: none
- Mutation check: temporarily set King to 11 and made the shuffler pick index 0; 4 tests failed (`CardValueTest.r_score_01_valueTable[13]`, `CardValueTest.r_score_01_everyRankHasAValue`, `DeckFactoryTest.r_score_01_fullDeckTotal`, `DeckShufflerTest.r_deck_04_differentSeedsDifferentOrders`). Code restored; 34 pass again.
- Result: PASS
- Bugs raised: none
- Notes: OQ-07 (jokers) default "none" applied; provisional until step 0.7 sign-off. Step 1.2 is Manual verify: NO, but the owner is asked to skim test names and confirm the 13-rank value table.

### T-0005 — Game setup and dealing
- Date/time: 2026-12-15
- Step / phase: 1.3 / Phase 1
- Type: UNIT
- Tester: CLAUDE
- Commit: see `git log` on branch step/1.3-setup-dealing
- Environment: Java 21.0.12.1, Maven wrapper, Spring Boot 4.2.0, Windows 11
- Command(s) run: `cd backend && ./mvnw test`
- Rules covered: R-SETUP-01 to R-SETUP-06, R-PEEK-02, R-DECK-01 (setup parts)
- Counts: passed 78, failed 0, skipped 0 (GameSetupTest 25, GameSettingsTest 19, earlier 34)
- Failures: none
- Mutation checks: (a) starter always seat 0 -> `r_setup_06_starterComesFromInjectedRandom` and `r_setup_06_everySeatCanStart` failed; (b) dealing all 5 cards to one player at a time -> `r_setup_03_dealOrderIsOneAtATimeInSeatOrder` failed. My first dealing mutation produced the same order and proved nothing, so it was redone. Code restored, 78 pass.
- Result: PASS
- Bugs raised: none
- Notes: uses defaults OQ-01 (peek slots 1 and 2), OQ-02 (flip start card), OQ-13 (min 2 players), all provisional until 0.7. Settings ranges only where RULES.md gives them; see PROGRESS open questions.

### T-0006 — Peek and turn flow
- Date/time: 2026-12-15
- Step / phase: 1.4 / Phase 1
- Type: UNIT
- Tester: CLAUDE
- Commit: see `git log` on branch step/1.4-turn-flow
- Environment: Java 21.0.12.1, Maven wrapper, Spring Boot 4.2.0, Windows 11
- Command(s) run: `cd backend && ./mvnw test`
- Rules covered: R-PEEK-05, R-TURN-01 to R-TURN-05, R-TURN-08, R-TURN-09 (engine), R-DECK-02, R-DECK-03, R-SETUP-06, R-SEC-02, R-SEC-03 (engine parts)
- Counts: passed 106, failed 0, skipped 0 (TurnFlowTest 21, RandomPlayInvariantTest 1, earlier tests 84)
- Failures: first run had 1 failure, `TurnFlowTest.r_turn_08_noSwapIntoEmptyOrMissingSlot`: my test emptied a slot on purpose, so its own 24-card check counted 23. Test-setup flaw, not an engine bug; the test now calls the engine directly for that step. No assertion was loosened.
- Invariant: RandomPlayInvariantTest plays 600 random legal actions for 2 to 8 players and 20 seeds each (84,000 actions, reshuffles included) and checks all 52 cards after every action.
- Mutation checks (each restored afterwards): (1) turn passes two seats ahead -> 8 TurnFlowTest failures; (2) allow throwing a taken discard -> `r_turn_04_takenDiscardCannotBeThrown`; (3) normal turn does not reset skips -> `r_turn_09_normalTurnResetsSkips`; (4) reshuffle includes the discard top -> `r_deck_02_reshuffleWhenDrawPileEmpty` and `RandomPlayInvariantTest`.
- Result: PASS
- Bugs raised: none
- Notes: two new open questions added to RULES.md section 14: OQ-16 (timeout while holding a card) and OQ-17 (how an away player returns); the engine uses the stated defaults. Power and stack hooks are marked in `GameEngine.finishTurn` for 1.5 and 1.6.

### T-0007 — Powers (Ace, Jack, Queen, King)
- Date/time: 2026-12-15
- Step / phase: 1.5 / Phase 1
- Type: UNIT
- Tester: CLAUDE
- Commit: see `git log` on branch step/1.5-powers
- Environment: Java 21.0.12.1, Maven wrapper, Spring Boot 4.2.0, Windows 11
- Command(s) run: `cd backend && ./mvnw test`
- Rules covered: R-POWER-01 to R-POWER-05, R-POWER-07, R-POWER-08, R-TURN-06, R-SEC-02 (power views)
- Counts: passed 123, failed 0, skipped 0 (PowerTest 17, TurnFlowTest 21, RandomPlayInvariantTest 1, earlier 84)
- Failures: first run had 3 failures, all test-side: (a) `TurnFlowTest.r_turn_04_takeDiscardThenSwap` and (b) `TurnFlowTest.r_deck_02_reshuffleWhenDrawPileEmpty` swapped out an Ace from slot 1, which under R-TURN-06 now correctly starts a power; both scenarios now swap slot 2 (a non-power card) and check the same rules; (c) `PowerTest.r_power_01_aceViewThenSkipSwap` compared a whole-game snapshot that includes the turn passing; it now compares hands only. No assertion about a rule was loosened.
- Random play: `RandomPlayInvariantTest` now also plays random power commands (refused ones must leave the state unchanged) and checks all 52 cards after every action.
- Mutation checks (each restored): viewed card visible to all -> 2 failures; swaps do nothing -> 3; swapped-out power card starts no power -> 2; Jack may target self -> 2; no auto-skip without targets -> 2.
- Result: PASS (automated). Step 1.5 is Manual verify: YES: the owner reads the scenario names and confirms they match the game.
- The 6 key assertions for the owner to confirm: (1) a thrown Queen lets the thrower view own slot 3; only the thrower gets the value; (2) Jack views an opponent slot privately; (3) Ace views an opponent slot, then may swap with own slot 4 (both stay face down) or skip the swap; the table is told only "slots swapped"; (4) King swaps own slot 1 with an opponent slot 5 blind; (5) a power starts also from a card swapped OUT of a hand (even an unknown Jack) and from a swap after taking the discard; (6) a power skipped, timed out, or with no valid target ends with no effect and the turn passes.
- Bugs raised: none
- Notes: OQ-06, OQ-08, OQ-10 defaults applied; new OQ-18 (public "who looked at which slot") added to RULES.md section 14.

### T-0008 — Owner checks done by Claude (delegated, D-030)
- Date/time: 2026-12-15
- Step / phase: 0.2 and 1.1
- Type: AUDIT
- Tester: CLAUDE, because the owner said to do these checks itself. The owner did not run them.
- Commit: 199c9a4
- GitHub: `git fetch` then `git ls-tree origin/main` lists CLAUDE.md, RULES.md, PLAN.md, .gitignore and docs/. The web page itself was not opened.
- Backend: packaged jar started, `/actuator/health` returned `{"groups":["liveness","readiness"],"status":"UP"}`, app stopped. `./mvnw spring-boot:run` NOT RUN (the jar was used instead).
- Result: PASS
- Bugs raised: none

### T-0009 — Stack window, penalties, timeout penalty, leaving
- Date/time: 2026-12-15
- Step / phase: 1.6 / Phase 1
- Type: UNIT
- Tester: CLAUDE
- Commit: see `git log` on branch step/1.6-stack-penalties
- Environment: Java 21.0.12.1, Maven wrapper, Spring Boot 4.2.0, Windows 11
- Command(s) run: `cd backend && ./mvnw test`
- Rules covered: R-STACK-01 to R-STACK-11, R-PEN-01 to R-PEN-03, R-POWER-06, R-POWER-09, R-TURN-07, R-TURN-09, R-ROOM-08. R-PEN-04 (3-second flash) is NOT covered; it needs the service timers (2.3).
- Counts: passed 147, failed 0, skipped 0 (StackTest 17, PlayerLeftTest 7, TurnFlowTest 21, PowerTest 17, RandomPlayInvariantTest 1, others 84)
- Changed older tests (H4): TurnFlowTest and PowerTest now close the stack window after a throw, because the turn no longer passes at once (R-STACK-08). The timeout tests expect the new penalty card (D-031). One filler card in the TurnFlowTest deck changed from JH to 2C so it starts no power.
- Random play now also stacks at random and lets players leave, with the 52-card check after every action.
- Mutation checks (each restored): any rank may be stacked -> 6 or more failures; old window ids accepted -> 1; empty hand does not end the round -> 1; timeout costs nothing -> 2; leaver's cards on top of the draw pile -> 1; penalty points not counted -> 1.
- Result: PASS (automated). Step 1.6 is Manual verify: YES.
- Bugs raised: none

### T-0010 — Cambio, scoring, multi-round game
- Date/time: 2026-12-15
- Step / phase: 1.7 / Phase 1
- Type: UNIT
- Tester: CLAUDE
- Commit: see `git log` on branch step/1.7-cambio-scoring
- Environment: Java 21.0.12.1, Maven wrapper, Spring Boot 4.2.0, Windows 11
- Command(s) run: `cd backend && ./mvnw test`
- Rules covered: R-CAMBIO-01 to R-CAMBIO-07, R-SCORE-02 to R-SCORE-06, R-SETUP-05, R-SETUP-06 (later rounds), R-ROOM-08 (scoring of leavers)
- Counts: passed 165, failed 0, skipped 0 (CambioScoringTest 18, StackTest 17, PlayerLeftTest 7, TurnFlowTest 21, PowerTest 17, RandomPlayInvariantTest 1, others 84)
- Failures: first run, 1 expected failure: `StackTest.r_stack_11_emptyHandEndsRoundAfterWindow` listed exactly 2 events, and the round is now also scored (a third event, RoundScored); the test now checks all 3 in order. Two further failures and one error were in my new test file (scratch lines left from drafting, one wrong expected number, a helper that did not handle a power card from a random deck) and in the random-play helper (a player who left has no slots). No engine bug found; no assertion about a rule was loosened.
- Random play: now also calls Cambio, plays on through new rounds to GAME_OVER (3 rounds), checks all 52 cards after every action, checks each cumulative score equals the sum of its round scores, and asserts that more than 100 rounds were scored and more than 20 games finished, so the checks cannot be vacuous.
- Mutation checks (each restored): tie counted as correct -> 2 failures; wrong call not punished -> 3; caller also gets the bonus -> 2; tied scores not sharing rank -> 1; leaver compared -> 1; minimum circles ignored -> 2; starter does not move -> 3. The first attempt at the last one hung (the mutant loops forever if the previous starter left); I stopped it, restored the files from a backup copy (byte-identical, checked) and reran it on the scoring tests only.
- Hand-computed examples for the owner (3 players, hands in slot order):
  1. Correct call: p1 = A,2,3,2,3 = 11; p2 = 5,6,7,5,6 = 29; p3 = 8,9,10,8,9 = 44. p1 calls: p1 11, p2 29+10 = 39, p3 44+10 = 54.
  2. Tie: p1 = 11, p2 = 4,3,2,A,A = 11, p3 = 44. p1 calls: tie, so wrong: p1 11+20 = 31, p2 11, p3 44.
  3. Penalty: p3 stacked away the 8 in slot 1 (44-8 = 36), got a King as penalty card (+10 = 46) and one undealt penalty (+50): round score 46+50 = 96, plus 10 because p1's call was correct = 106.
- Result: PASS (automated). Step 1.7 is Manual verify: YES: the owner checks at least two of the three examples by hand.
- Bugs raised: none
- Notes: judging rule recorded as D-035 / OQ-20 (card totals only).

### T-0011 — Leak test: player views and events (step 1.8)
- Date/time: 2026-12-15
- Step / phase: 1.8 / Phase 1
- Type: AUDIT
- Tester: CLAUDE
- Commit: see `git log` on branch step/1.8-views-leak-tests
- Environment: Java 21.0.12.1, Maven wrapper, Spring Boot 4.2.0 (Jackson 3 for the JSON), Windows 11
- Command(s) run: `cd backend && ./mvnw test`
- Rules covered: R-SEC-01, R-SEC-02, R-SEC-04, R-PEEK-01, R-PEEK-03, R-PEN-03, R-PEN-04 (flash ends), R-DECK-01
- Counts: passed 172, failed 0, skipped 0 (ViewLeakTest 7, others 165). Two tests were added after the owner's rule R-POWER-10 (a power view or the peek is hidden when the turn or peek is over, even with time left); without that rule's code both fail.
- Method: a scripted 3-player game with a known deck of 24 distinct cards. At each of 20 checkpoints, for each of the 3 viewers, the view JSON plus the events JSON they would receive is searched for every card in the game. A card the viewer may know must be found; any other card must not be found.
- Scenarios (each checked for p1, p2 and p3): peek (own slots 1 and 2 only); peek over, after the reveal expired; draw (only the drawer sees the card); the thrown Queen (earlier discards not shown); Queen view of own slot 3 (only p1), also checked on the view alone; that view expired; wrong stack (everyone sees the card, also checked on the view alone; the penalty card stays hidden even from its owner); the flash over; Ace draw, throw, view of an opponent slot (only the viewer) and swap (both cards stay face down, the old reveal is dropped); King draw, throw, skip; Cambio called (every hand shown, draw pile and old discards not).
- Also: the slot type has only a number and FACE_DOWN or EMPTY (checked by reflection); views contain no card instance ids; the detector is proven to find a known card.
- Mutation checks (each restored): held card shown to everyone; reveals not limited to their viewer; expired reveals kept; private events sent to everyone; swap does not drop old reveals; wrong-stack card shown only to its owner; peek shows slots 1 to 3; power view shown to everyone. The first run missed one (wrong-stack card shown only to its owner) because a public event carried the same card; view-only checks were added for the two steps where that overlap exists, and the mutation is now caught.
- Sample check by Claude (not the owner): p2's line holds only the public Queen of spades, none of p1's five hidden cards; p1's line holds the Queen and their own 8 of spades.
- Evidence: docs/evidence/T-0011_step-1.8_sample-payloads.txt (p1's and p2's payloads at the same moment: p1's reveals list holds the 8 of spades in their own slot 3, p2's reveals list is empty).
- Result: PASS (automated). Step 1.8 is Manual verify: YES (read the scenario list and the two sample payloads).
- Bugs raised: none
- Limits: this proves the engine-level views and events. The real wire (STOMP, REST) is covered again in steps 2.3 and 4.4.

### T-0012 — Simulator and fuzz test (step 1.9)
- Date/time: 2026-12-15
- Step / phase: 1.9 / Phase 1
- Type: SOAK
- Tester: CLAUDE
- Commit: see `git log` on branch step/1.9-simulator-fuzz
- Environment: Java 21.0.12.1, Maven wrapper, Spring Boot 4.2.0, Windows 11
- Command(s) run: `cd backend && ./mvnw test`; simulator: `java -cp "target/classes;target/test-classes" com.cambio.game.engine.GameSimulator --seed 11 --players 2 --rounds 2` (and seed 12 with 4 players, seed 13 with 8 players)
- Counts: passed 176, failed 0, skipped 0 (FuzzTest 3, PlayerLeftTest 8, others 165)
- Fuzz: 2000 seeded games, players 2 to 8, 2 rounds each, 4000 rounds scored, 31.5 s, all reached GAME_OVER. After EVERY action: 52 distinct cards in the game; slot numbers 1, 2, 3 ... in order and no hand ever loses a slot; every scored round recomputed from the rules (totals, +20, +10, penalty points, judged correct or wrong, cumulative scores); standings sound (at least one winner, only the lowest total wins, nobody who left wins); every player's view and events as JSON searched for any card they may not know. The bot plays timeouts, skipped powers, deliberate wrong stacks and players leaving.
- First run: FAILED on seed 2 (4 players, step 103/104): a power waiting on a player who then left. Logged as B-0001 (S2), regression test written first and seen failing (`PlayerLeftTest#r_room_08_b0001_viewedPlayerLeavesDuringAnAce`), then fixed; all 2000 seeds then passed.
- Mutation checks (each restored): correct-call bonus off by one -> fails (seed 1, step 101); reshuffle keeps the discard top -> 53 cards (seed 3); held card sent to everyone -> LEAK found (seed 1, step 5); penalty slot numbered wrongly -> fails (step 1); B-0001 fix removed -> fails again on seed 2 at step 104; a stacked card put on the pile twice -> 53 cards (seed 1).
- Simulator: 3 games, 2 / 4 / 8 players, 369 action lines, every one plain words; saved in docs/evidence/T-0012_step-1.9_simulator-output.txt; read by Claude.
- Result: PASS (after the fix)
- Bugs raised: B-0001 (FIXED)
- Limits: the bot starts every game on defaults (rounds 2); game settings other than 1 or 2 full circles are not varied. Hand-picked scenarios live in the other test classes.

### T-0013 — Phase 1 exit check (rule coverage and exit checklist)
- Date/time: 2026-12-15
- Step / phase: 1.10 / Phase 1
- Type: AUDIT
- Tester: CLAUDE
- Commit: the commit that adds this entry on branch step/1.10-phase1-exit
- Command(s) run: `cd backend && ./mvnw test` (177 passed, 0 failed, 0 skipped, fuzz 31.6 s); a script that checks every test name in the RULES.md Tests column against the test code (68 distinct references, 0 unmatched, no missing class); a scan of rule rows still without tests (none); a scan of the code for money words (none; NoMoneyTest added for R-SEC-08).
- Result: PASS

## Phase 1 test report — 2026-12-15
- Commit / tag: branch step/1.10-phase1-exit (stacked on steps 1.1 to 1.9, 15 commits ahead of main). Tag v0.1-engine created and merged to main on the owner's word (2026-12-15).
- Automated: 177 tests, 177 passed, 0 failed, 0 skipped. By class: CambioScoringTest 18, CardValueTest 15, DeckBuilderTest 3, DeckFactoryTest 7, DeckShufflerTest 6, EngineIsolationTest 2, FuzzTest 3, GameSettingsTest 25, GameSetupTest 25, NoMoneyTest 1, PlayerLeftTest 8, PowerTest 17, RandomPlayInvariantTest 1, StackTest 17, TurnFlowTest 21, ViewLeakTest 7, application smoke test 1. Line coverage: NOT RUN (the JaCoCo plugin is not in the plan, H10; the rule coverage below matters more). Mutation checks: 50 deliberate breakages across the steps, each caught by the tests (details per step in T-0004 to T-0012); one was missed once (T-0011) and then closed.
- Manual: the owner did none of the manual verification of this phase; they delegated it to Claude (D-030, D-040) and answered rule questions instead (OQ-16 to OQ-21, D-031 to D-039). Claude read the sample payloads (T-0011) and the three simulated games (T-0012) itself. See T-0001, T-0002, T-0008.
- Playtests: none yet (first real playtest is Phase 2, step 2.9). Rule defaults stay until the owner plays and changes them.
- Rules covered / not yet covered: 83 rules in RULES.md. 67 are covered by tests now. 16 are marked "later phase" with the step that covers them: R-PEEK-04 (2.3, 4.3), R-ROOM-01 to R-ROOM-07 and R-ROOM-09 (2.1 to 2.5, 4.2), R-CHAT-01 to R-CHAT-04 (4.1), R-SEC-05 (4.4, 4.5), R-SEC-06 (4.3), R-SEC-07 (2.1, 2.3, 4.1, 4.5). R-PEN-04 (3-second flash) is covered for the view; the real timer comes in 2.3. NOT COVERED without a reason: none.
- Bugs: opened 1, closed 1. B-0001 (S2: a power left waiting on a player who left) found by the fuzz test, FIXED with a regression test written first. Open S1/S2: 0. Open S3: none.
- Known limitations accepted: (1) all rule defaults marked [D] were never played by the owner; (2) the leak audit proves the engine-level views and events, not the real wire (2.3, 4.4); (3) the fuzz bot plays 2-round games with 1 or 2 full circles only; (4) no line-coverage figure; (5) timers (turn, power, stack window, 3-second flash, host timeout) are only commands in the engine, the clocks arrive in 2.3; (6) OQ-12 "turn timer 60 s" and the penalty-value ranges are accepted as defaults.
- Sign-off (owner): yes for merge, tag and push (2026-12-15). The owner has not yet played the game; rule defaults stay until they do.

### T-0014 — Rooms and guest identity over REST (step 2.1)
- Date/time: 2026-12-15
- Step / phase: 2.1 / Phase 2
- Type: INTEGRATION (MockMvc inside Spring, service tests, and a real server run with curl)
- Tester: CLAUDE (owner delegated the "You test" list, D-030 and D-040; the owner has not run it)
- Commit: see `git log` on branch step/2.1-rooms-rest
- Environment: Java 21.0.12.1, Maven wrapper, Spring Boot 4.2.0, Windows 11
- Command(s) run: `cd backend && ./mvnw test`; then the packaged jar was started and the five "You test" curl calls (plus a bad-token and a non-host call) were run against http://localhost:8080; the jar was stopped afterwards.
- Rules covered: R-ROOM-01 to R-ROOM-06, R-ROOM-09 (settings part), R-SETUP-02, R-SETUP-05, R-SEC-03 (REST), R-SEC-07 (REST part)
- Counts: passed 209, failed 0, skipped 0. New this step: RoomApiTest 20, RoomServiceTest 8, RateLimitTest 1, ApiExceptionHandlerTest 2, NoMoneyTest +1.
- Concurrency: 20 threads join an 8-seat room, 25 times over: exactly 7 joins succeed (the host holds the 8th seat), 13 get ROOM_FULL, 8 players in the room. 20 threads joining with the same name: exactly 1 wins.
- Cleanup: an empty room is still there after 9 min 59 s and gone at 10 min on the fake clock; a room with players is never removed; a room removed in cleanup cannot be joined.
- Real server run (docs/evidence/T-0014_step-2.1_curl-session.txt): 1) create "Asha", 3 rounds: HTTP 201, code MEB3N, a 22-character token. 2) join "Ravi": 200; room info shows 2 players and the default settings. 3) wrong code: 404 ROOM_NOT_FOUND. 4) the 9th player: 409 ROOM_FULL. 5) empty name: 400 VALIDATION_FAILED ("name: must not be blank"). Extra: wrong token on leave: 401 INVALID_TOKEN; Ravi changing settings: 403 NOT_HOST. The server log lines hold room codes and player ids only; the host's token appears 0 times in the log.
- Failures along the way (all in my own new tests, none in the code): a helper named post() hid the static MockMvc post(), fixed by qualifying the calls; the rate-limit test miscounted (the 3 room creations already used 3 of the 6 calls per minute); and the money guard (NoMoneyTest, step 1.10) flagged the word "currency" inside "concurrency" in a Room.java comment. The guard now matches whole words, with new checks that it still flags wallet, payment, currency and prize but not concurrency, current or prizefighter. It still protects what it protected.
- Mutation checks (each restored): 9th player allowed; newest player becomes host; no room lock; any token accepted; token written to the log; empty rooms removed after 9 minutes; duplicate names allowed; non-host may change settings; settings changeable during a round. All were caught (names in the run output, 1 to 3 failing tests each).
- Result: PASS
- Bugs raised: none
- Limits: rooms are in memory; nothing yet connects a socket to a room (2.2); starting a game and the host's timeout come in 2.3; no CORS yet (2.5, 2.8).

### T-0015 — Socket connection and live lobby (step 2.2)
- Date/time: 2026-12-15
- Step / phase: 2.2 / Phase 2
- Type: INTEGRATION (real STOMP clients on a random port) and a real browser run
- Tester: CLAUDE (owner delegated, D-030 and D-040)
- Commit: see `git log` on branch step/2.2-websocket-lobby
- Environment: Java 21.0.12.1, Spring Boot 4.2.0, Windows 11, Chromium through Playwright
- Command(s) run: `cd backend && ./mvnw test`
- Rules covered: R-SEC-03, R-ROOM-03, R-ROOM-04, R-ROOM-05, R-ROOM-06, R-SEC-05 (console)
- Counts: passed 222, failed 0, skipped 0
- Changed older test (H4): RoomServiceTest#r_room_06_roomWithPlayersStays said a room with players is never removed. That was a stand-in from 2.1; R-ROOM-06 says "nobody connected for 10 minutes". It is replaced by three tests of the real rule.
- Browser run on the dev profile, two tabs (Asha, Ravi): a third player joining over REST appeared in both tabs; closing Ravi's tab showed PLAYER_DISCONNECTED in Asha's; an idle tab was still connected after 25 s (heartbeats); subscribing to room ZZZZZ gave "ERROR NOT_ALLOWED" and the socket closed; the token never appeared in the page log. Server log: no errors counted as failures of the run.
- Mutation checks (each restored, each caught): any subscription allowed; any send allowed; any origin allowed; a leaver keeps their socket; disconnects ignored; each tab counted as a player; dev console in every profile; connected rooms cleaned up.
- Result: PASS
- Bugs raised: none
- Limits: a disconnected player keeps the seat for as long as the room lives (the 10-minute limit is step 4.2); socket connection attempts are not rate limited yet (2.3, 4.5).

### T-0016 — Playing over the socket: commands, timers, views (step 2.3)
- Date/time: 2026-12-15
- Step / phase: 2.3 / Phase 2
- Type: INTEGRATION (service tests, real STOMP clients, and a real browser run)
- Tester: CLAUDE (owner delegated, D-030 and D-040)
- Commit: see `git log`, step 2.3
- Environment: Java 21.0.12.1, Spring Boot 4.2.0, Windows 11, Chromium through Playwright
- Command(s) run: `cd backend && ./mvnw test`
- Counts: passed 248, failed 0, skipped 0
- Wire leak test: 3 clients play a scripted round to Cambio; every frame each client ever received is searched for cards and must hold exactly the cards that player may know, no fewer and no more.
- Stack race: 4 clients send 12 stacks at the same moment, 100 games: exactly the matching cards leave, the repeated tries fail with SLOT_EMPTY, 52 cards every time.
- Timers, fired by hand with a fake clock: peek, turn, power, stack window, timer off, and late timers that must do nothing.
- Browser run, dev profile, fixed seed 7, 3 tabs, real timers: own peek only and gone afterwards; a draw is seen by all but the card only by the drawer; the discard shows everywhere; a wrong stack is shown to all and costs a slot; the stack window and a turn run out by themselves; Cambio ends the game with the same scores in all tabs (54, 22, 44; caller correct). No page errors, no server errors. Event log: docs/evidence/T-0016_step-2.3_event-log.json. A CORRECT stack was not tried in the browser; the wire test covers it.
- Failures along the way: the money guard (NoMoneyTest) failed on crypto.randomUUID() in the dev console; the page now makes its ids another way and the guard is unchanged (the browser run was done before this one-line change). Spring's "preserve receive order" option swallowed refusal messages (4 existing socket tests caught it), so it is not used. The race test first used three threads on one client socket, which the client library cannot do; changed to one thread per player. The fuzz leak auditor raised a false alarm when a player left after the hands were shown; it now checks against the hands the round result revealed.
- Mutation checks (each restored, each caught): no room lock; late timers obeyed; private events sent to the room; duplicate commands carried out; views sent to the whole room; drawing restarts the turn timer.
- Result: PASS
- Bugs raised: B-0003 (FIXED)

### T-0017 — Frontend scaffold and device gate (step 2.4)
- Date/time: 2026-12-15
- Step / phase: 2.4 / Phase 2
- Type: E2E (real Chromium against the real backend), unit, and screenshots
- Tester: CLAUDE (owner delegated, D-030 and D-040)
- Commit: see `git log`, step 2.4
- Environment: Node v26.13.1, npm 11.20.0, Next.js 16.5.1, Vitest 5.1.2, Playwright 1.66, Java 21.0.12.1, Windows 11
- Command(s) run: `cd frontend && npm run lint`; `npm run typecheck`; `npm run format:check`; `npm test`; `npm run build`; `npx playwright test`; `cd backend && ./mvnw test`
- Rules covered: R-ROOM-07, R-ROOM-01 (create form), R-ROOM-03 (join form), R-SEC-03 (CORS list, token only in a header)
- Counts: frontend unit 24 passed, 0 failed; Playwright 9 passed, 0 failed; backend 250 passed, 0 failed, 0 skipped. Lint, type-check, Prettier and the production build are clean.
- Playwright (against the packaged backend on the dev profile and the production build of the site): 390x844 phone with touch shows the block message and no forms; 820x1180 tablet portrait and 1366x768 laptop show the home page; narrowing the laptop window to 600 px shows the block and widening to 1000 px removes it; creating a room through the form opens /room/CODE with the host listed and the session stored; the typed settings (7 rounds, turn timer 0, 2 circles) reach the server; an out-of-range setting is flagged by the browser and nothing is sent; a second browser context joins with the code in lower case and both lists are right; a wrong code, a taken name (case ignored) and a blank name each show a clear message; a person who never joined sees that on the room page.
- Screenshots read by Claude (the laptop home page); the others are saved too: docs/evidence/T-0017_step-2.4_phone-block.png, _tablet-portrait.png, _laptop-home.png, _room-page.png.
- Failures along the way: the install failed once because Vitest 5 needs a newer @types/node (raised to 24); the type-check needs `next typegen` first (added to the script); lint rejected reading local storage inside an effect (now read through useSyncExternalStore); a unit test showed that a 5-character limit on the code box would cut a pasted code with a leading space (spaces are now stripped instead); two E2E tests failed on my own locators (Next adds its own alert element; the browser itself refuses an out-of-range number, so the test now asserts that).
- Mutation checks (each restored, each caught): phones allowed from 600 px; a phone turned sideways passes; token in the URL; code not capitalised; session not remembered; DevTools always on; gate ignores resizes (unit); gate removed from the layout (2 of 3 device tests failed in the browser).
- Result: PASS
- Bugs raised: none
- Limits: only a laptop-size Chromium and emulated phone and tablet screens were used, not real devices; the page is deliberately plain.

### T-0018 — New look for the home and room pages (owner request, D-047)
- Date/time: 2026-12-16
- Step / phase: 2.4b (a visual pass on step 2.4's pages) / Phase 2
- Type: E2E, unit, and screenshots
- Tester: CLAUDE (owner delegated, D-030 and D-040). The owner has seen and approved the plain version working in two windows and asked for this change.
- Command(s) run: `cd frontend && npm run lint`; `npm run typecheck`; `npm run format:check`; `npm test`; `npm run build`; `npx playwright test` (against the production build and the real backend)
- Counts: frontend unit 30 passed (was 24); Playwright 9 passed; lint, type-check, Prettier and build clean. The backend was not changed.
- New: the room page now refreshes itself every 3 seconds, so a friend who joins appears without a reload (unit test with fake timers; Playwright test: the first player sees the second one arrive by itself). The room page shows avatars with initials, a Host badge and a You badge, empty seats, and a Copy code button.
- Reference research: three real sites looked at in a browser and screenshots read by Claude (skribbl.io, Colonist, PlayingCards.io); notes in docs/REFERENCES.md.
- Screenshots read by Claude: laptop home page and tablet home page (both fine) and the room page with 5 players (code tiles, table, avatars, badges, empty seats). Saved as docs/evidence/T-0018_look_home-laptop.png, _home-tablet.png and _room-laptop.png.
- Failures along the way: my first screenshots were taken while the page was still fading in (the buttons looked grey); retaken after the animation. Two of my first mutation checks proved nothing: a unit test unmounted the page before its timer started, and the host-badge test only checked that "Host" appeared somewhere; both tests were fixed and the mutations now fail them.
- Mutation checks (each restored, each caught): room page never refreshes; page keeps asking after it is closed; Host badge for everybody; You badge for everybody; initials from the whole name.
- Result: PASS
- Bugs raised: none
- Limits: the real playing screen (cards on a table) is still to come (2.6, Phase 3); the look was checked on a laptop and a tablet screen size in Chromium only.

### T-0019 — Random seating (owner request, R-SETUP-07)
- Date/time: 2026-12-16
- Step / phase: 2.4d / Phase 2
- Type: UNIT, INTEGRATION, FUZZ, E2E
- Tester: CLAUDE (owner delegated, D-030 and D-040)
- Command(s) run: `cd backend && ./mvnw test`; `cd frontend && npm run lint`, `npm run typecheck`, `npm test`, `npx playwright test`
- Counts: backend 265 passed, 0 failed (was 250); frontend unit 31 passed (was 30); Playwright 9 passed, now also checking the seating default and the seating the host picked.
- What was tested: join order keeps the seats exactly; random start is a fair shuffle (300 seeds: more than 60 different orders, every player can end up in seat 1, same seed gives the same table); dealing and the 52 cards are unaffected; random every round reshuffles each round and announces the new order; the player next in line still starts after a shuffle (4 rounds); the other modes never move seats; the host can switch mode between rounds and the next round uses it; a player who left stays out of play; the REST settings accept and check the seating (unknown name refused, only the host, not during a round); everyone receives SEATS_SHUFFLED and every view shows the same order; the fuzz test plays all three modes (2000 games, 3,887 rounds scored) with the card-count, scoring and leak checks after every action.
- Existing tests changed: the tests that rig an exact table (GameServiceTest, GameOverTheWireTest) now create their rooms with seating JOIN_ORDER, because a new room defaults to random seats. Nothing was loosened.
- Mutation checks (each restored, each caught): join order shuffles anyway; the shuffle forgets who starts; random start also reshuffles every round; a new room defaults to join order; the start does not announce the shuffle; a bad seating name is ignored.
- Result: PASS
- Bugs raised: none
- Limits: the seating is visible in the views and events; the table screen that shows the seats around the table is step 2.6 and Phase 3.

### T-0020 — Lobby UI and socket client (step 2.5)
- Date/time: 2026-12-16
- Step / phase: 2.5 / Phase 2
- Type: E2E (two separate real browser profiles against the real backend), unit, screenshots
- Tester: CLAUDE (owner delegated, D-030 and D-040)
- Command(s) run: `cd backend && ./mvnw test`; `cd frontend && npm run lint`, `npm run typecheck`, `npm run format:check`, `npm test`, `npm run build`, `npx playwright test` (against the production build)
- Rules covered: R-ROOM-01, R-ROOM-03 to R-ROOM-05, R-ROOM-09, R-SEC-03 (socket client)
- Counts: frontend unit 73 passed (was 31); Playwright 16 passed (was 9); backend 265 passed; lint, type-check, Prettier and build clean.
- Playwright, two browser profiles (like two computers): the host creates, copies the invite link (read back from the clipboard) and the guest opens it, joins and goes Live; the host sees the guest within 3 s and both see each other as Online; the host changes the rounds and the turn timer and the guest sees the new rules without doing anything; the guest closes the tab and the host sees Offline, and when the guest opens the page again both are Online; a refresh keeps the seat (no second join, "You" on the same seat); the host cannot start alone (button off, reason shown), the guest never sees Start, with two players Start works and both see "The game has started" with the settings locked; the host leaves and the guest becomes host while the leaver is back on the home page and gets a name box on the old link; a full room (8) refuses the ninth person with a clear message.
- Screenshots read by Claude: the lobby as the guest sees it (docs/evidence/T-0020_lobby-guest.png: invite code, copy buttons, avatars in different colours, You, Online and Offline, read-only rules); the host's is saved too (T-0020_lobby-host.png).
- Real bugs found and fixed while building: (1) in development React mounts a page twice, which opened and closed a connection; the closed one's late "closed" message overwrote the new connection's status so the badge said Disconnected on a live page. Fixed in two places (a closed socket is silent; the middleware ignores older connections) with tests for both. (2) When the server removed someone, their saved seat was cleared, which made the page clean up and wipe the explanation; refusals now outlive the cleanup and belong to their own room (test: a refusal for one room is not shown on another). (3) Two players got the same avatar colour; colours now follow the seat. (4) Panels were not named regions for screen readers; fixed.
- Other test notes: the old polling room page tests were replaced by lobby tests; the old browser test that expected the "no room" message on opening a link now expects the name box and the message after trying to join. The browser tests first failed on the backend's own rate limit (10 new rooms per minute per address), which is right for the internet; the dev profile now allows more.
- Mutation checks (each restored, each caught): token in the address; closed socket keeps talking; final refusal keeps retrying; wrong subscription; old connections not ignored; no re-read after connecting; removal does not forget the seat; older room news replaces newer; older game view replaces newer; Start works with one player; guests get Start; Save on without a change; everybody looks offline; a refusal shown on every room. Two of the first attempts had patterns that did not match and were redone before being counted.
- Result: PASS
- Bugs raised: none open (the four above were found and fixed before the step was committed)
- Limits: the game table screen is step 2.6; "Online" means a socket is open, not that the person is looking at the page; a person with two tabs counts as one player.

### T-0021 — Kick, lock, leave and reconnect countdown (owner request, step 2.5b)
- Date: 2026-12-16   Tester: CLAUDE   Branch: step/2.5b-kick-lock-reconnect (base aabe210)
- Commands: `cd backend && ./mvnw clean test`; `cd frontend && npm run lint && npm run typecheck && npm run format:check && npm test && npx playwright test` (browser tests against the production build and a real backend, dev profile)
- Rules covered: R-ROOM-04, R-ROOM-10, R-TURN-09, R-ROOM-09
- Counts: backend 295 passed, 0 failed, 0 skipped (was 265); frontend unit 83 passed (was 73); Playwright 19 passed (was 16); lint, type-check and Prettier clean.
- New browser tests (two real browser profiles): the host removes a guest with two clicks and the guest is told the seat is gone; a locked room refuses a newcomer with a clear message and accepts after Unlock; a guest whose window closes mid-game makes the host see a "lost their connection" countdown, the host presses "Give 60 s more" and the number jumps, and when the guest opens the page again the countdown disappears.
- Mutation checks (each restored, each caught): backend 13 breakages (grace length, turn timer not suspended, penalty after grace, return not cancelling timers, give-time for someone not in grace, removal after 10 minutes missing, lock ignored, lock not host-only, and others); frontend 4 breakages (countdown ignoring the server clock offset, Remove shown to non-hosts, host Remove on own seat, no second click). One frontend mutation first survived (the clock offset), so a test with a different clock was added and it was then caught. Early backend patterns that did not apply were redone before being counted.
- Problems found while testing: my own browser test used a selector that matched two alerts (test bug, fixed); a removed guest sees "Your seat in this room is gone." (the socket is refused first), not the removal sentence, and the test now expects that.
- Result: PASS
- Bugs raised: none
- Limits: NOT RUN: a second real computer on a network. "Online" still means an open socket. The countdown lives on the lobby-style room page; the proper table screen is step 2.6.

### T-0022 — Table UI (step 2.6), automated part
- Date: 2026-12-16   Tester: CLAUDE   Branch: step/2.6-table-ui (base ebfe6e6)
- Commands: `cd backend && ./mvnw test`; `cd frontend && npm run lint && npm run typecheck && npm run format:check && npx vitest run && npx playwright test` (production build, real backend, dev profile)
- Rules covered: R-PEEK-01, R-TURN-02 to R-TURN-04, R-STACK-01, R-POWER-02, R-POWER-10, R-CAMBIO-01, R-CAMBIO-04, R-SEC-02
- Counts: backend 304 passed, 0 failed (was 295; +9 AllowedActionsTest); frontend unit 104 passed (was 83); Playwright 20 passed (was 19); lint, type-check and Prettier clean.
- Browser test: two real browser profiles play a whole one-round game through the table: both peek (exactly two cards each as text), the cards hide again, they take turns (draw, throw, skip powers), one stack attempt is made, Cambio is called, both see every hand, the scores and the final ranking, and the host gets Start game again. Run three times in a row, 3 of 3 passed. Screenshots read by Claude: docs/evidence/T-0022_table-peek.png and T-0022_table-round-over.png.
- Leak scan: a unit test reads the DOM of the table with hidden hands and finds no rank, suit, label or data attribute in any hand; an expired reveal is not in the DOM even if still in the data; the store test confirms a seen card is gone from the store after expiry (also with a browser clock a minute off).
- Mutation checks (each restored, each caught unless noted): frontend 11 breakages (swap shown without the server allowing it, wrong stack window id, King swap without a first pick, Jack on own slot, reveal timer too late, store not deleting, table not hiding expired, Cambio always shown, throw shown after a taken discard, hidden slot showing a card, next-round button for guests); backend 5 breakages of allowedActions (throw after taken discard, Cambio too early, wrong turn owner, I'm back vs Step away, stack with an empty hand). The last one first survived; a test with an emptied hand was added and then caught it. One early frontend pattern did not match (prettier had reflowed the line) and was redone before being counted.
- Transient: one run of the unit suite reported every file as failed to load ("Vitest failed to find the current suite") and then passed on the next run with no change; seen twice during this step (also once earlier as "no tests"). Not root-caused; the last 6 full runs were all green. Watch for it.
- Changed test (not weakened, D-052): e2e/lobby.spec.ts "R-ROOM-01 the host cannot start alone..." expected the lobby's "The game has started" line and a disabled rounds box; the table now replaces the lobby, so it expects the table for both players and the rules box gone.
- Result: automated part PASS. Step status: waiting for the owner's manual round (Manual verify: YES), so not DONE (H6).
- Bugs raised: none
- Limits: NOT RUN: stack race with several browsers at once, power cards in a browser (covered by unit tests only until 2.7), a phone or tablet screen, reconnect in the middle of a peek. The table is plain on purpose.

### T-0023 — Owner's first manual round, and the fixes (step 2.6)
- Date: 2026-12-16   Tester: OWNER (manual), then CLAUDE (fixes)   Branch: step/2.6-table-ui
- Manual result: FAIL. Owner reported: powers seemed usable several times, repeated penalty cards ending with more than 7 cards, and no stacking while somebody was using a power.
- Outcome: first two are one UI bug (B-0004). The third was the old R-STACK-08, changed by the owner (D-053).
- After the fixes: backend 309 passed, 0 failed (was 304); frontend unit 107 passed (was 104); Playwright 21 passed (was 20), including a new two-browser test where the other player stacks while a power is running; lint, type-check and Prettier clean.
- Failing first: the 3 new table tests and the new engine tests were run and failed before the fixes.
- NOT RUN: the owner's re-test by hand.

### T-0024 — Dev sandbox page (owner request)
- Date: 2026-12-16   Tester: CLAUDE   Branch: step/2.6b-sandbox (on top of 56eeaf6)
- Counts: backend 314 passed, 0 failed (was 309; +5 SandboxApiTest, including "does not exist in prod"); frontend unit 107 passed; Playwright 22 passed (was 21; new sandbox.spec.ts plays a chosen Queen, a stack during the power, and Time's up on one page); lint, type-check, Prettier clean.
- Screenshot read by Claude: docs/evidence/T-0024_sandbox.png
- Result: PASS
- Bugs raised: none

### T-0025 — Stack first, then the power (D-055)
- Date: 2026-12-16   Tester: CLAUDE   Branch: step/2.6c-stack-before-power (on top of b60f48e)
- Counts: backend 315 passed, 0 failed; frontend unit 108 passed; Playwright 22 passed (two-browser test and sandbox test both play the new order); lint, type-check, Prettier clean.
- One earlier full backend run had a teardown error in LobbySocketTest, not reproduced (B-0005).
- NOT RUN: a game by hand with two people (postponed by the owner).
- Result: PASS (automated)

### T-0026 — Multi-browser E2E tests (step 2.7)
- Date: 2026-12-16   Tester: CLAUDE   Branch: step/2.7-e2e (base 951a7b5)
- Commands: `cd backend && ./mvnw test` (3 times); `cd frontend && npx playwright test` (3 times in a row, production build, real backend, dev profile, 1 worker, no retries)
- Counts: backend 316 passed, 0 failed, in each of 3 runs; Playwright 36 passed, 0 failed, 0 flaky, in each of 3 runs (1.1, 1.3, 1.5 min).
- New: e2e/game.spec.ts, 14 scenarios with one browser per player and chosen cards: 3-player correct Cambio; wrong Cambio on a tie; automatic Cambio by emptied hand; correct stack; wrong stack; 4 players with three stacking at once; Queen, Jack, Ace, King; Queen shows a Queen then stack it; draw pile runs out and reshuffles; 2-round game with final ranking; host leaves mid-lobby.
- Sandbox got two options for this (dev/test only): choose the draw pile, choose the number of rounds.
- Flaky test found and fixed at its cause: B-0005.
- HTML report: frontend/playwright-report (not in git), open with `npx playwright show-report`. Traces of failures go to frontend/test-results (not in git).
- Result: PASS
- Bugs raised: none new

### T-0027 — Shared link (step 2.8), automated part
- Date: 2026-12-22   Tester: CLAUDE   Branch: step/2.8-share
- Counts: frontend unit 111 passed (+3 for endpoint.test.ts); proxy tests (node --test) 5 passed; Playwright through the PUBLIC https link: a whole 2-player round passed (19.6 s, against about 11 to 15 s locally) and the 3 host-control and reconnect tests passed (22 s); full local suite re-run before commit.
- Safety checked on the live link with curl: /, /room/ABCDE, /api/... answered by the game; /dev/sandbox, /dev/console, /dev/rooms/ABCDE/events, /sandbox, /actuator/health, /%64ev/sandbox, /api/../dev/sandbox, /_next/webpack-hmr all 404; a POST to /dev/sandbox is refused. Talking to the prod-profile game server directly, /dev/sandbox and /dev/console are also 404 (two separate layers).
- Mutation checks on the proxy: 10 of 11 breakages caught (blocked words removed one by one, case rule, decoding loops, path normalisation, open upgrades, caller address, 404 turned into 200). The 11th (dropping a redundant // clean-up) survives because the URL parser and the raw-path check already cover it.
- Problems found and fixed on the way: the start script read the empty tunnel log too early (bug in my script); the public link needed longer than 60 s to come online (wait is now 240 s); a test hung on loopback sockets of its own fake servers (run with --test-force-exit); the removed-guest browser test hard-coded one of two intended messages (D-056).
- Clean start from scratch with the script: 75 s to a self-checked link.
- Result: automated part PASS. Manual part (a friend on mobile data plays a round with the owner) NOT RUN yet, so step 2.8 is not DONE (H6).
- Limits: latency was measured only from this laptop to Cloudflare and back, not from another country; free tunnels have no uptime guarantee.

### T-0028 — B-0006 host cannot return, no new host
- Date: 2026-12-28   Tester: OWNER (found it by playing), then CLAUDE (fix)   Branch: step/2.8b-host-return
- Owner result for the manual part of 2.8: a remote game with a friend was played; the bug above was found. Other feelings (lag, rules) not reported yet.
- Failing first: 6 new RoomServiceTest tests, the join-form unit test and MyRooms.test.tsx all failed before the fix.
- Counts after: backend 323 passed (was 316); frontend unit 116 passed (was 111); Playwright 39 passed (was 36; new e2e/rejoin.spec.ts replays the owner's story: lock, close the tab, back from the home page and by typing the code; a host who stays away 30 s hands the room to the guest, who starts the game, and the old host returns as a normal player); proxy 5 passed; lint, type-check, Prettier clean.
- Mutation checks: backend 9 breakages (8 caught; two equivalent survivors: the stale timestamp and a redundant connected check; one real gap, the missing announcement, got a test and was then caught); frontend 5 breakages (4 caught; the fifth, unrelated storage keys, got a test and was then caught).
- Problem on the way: all three new browser tests first failed because another program (Grindly, the owner's other project) was using port 8080 and the test setup reused it. Not our code. Fixed by E2E_API_PORT (run: `E2E_API_PORT=8090 npx playwright test`). Note for the owner: with Grindly running, Cambio's own server cannot use 8080.
- The shared link was stopped after the game.
- Result: PASS (automated). The owner's re-test by hand is NOT RUN yet.

### T-0029 — Make host (R-ROOM-11)
- Date: 2026-12-28   Tester: CLAUDE   Branch: step/2.8c-make-host
- Failing first: the new API, service and game tests (did not compile before the method existed), and the two component tests.
- Counts: backend 327 passed (was 323); frontend unit 120 passed (was 116); Playwright 40 passed (was 39; new e2e/makehost.spec.ts with three browsers: hand over in the lobby, then again in the middle of a game); lint, type-check, Prettier clean.
- Mutation checks: backend 6 breakages (5 caught at first; the missing announcement got its own test and was then caught); frontend 4 breakages, all caught.
- Problem on the way: the new browser test first failed only because the browser tests run the BUILT game server and the jar had not been rebuilt; after rebuilding it passed. Port 8090 is used for the game server because Grindly uses 8080 (E2E_API_PORT).
- Result: PASS (automated). The owner's try-out is NOT RUN yet.

### T-0030 — Step 2.8 manual test: a game with a friend far away (owner)
- Date: 2026-12-27 (evening, India time), logged 2026-12-28   Tester: OWNER   Build: main at f2f9d2f, shared copy (prod profile) through the Cloudflare tunnel, room RAV5B
- What happened: the owner and friends (the server log shows three players) played from different places through the public link, at least 3 rounds. The server log of that session has no errors and no warnings.
- Owner's result: "logic was ok, no problem there". The one real problem was B-0006 (host locked the room, closed the tab, could not return, nobody could start): fixed, see T-0028 and T-0029, and the owner accepted the lock fix.
- Owner's rule feeling: the timing windows (stack window, power time) feel too short. The owner decided they will be redesigned later to give a little more time (D-059). Defaults stay as they are for now.
- Not reported: lag or latency feel; the owner did not describe any.
- Result: PASS for step 2.8 ("a remote friend completed a round"). This also counts as a first, informal Playtest B (3 players, 3 or more rounds, no scribe, no event log). It does not replace A (solo) or C (6 to 8 players).

### T-0031 — Reference study (step 3.1), CardMeister in Next.js
- Date: 2026-12-28   Tester: CLAUDE   Branch: step/3.1-reference-study
- Test: throwaway Next.js 16.5.1 app in a temp folder (not in the repo), production build, CardMeister loaded from public/ with next/script; Playwright Chromium and WebKit 27.2.
- Result: PASS. 5 of 5 cards drawn in both, redraw on attribute change, 0 console errors, 0 outside requests. Evidence: docs/evidence/T-0031_step-3.1_cardmeister-webkit.png
- NOT RUN: a real iPad or Mac Safari.
- Step status: findings written; waiting for the owner to choose (Manual verify: YES).

### T-0032 — Visual foundation (step 3.2), automated part
- Date: 2026-12-28   Tester: CLAUDE   Branch: step/3.2-visual-foundation
- Counts: frontend unit 132 passed (was 120); Playwright 46 passed (was 40; new e2e/look.spec.ts); lint, type-check, Prettier clean. Backend unchanged, not re-run (the only backend difference is an uncommitted whitespace edit of the owner's in GameController.java).
- New checks: for 2 to 8 players at 1366x768, 1920x1080 and 820x1180 no hand overlaps another or the middle, nothing runs off the side, my seat is lowest, and on the laptop size my hand is on screen without scrolling (also in a real 8-player game); my look changes only my screen and survives a reload; a face-down slot's HTML names no card; the card preview page draws every style.
- Problems found and fixed: the table collapsed into one tall column because the page did not ask for full width (the real room page had the same flaw); on a laptop my own hand was below the screen edge (middle panel too tall).
- Mutation checks: 4 breakages (seat of "me" ignored, left seats order, unknown stored style accepted, look change not announced), all caught.
- Screenshots read by Claude: docs/evidence/T-0032_*.png.
- Result: automated part PASS. Manual part NOT RUN (Manual verify: YES), so step 3.2 is not DONE.
- Limits: not tried on a real tablet or iPad; no animation yet; classic cards' corner numbers are small (D-062).

### T-0033 — Richer tables (step 3.2, owner feedback)
- Date: 2026-12-28   Tester: CLAUDE   Branch: step/3.2-visual-foundation
- Counts: frontend unit 132 passed; Playwright 46 passed; lint and Prettier clean.
- The laptop-fit test caught the first version of the thicker rail (hand 17 px below the limit for 4 players); rail, padding and badges were slimmed and it passed.
- Screenshots read by Claude: docs/evidence/T-0033_table-*.png.
- Result: PASS (automated). Owner's opinion NOT RECORDED yet.

### T-0034 — Step 3.2 manual check (owner)
- Date: 2026-12-28   Tester: OWNER   Branch: step/3.2-visual-foundation
- Owner's result: cards accepted earlier ("it looks good"); after seeing all nine tables side by side: "all are good except 8" (Party). Party removed (D-065).
- After removing it: frontend unit 133 passed, Playwright 46 passed, lint, type-check, Prettier clean.
- Not reported: a check on a real tablet.
- Result: PASS. Step 3.2 DONE.

### T-0035 — Waiting room follows my table (owner feedback)
- Date: 2026-12-28   Tester: CLAUDE   Branch: step/3.2b-waiting-room-table
- Failing first: PlayersTable.test.tsx D-061 failed before the change. After: frontend unit 134 passed, Playwright 46 passed, lint and type-check clean. Screenshot read by Claude: docs/evidence/T-0035_waiting-room-galaxy.png.
- Result: PASS

### T-0036 — Two-row hands (owner's sketch)
- Date: 2026-12-28   Tester: CLAUDE   Branch: step/3.2c-hand-layout
- Failing first: the two new handCell tests. After: frontend unit 136 passed, Playwright 46 passed, lint clean.
- Problems found by the tests and fixed: two rows pushed my hand below a laptop screen (my hand moved to the middle column, cards slightly smaller); a new class name contained "ace" and tripped the hidden-card scan. The layout test now compares the bottom edges to check that my seat is lowest.
- Result: PASS (automated). Owner's opinion NOT RECORDED yet.

### T-0037 — Declutter (owner feedback)
- Date: 2026-12-28   Tester: CLAUDE   Branch: step/3.2d-declutter
- Counts: frontend unit 137 passed; Playwright 47 passed (new: the look menu floats and moves nothing; no back choice); lint and type-check clean. Screenshot read by Claude: docs/evidence/T-0032_real-8p-laptop.png.
- Result: PASS (automated). Owner's opinion NOT RECORDED yet.

### T-0038 — Phone layout sketch (owner question)
- Date: 2026-12-28   Tester: CLAUDE   Branch: step/3.2f-phone-preview
- Counts: frontend unit 137 passed; Playwright 48 passed (new: the sketch fits a 390x700 phone with 4 and 8 players; real pages stay blocked on phones); lint and type-check clean. One unit run failed to load entirely before passing (B-0007).
- Screenshots read by Claude: docs/evidence/T-0038_phone-*.png.
- NOT RUN: on a real phone (the owner's); stacking by touch.
- Result: PASS (automated)

### T-0039 — Box around the emblem, stuttering glow (B-0008)
- Date: 2026-12-28   Tester: CLAUDE   Branch: step/3.2g-glow-and-emblem
- Failing first: both new browser tests. After: Playwright 50 passed, lint clean. Screenshot read by Claude.
- Result: PASS (automated). Smoothness as the eye sees it: NOT RECORDED, owner to judge.

### T-0040 — Card movement (steps 3.3 and 3.4), automated part
- Date: 2026-12-28   Tester: CLAUDE   Branch: step/3.3-card-movement
- Counts: frontend unit 143 passed (6 new for the move planner); Playwright 53 passed (new e2e/movement.spec.ts: a real draw and swap fly on both screens and leave nothing behind; every preview button moves the right number of cards; reduced motion moves nothing); lint and type-check clean.
- Mutation checks on the planner: 4 breakages, see the run output of 2026-12-28; all caught.
- Frame timing while dealing 4 hands, headless Chromium on the owner's laptop: median 16.7 ms, worst 16.8 ms. NOT MEASURED: 8 players, a real tablet.
- Screenshots read by Claude: docs/evidence/T-0040_*.png.
- Result: automated part PASS. Feel: NOT RUN (owner, Manual verify: YES).

### T-0041 — Holding spot (B-0009)
- Date: 2026-12-28   Tester: OWNER (found it), CLAUDE (fix)   Branch: step/3.3-card-movement
- Failing first: the new planner test and the new browser test. After: frontend unit 144 passed, Playwright 54 passed, lint and type-check clean. Screenshots read by Claude: docs/evidence/T-0041_*.png.
- Result: PASS (automated). Owner re-check NOT RUN yet.

### T-0042 — Power card page with every hand visible (owner request)
- Date: 2026-12-29   Tester: CLAUDE   Branch: step/3.3-card-movement
- Counts: backend 329 passed twice (was 327; +2 sandbox tests); frontend unit 144 passed; Playwright 55 passed (new e2e/powers.spec.ts). Screenshot read by Claude: docs/evidence/T-0042_powers-page.png.
- Problem on the way: B-0010 (flaky stack race test), fixed.
- Result: PASS (automated). The owner's logic check NOT RUN yet.

### T-0043 — Second stack time only after Queen and Ace (D-071)
- Date: 2026-12-29   Tester: OWNER (found it), CLAUDE (change)   Branch: step/3.3b-second-stack-time
- Failing first: the new StackTest cases. After: backend 333 passed (was 329); frontend unit 145 passed; Playwright 55 passed; lint and type-check clean.
- Result: PASS (automated). Owner re-check NOT RUN yet.

### T-0044 — Skip turn, put back, taken card visible (D-072)
- Date: 2026-12-29   Tester: CLAUDE   Branch: step/3.3c-skip-turn
- Failing first: the engine tests (command did not exist) and three table tests. After: backend 338 passed (was 333; the random-play robot now also skips turns, 2000 games); frontend unit 148 passed; Playwright 56 passed; lint and type-check clean.
- Result: PASS (automated). Owner check NOT RUN yet.

### T-0045 — Draw pile refills at once (D-073); owner accepted the earlier work
- Date: 2026-12-29   Tester: OWNER (checked movement, power order, skip: "everythings good till now"), CLAUDE (change)   Branch: step/3.3d-instant-reshuffle
- Steps 3.3, 3.4 and D-071, D-072 accepted by the owner and merged.
- After the change: backend 339 passed (was 338); Playwright 56 passed; lint clean. With the refill switched off, 3 tests fail (checked after writing the fix, not before).
- Result: PASS (automated)

### T-0046 — No early card before a flight (B-0011)
- Date: 2026-12-29   Tester: OWNER (found it), CLAUDE (fix)   Branch: step/3.3e-no-flash
- Failing first: the new frame-by-frame browser test (11 early frames). After: 0 early frames on both screens; backend 339 passed, frontend unit 148 passed, Playwright 57 passed, lint and type-check clean.
- The test covers a draw; swap, throw, stack and deal use the same covering path and are not checked frame by frame.
- Result: PASS (automated). Owner check NOT RUN yet.

### T-0047 — Alerts for Cambio and for an empty hand, new results screen
- Date: 2026-12-29   Tester: CLAUDE   Branch: step/3.5-endings
- Failing first: 4 new unit tests. After: frontend unit 152 passed; Playwright 57 passed (real games check both headlines and that "Start the next round" is visible on a 1366x768 screen); lint and type-check clean. Backend unchanged.
- Problems found in screenshots and fixed: the table showed through the results; the results were squeezed into the table's height and cut off the next-round button.
- Screenshots read by Claude: docs/evidence/T-0047_*.png.
- Result: PASS (automated). Owner check NOT RUN yet.

### EXAMPLE — do not count. T-0000 — Stack: wrong stack returns card to same slot
- Date/time: 2026-12-20 19:10
- Step / phase: 1.6 / Phase 1
- Type: UNIT
- Tester: CLAUDE
- Commit: a1b2c3d   Branch: step/1.6-stack-window
- Environment: Java 21.0.5, macOS 15, profile test
- Command(s) run: `cd backend && ./mvnw -q test -Dtest=StackRulesTest`
- Rules covered: R-STACK-05, R-PEN-01, R-PEN-03, R-TURN-07
- Counts: passed 14, failed 0, skipped 0   Duration: 2.1 s
- Failures: none
- Result: PASS
- Evidence / output location: console output summarised above
- Bugs raised: none
- Notes: slot 1 Ace wrongly stacked returned to slot 1; penalty card became slot 6.

## T-0048

- Date/time: 2026-12-29
- Step / phase: 3.6 / Phase 3
- Type: UNIT, E2E
- Tester: CLAUDE
- Commit: working tree on step/3.6-sound, from c940f56
- Environment: Windows 11, frontend against the dev backend on 8090
- Command(s) run: `npm run lint`, `npm run typecheck`, `npx vitest run`, `npx playwright test`
- Rules covered: R-TURN-09, R-CAMBIO-06, R-STACK-05 (which sound each gets)
- Counts: unit 157 passed, browser 58 passed, failed 0
- Failures: none
- Result: PASS
- NOT RUN: listening to the sounds (Claude cannot hear); real tablet. Backend not re-run (no backend change).

## T-0049

- Date/time: 2026-12-29
- Step / phase: host timers and Cambio sound / Phase 3
- Type: UNIT, SERVICE, INTEGRATION, E2E
- Tester: CLAUDE
- Commit: working tree on step/3.7-timers, from f464e8d
- Environment: Windows 11, Java 21.0.12, frontend against the dev backend on 8090
- Command(s) run: `./mvnw -q package`, `npm run lint`, `npm run typecheck`, `npx vitest run`, `npx playwright test`
- Rules covered: R-POWER-10, R-STACK-08, R-PEN-04
- Counts: backend 342, unit 157, browser 58, failed 0
- Failures: first run had 1 backend error (wrong slot number in the new test), 3 unit and 1 browser failures (new labels renamed existing ones); fixed, labels kept as before
- Result: PASS
- NOT RUN: listening to the new sound (Claude cannot hear)

## T-0050

- Date/time: 2026-12-29
- Step / phase: B-0012 / Phase 3
- Type: UNIT, E2E
- Tester: CLAUDE
- Commit: working tree on fix/sound-first-go, from 4bdc347
- Environment: Windows 11, frontend against the dev backend on 8090
- Command(s) run: `npm run lint`, `npm run typecheck`, `npx vitest run`, `npx playwright test`
- Rules covered: none (sound)
- Counts: unit 157, browser 58, failed 0
- Result: PASS
- NOT RUN: listening on real speakers or headphones; backend (unchanged)

## T-0051

- Date/time: 2026-12-29
- Step / phase: 3.5 end of round and game / Phase 3
- Type: UNIT, E2E, screenshot
- Tester: CLAUDE
- Commit: working tree on step/3.5-results, from b4f34a5
- Environment: Windows 11, frontend against the dev backend on 8090
- Command(s) run: `npm run lint`, `npm run typecheck`, `npx vitest run`, `npx playwright test`
- Rules covered: R-CAMBIO-06, R-SCORE-06
- Counts: unit 159, browser 58, failed 0
- Result: PASS
- NOT RUN: listening to the new tunes; backend (unchanged). Third podium step height changed after the run.

## T-0052

- Date/time: 2026-12-29
- Step / phase: logo / Phase 3
- Type: UNIT, E2E, screenshot
- Tester: CLAUDE
- Commit: working tree on step/3.7-logo, from 1e07f4d
- Environment: Windows 11, frontend against the dev backend on 8090
- Command(s) run: `npm run lint`, `npm run typecheck`, `npx vitest run`, `npx playwright test`
- Counts: unit 159, browser 58, failed 0
- Result: PASS
- NOT RUN: backend (unchanged)

## T-0053

- Date/time: 2026-12-29
- Step / phase: logo ideas, second batch (dev page only) / Phase 3
- Type: screenshot, lint, typecheck, build
- Tester: CLAUDE
- Commit: working tree on step/3.7-logo-2, from c047fbe
- Command(s) run: `npm run lint`, `npm run typecheck`, `npm run build`, screenshots of /dev/logos
- Result: PASS
- NOT RUN: unit and browser tests (only the dev-only logo sheet changed)

## T-0054

- Date/time: 2026-12-29
- Step / phase: logo proposals, third batch (dev page only) / Phase 3
- Type: lint, typecheck, build, screenshot
- Tester: CLAUDE
- Commit: working tree on step/3.7-logo-3, from 805afb8
- Result: PASS
- NOT RUN: unit and browser tests (only the dev-only logo sheet changed)

## T-0055

- Date/time: 2026-12-29
- Step / phase: logo / Phase 3
- Type: UNIT, E2E, screenshot
- Tester: CLAUDE
- Commit: working tree on step/3.7-ace-logo, from c0cb859
- Environment: Windows 11, frontend against the dev backend on 8090
- Command(s) run: `npm run lint`, `npm run typecheck`, `npx vitest run`, `npx playwright test`, screenshots of home and room
- Counts: unit 159, browser 58, failed 0
- Result: PASS
- Notes: selecting the logo from a script returns no text. The logo's frame was widened after the test run (left edge was clipped).
- NOT RUN: backend (unchanged)

## T-0056

- Date/time: 2026-12-29
- Step / phase: 3.5 stack time ring / Phase 3
- Type: UNIT, E2E, screenshot
- Tester: CLAUDE
- Commit: working tree on step/3.5-ring, from 8cbd3ed
- Environment: Windows 11, frontend against the dev backend on 8090
- Command(s) run: `npm run lint`, `npm run typecheck`, `npx vitest run`, `npx playwright test`
- Rules covered: R-STACK-07, R-STACK-08
- Counts: unit 161; browser 58 on the last full run
- Failures: one full run had 57 passed and 1 failed (B-0013), which passed alone and in the next full run
- Result: PASS with a flaky test noted
- NOT RUN: backend (unchanged); a real game with another player

## T-0057

- Date/time: 2026-12-29
- Step / phase: B-0014 / Phase 3
- Type: UNIT, E2E, screenshot
- Tester: CLAUDE
- Commit: working tree on fix/steady-table, from 8ec7c65
- Environment: Windows 11, frontend against the dev backend on 8090
- Command(s) run: `npm run lint`, `npm run typecheck`, `npx vitest run`, `npx playwright test`
- Rules covered: R-TURN-07
- Counts: unit 161, browser 61, failed 0
- Result: PASS
- NOT RUN: backend (unchanged); more than two penalty cards at once on a narrow screen

## T-0058 — Step 3.7 visual check

- Date/time: 2026-12-29
- Step / phase: 3.7 / Phase 3
- Type: E2E, scripted measurements, screenshots
- Tester: CLAUDE
- Commit: working tree on step/3.7-visual-qa, from d01edfc
- Environment: Windows 11, headless Chromium, frontend against the dev backend on 8090
- Counts: unit 161, browser 62, failed 0

| Checklist item | Result |
|---|---|
| 1366x768, 1536x864, 1920x1080, 1180x820, 820x1180 with 2, 4, 6, 8 players: no overlaps | PASS after B-0015 |
| 20-character names not overflowing | PASS (cut short, full name on hover) |
| Touch targets 44 px on tablet (table and waiting room) | PASS after fixes; fold header fixed after the measurement |
| Frame rate, 8-player deal | PASS: median 16.7 ms, worst 16.8 to 33 ms (headless, this laptop) |
| Slow 4G, one player | PASS: same state as the host after 6 moves |
| Tab hidden and shown mid-game | PASS (hidden was simulated) |
| Reduced motion | PASS (e2e/movement.spec.ts) |
| Face-down card DOM scan | PASS (existing tests) |
| No console errors | PASS in these runs (not a whole game to the end) |
| Contrast and readability | NOT RUN as a measurement; owner to judge |
| 4+ friend playtest | NOT RUN (owner) |

## T-0059

- Date/time: 2026-12-30
- Step / phase: 4.1 / Phase 4
- Type: unit, service, socket integration, E2E, screenshots
- Tester: CLAUDE
- Commit: working tree on step/4.1-chat, from ea202d1
- Environment: Windows 11, Java 21.0.12.1, Node v26.13.1, headless Chromium, backend on 8090
- Commands: `./mvnw -q package`; `npx vitest run`; `E2E_API_PORT=8090 npx playwright test`; `tsc --noEmit`; `npm run lint`
- Counts: backend 351, frontend unit 168, browser 64, failed 0

First unit run had 3 failures: two socket tests listed only the old subscriptions (extended, D-080), and the chat button read as "Chat1 unread" to a screen reader (fixed in the button). Covered: XSS text shown literally, history after reload, emote on the sender's seat without moving it, 1000-character paste blocked, sixth message refused. NOT RUN: owner's manual check (4.1 is Manual verify: YES).

## T-0060

- Date/time: 2026-12-30
- Step / phase: 4.1 / Phase 4 (owner feedback: B-0016, D-081)
- Type: unit, service, E2E, screenshot
- Tester: CLAUDE
- Commit: working tree on step/4.1-chat-fixes, from 73e8a38
- Environment: Windows 11, Java 21.0.12.1, Node v26.13.1, headless Chromium, backend on 8090
- Counts: backend 351, frontend unit 168, browser 64, failed 0

First browser run had 1 failure: the new name plate's padding put my hand 2 px below a 768 px screen (look.spec.ts:115). Padding removed, test unchanged.

## T-0061

- Date/time: 2026-12-30
- Step / phase: 4.2 / Phase 4 (first part)
- Type: service tests, E2E refresh in each phase
- Tester: CLAUDE
- Commit: working tree on step/4.2-reconnect, from 862f1f0
- Environment: Windows 11, Java 21.0.12.1, Node v26.13.1, headless Chromium, backend on 8090
- Counts: backend 356 passed; browser full run 65 passed and 1 failed, then the 2 reload tests rerun: 2 passed

Failures on the way were mistakes in the new tests (message counter, Cambio before a full turn each, an extra time-up) and one run against a server jar rebuilt while running. No application code changed. NOT RUN: Wi-Fi off and lid closed (owner).

## T-0062

- Date/time: 2026-12-30
- Step / phase: 4.3 / Phase 4 (and owner feedback on the turn plate and clock sound)
- Type: unit, E2E, screenshot
- Tester: CLAUDE
- Commit: working tree on step/4.3-anti-peek, from 5081b8e
- Environment: Windows 11, Node v26.13.1, headless Chromium, backend on 8090
- Counts: frontend unit 171, browser 71, failed 0. Backend not changed (356 at T-0061).

Found on the way: a refresh counted as leaving (fixed in useScreenGuard); the new notice was a second "status" region and broke 3 table tests (notice fixed, tests unchanged). Tab switch, blur and PrintScreen are simulated events. NOT RUN: a real tab switch, leaving real full screen, real PrintScreen, an OS screenshot, and listening to the ticks (owner).
