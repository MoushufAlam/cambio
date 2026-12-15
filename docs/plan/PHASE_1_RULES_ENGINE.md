# Phase 1 — Rules engine (Java only, no web)

**Goal:** the entire game in plain Java, proven by tests, before any network or UI exists.
**Entry:** Phase 0 exit passed; RULES.md signed off. **Exit:** step 1.10. **Rough effort:** 3 to 6 sessions.
**Tag at exit:** `v0.1-engine`

**Why this order:** if the rules are wrong, everything built on them is wrong. Tests can check rules without you at the keyboard, so this phase works well while you are at work. Your manual part is small but important: confirming the engine plays the game the way your friends play it.

**Engine design (for the plans below; Claude confirms it in each plan)**
- Package `com.cambio.game.engine`, no Spring imports.
- A `Game` object holds: players (seat order), hands as slot lists, draw pile, discard pile, current phase, whose turn, pending power, stack window, scores, round number.
- `GameEngine.apply(game, command)` validates the command against the current phase and returns the new state plus a list of **events** (public and private). Illegal commands throw a named exception or return a rejection with a reason code; they never change state.
- Phases (names may vary): `PEEK`, `TURN_START`, `AWAITING_PLACEMENT`, `AWAITING_POWER`, `STACK_WINDOW`, `ROUND_OVER`, `GAME_OVER`.
- Time and randomness are injected: `Clock`, `RandomGenerator`.
- The engine exposes `closeStackWindow(windowId)`, `expirePower()`, `expireTurn()`, `endPeek()`; the service layer (Phase 2) calls them from timers.

**Standard test helpers** (built in 1.2 and 1.3, used everywhere): `DeckBuilder.of("AS","4H",...)` for a rigged deck; `GameFixture` to create a game with N players and known hands; assertion helpers for hands and piles.

**Every step in this phase:** Mode: plan then build. Branch `step/<id>-<slug>`. Claude must run and log the whole backend suite (`./mvnw test`) at the end of every step in addition to the step's own tests.

---

### Step 1.1 — Backend scaffold

**Manual verify:** YES (light)

**Goal:** a runnable Spring Boot app with the feature package skeleton and a working test setup.

**Prompt:** `Work on step 1.1 from docs/plan/PHASE_1_RULES_ENGINE.md. Use plan mode. (use context7 to check current Spring Boot and Maven wrapper setup.)`

**Approve only if**
- Java 21, Maven wrapper (`mvnw`, `mvnw.cmd`) committed, in `backend/`, group `com.cambio`.
- Dependencies only: web, validation, websocket, actuator, test. No JPA, security or Lombok.
- Feature packages `room`, `game`, `player`, `chat`, `config`, `common` each with a `package-info.java` describing the feature in one line. No empty junk classes.
- `application.yml` with profiles `dev`, `test`, `prod`; `prod` has nothing dev-only.
- Logging configured (console, readable); JSON action-log format decided but may be built in 2.3.
- One smoke test (context loads) and the actuator health endpoint enabled.

**Claude must run and log:** `./mvnw test` (record counts), start the app, request `/actuator/health`, stop the app.

**You test**
1. `cd backend` then `./mvnw test` (Windows: `mvnw.cmd test`). Expect `BUILD SUCCESS`.
2. `./mvnw spring-boot:run`. Expect a log line saying it started on port 8080.
3. In a browser open `http://localhost:8080/actuator/health`. Expect `{"status":"UP"}`.
4. Stop the app with Ctrl+C.

**Done when:** the three results above, plus the folder layout matches CLAUDE.md section 4; logged in TEST_LOG.

**Common problems:** port 8080 busy → stop the other program or ask Claude to set `server.port`. Java mismatch → `java -version` and `JAVA_HOME`. Maven download blocked by network → tell Claude the error.

---

### Step 1.2 — Cards, deck, shuffler, values

**Manual verify:** NO (tests are enough; you skim the report)

**Goal:** the card model and everything about a deck, with deterministic shuffling.

**Build:** `Rank`, `Suit`, `Card` (record), `CardValue` (Ace 1, 2 to 10 face, J/Q/K 10), `Deck` (draw, size, peek-free), `DeckFactory.standard()`, `DeckShuffler` (Fisher–Yates using an injected `RandomGenerator`), test helper `DeckBuilder`. Cards in a game also get opaque random instance IDs (R-SEC-04) via a `CardInstance` wrapper.

**Rules covered:** R-SCORE-01, R-SETUP-01, R-DECK-04, R-SEC-04 (IDs).

**Approve only if**
- Decision on jokers follows OQ-07 (default none).
- `DeckShuffler` takes an injected random source; production wiring uses a secure seed; the engine never calls `new Random()` or `Math.random()`.
- Tests are named by rule ID.

**Claude must run and log:** full suite. Tests to include: 52 unique cards; correct value for each rank (table-driven for all 13); same seed gives same order; different seeds give different orders; shuffle keeps all 52 cards; instance IDs are unique and do not correlate with deck order (check no sorted pattern); `DeckBuilder` builds exact sequences.

**You test:** skim the test report: confirm test names read as rules, and confirm the 13-rank value table matches the values you play with.

**Done when:** all of the above pass and are logged; Tests column in RULES.md filled for the covered rules.

---

### Step 1.3 — Game setup and dealing

**Manual verify:** NO

**Goal:** create a game for 2 to 8 players, deal, flip the first discard, choose the starter.

**Build:** `Game`, `PlayerState`, `Hand` (list of `Slot` with stable index and state OCCUPIED/EMPTY), `GameSettings` (rounds, minCircles, peekSeconds, stackSeconds, powerSeconds, turnSeconds, penalty values, penalty fallback points), setup service logic in the engine: validate player count, deal 5 face down one at a time in seat order, flip the starting discard card (no power, no window), pick the first player (injected random).

**Rules covered:** R-SETUP-02 to R-SETUP-06, R-TURN-07 (slots), R-DECK-01.

**Approve only if**
- Slots are objects with a fixed index, not a list that can shift.
- OQ-01, OQ-02, OQ-13 answers are applied (defaults: peek slots 1 and 2; flip start card; min 2 players).
- With 8 players: 40 cards dealt, 1 flipped, 11 left in the draw pile (assert this).

**Claude must run and log:** tests for: 2 players and 8 players deal correctly; 1 and 9 players rejected; each player has exactly slots 1 to 5, all occupied; all cards distinct across hands and piles (52 total); the starting discard exists and triggered no power; starter selection uses the injected random; settings validation (ranges from RULES.md).

**You test:** none required. If you want, read the `GameFixture` and check it creates a table you would recognise.

**Done when:** logged and rules table updated.

---

### Step 1.4 — Peek and turn flow

**Manual verify:** NO (you will see it in 1.9)

**Goal:** peek phase and a full turn without powers or stacking: draw, take discard, swap, throw, reshuffle.

**Build:** commands `EndPeek`, `DrawFromDeck`, `TakeDiscard`, `SwapDrawn(slot)`, `DiscardDrawn`; hidden drawn card held privately in state; swap puts old card on discard; turn order clockwise; draw pile reshuffle when empty; empty-after-reshuffle behaviour; absolute slots. In this step power cards are treated as plain discards with a clearly marked hook (powers come in 1.5; stack windows in 1.6).

**Rules covered:** R-PEEK-01 to R-PEEK-03, R-PEEK-05, R-TURN-01 to R-TURN-05, R-TURN-07, R-TURN-08, R-DECK-01 to R-DECK-03, R-TURN-09 (timeout command only).

**Approve only if**
- Illegal actions are rejected without changing state: acting out of turn, swapping into an empty slot, taking from the discard pile and then trying to throw it, drawing twice.
- OQ-14 (no put-back) is applied.
- Reshuffle puts "discard minus top" under a fresh shuffle and keeps the top card as discard top.

**Claude must run and log:** tests: draw then swap (old card on discard, new card face down in that slot, others unchanged); draw then throw; take discard then swap; take discard cannot be thrown; turn passes clockwise and wraps; reshuffle when the deck empties; after reshuffle all 52 cards still accounted for; deck empty and no reshuffle possible (everything in hands) → draw unavailable but discard-take available; turn timeout skips the turn and counts skips; three skips marks the player away; peek ends only through `EndPeek` and turn 1 cannot start before it.

**You test:** none. (Optional: read the test names; they should read like your game.)

**Done when:** all logged; invariants test (card count = 52 after each action) exists and passes.

---

### Step 1.5 — Powers

**Manual verify:** YES (read scenarios)

**Goal:** Ace, Jack, Queen, King exactly as RULES.md section 6.

**Build:** `PendingPower` state, commands `UsePower*` and `SkipPower`, `PowerResolver` (one class with one job), private reveal events (visible only to the acting player), public swap announcements (R-POWER-07), power expiry command, no-target auto-skip (R-POWER-08). Powers trigger from **any** normal throw including a swapped-out card (R-TURN-06).

**Rules covered:** R-POWER-01 to R-POWER-05, R-POWER-07, R-POWER-08, R-TURN-06.

**Approve only if**
- OQ-06, OQ-08, OQ-10 answers are applied.
- A power's view results are only in the private event for the acting player; the public event has no card values.
- After Ace swap and King swap both cards are face down and no knowledge flags are stored in state (memory is the player's job).

**Claude must run and log story tests (each named as a sentence):**
- Queen: throw a drawn Queen, view own slot 3, only the thrower gets the value.
- Jack: view opponent slot, only the thrower gets the value.
- Ace: view opponent slot 2, swap with own slot 4, both face down, public event says slots swapped; also: view then choose not to swap.
- King: blind swap own slot 1 with opponent slot 5, nobody sees values.
- Power from a swapped-out card: draw a 7, swap into a slot holding a Jack, the Jack goes to discard and its power triggers.
- Power from a card taken from the discard pile swap (old card is a Queen).
- Skip power; power timeout counts as skip.
- Cannot target an empty slot; cannot target self for Jack/Ace/King opponent targets; no valid opponent target → auto-skip.
- Power state blocks other actions until resolved.

**You test:** read the scenario test names and the 6 most important scenario assertions Claude lists. Confirm they match how you play. Reply with corrections as P-RULE-CHANGE if not.

**Done when:** logged; RULES Tests column updated.

---

### Step 1.6 — Stack window and penalties

**Manual verify:** YES (read scenarios)

**Goal:** the stacking system, the most delicate part. Take extra care.

**Build:** stack window state (window ID, rank, deadline), `Stack(slot, windowId)` command, `StackValidator` (one job), correct stack (card to discard, slot EMPTY, no power), wrong stack (card stays in slot, 3-second reveal event to all, penalty card appended as a new slot, or fallback points), multiple stackers, window close command, next turn only after the window closes, auto-Cambio detection hook (empty hand), stale window ignored without penalty.

**Rules covered:** R-STACK-01 to R-STACK-11, R-PEN-01 to R-PEN-04, R-POWER-06, R-POWER-09, R-TURN-07.

**Approve only if**
- OQ-03 (power first, then window), OQ-04 (fallback points), OQ-11 (multi-stack) answers are applied.
- Everything happens inside the engine in the order commands arrive; no timing logic inside.
- A returned wrong-stack card goes back to its exact original slot; penalty card gets index = highest existing index + 1.
- Stack judged against the hand state at processing time (R-STACK-09).

**Claude must run and log story tests:**
- Correct stack: throw a 4♥, another player stacks a 4♠ from slot 2; slot 2 is EMPTY, discard top is the 4♠, no power.
- King on King stack: a King is thrown, another King stacked; the stacked King triggers no power.
- Wrong stack: player stacks slot 1 (an Ace) on a 4; Ace returns to slot 1; everyone gets a reveal event of the Ace; penalty card is slot 6, face down, not revealed to the owner.
- Position test: slots 1 to 5, stack slot 3 correctly, then another wrong stack: the penalty is slot 6, not slot 3.
- Thrower stacks their own other matching card.
- Two players stack the same window; both succeed; each card leaves its own slot.
- A player stacks two matching cards in one window.
- Stale window: attempt with an old window ID has no effect and no penalty.
- Attempt on another player's slot is rejected.
- Queen story: Queen thrown, thrower uses Queen power, sees their unknown slot 4 is a Queen, stacks it in the window; no power from the stacked Queen.
- Ace story: Ace power views an opponent's Ace, swaps it in, then stacks it (R-POWER-09).
- Penalty with an empty draw pile: reshuffle supplies a card; with nothing available the fallback points are recorded (+50 per undealt card).
- Hand emptied by stacking triggers round end after window close.
- Next turn begins only after the window closes.

**Concurrency tests:** (engine level) apply two stack commands in sequence for the same slot: the second must fail cleanly. (Service-level parallel tests come in 2.3.)

**You test:** read the story test names and results; confirm each matches your game. This is the step where you are most likely to find a rule you forgot to mention. Report with P-RULE-CHANGE if needed.

**Done when:** logged; every R-STACK and R-PEN rule has at least one test in the Tests column.

---

### Step 1.7 — Cambio, scoring, multi-round game

**Manual verify:** YES (read scenarios)

**Goal:** end of round and end of game.

**Build:** `CallCambio` (only current player, only at turn start, only after min circles), automatic Cambio on empty hand, round summary (all hands revealed, totals, adjustments), caller correct/wrong evaluation (strictly lowest; tie is wrong), cumulative scores, next round (reshuffle full deck, new starter), game over after N rounds, final ranking with ties.

**Rules covered:** R-CAMBIO-01 to R-CAMBIO-07, R-SCORE-02 to R-SCORE-06, R-SETUP-05, R-SETUP-06.

**Approve only if**
- OQ-05, OQ-09, OQ-15 answers are applied.
- Penalty cards count in the total; empty slots count 0.
- Round summary contains per-player card lists, totals, adjustments and round scores (this is the only time all cards are revealed).

**Claude must run and log story tests:**
- Cambio before the minimum circles is rejected; at exactly the minimum it is allowed (test with minCircles 1 and 2).
- Non-current player cannot call; call in the middle of a turn (after drawing) is rejected.
- Caller strictly lowest: correct; others get +10; round scores right.
- Caller tied for lowest: wrong; caller +20.
- Caller not lowest: wrong; caller +20.
- Automatic Cambio when the last card is stacked away: evaluated like a call.
- Auto-Cambio tie at 0.
- Multi-round: scores accumulate over 3 rounds; game over after the configured number; lowest cumulative wins; shared win on equal.
- Fresh deck and new starter each round; slots reset to 1 to 5.
- Value sum test with every card type, including penalty cards.

**You test:** read the scenario list and results. Do the numbers match what you would score by hand? (Claude should list 3 hand-computed examples; check at least two yourself.)

**Done when:** logged; RULES Tests column updated.

---

### Step 1.8 — Player views and leak tests

**Manual verify:** YES (a short audit read)

**Goal:** prove the engine can give each player exactly what they may see.

**Build:** `PlayerView` projection (per viewer) with: version, phase, round, turn, pile counts, discard top, each player's slots as `{slot, state: FACE_DOWN|EMPTY}` only, own private reveal (value plus `expiresAt`) only when applicable, pending action, stack window info, scores. Event projection: public events with no hidden values, private events only to the entitled player.

**Rules covered:** R-SEC-01, R-SEC-02, R-SEC-04, R-PEEK-01, R-PEEK-03.

**Approve only if**
- The view type has no field that can hold a hidden card for a face-down slot (the type makes leaks impossible).
- Reveals are time limited via `expiresAt` (a clock-injected value) and the engine stops including them afterwards.

**Claude must run and log:** the **leak test**: for a game with a distinctive known deck, serialize every player's view and every event as JSON for each viewer at every step of several scripted turns; assert no hidden card code appears in any payload the viewer should not see. Cover: draw (others see only "player drew"), Queen/Jack/Ace views, wrong-stack reveal (everyone sees it, by rule), peek (own slots 1 and 2 only), round end (all cards revealed). Also test that the viewer's own face-down cards never carry values after their reveal expired.

**You test:** read the leak test's list of scenarios and the sample JSON Claude shows for player A and player B at the same moment. Confirm that B's JSON contains no value for A's hidden cards.

**Done when:** leak test passes for every scenario; logged as an AUDIT entry.

---

### Step 1.9 — Simulator and fuzz tests

**Manual verify:** YES (this is where you watch the game run)

**Goal:** (a) a readable simulator so you can see a seeded game play out, and (b) a fuzz test that hammers the engine with random legal play.

**Build:** `GameSimulator` (runnable from the command line, in test sources or a dev-only package) that plays a seeded game with random legal bots and prints a readable log (turns, powers, stacks, penalties, final scores). Flags: `--seed`, `--players`, `--rounds`. `RandomLegalBot` chooses random legal actions including deliberate wrong stacks. Fuzz test: seeds 1 to 2000, players 2 to 8, assert invariants after **every** action.

**Invariants to assert:** the total number of cards across draw pile, discard pile, hands, held drawn card is always 52; no duplicate card instances; slot indices are unique per player and never reused or renumbered; no hidden value in any viewer's JSON; the game always reaches GAME_OVER (no stuck state); scores equal the sum of card values plus adjustments. On failure the test prints the seed and the minimal command log so it can be replayed.

**Approve only if:** the simulator output is human readable (one line per action, plain words) and the fuzz test prints a failing seed on failure.

**Claude must run and log:** the fuzz test (all seeds), the simulator for 3 seeds with 2, 4 and 8 players, the full suite. Include run time.

**You test**
1. Run: `cd backend && ./mvnw -q exec:java` or the exact command Claude gives you for the simulator (Claude states it in its plan). Use seed 42, 4 players, 2 rounds.
2. Read the printed game. Confirm: dealing, a few draws, a swap, a power, a stack (correct and wrong), a penalty card, a Cambio call, scores.
3. Run again with seed 7 and 8 players.
4. Write down anything that does not match your game (REPORT template, P-REPORT).

**Done when:** you have read two simulated games and found them true to your game, or filed the differences; fuzz passes all seeds; logged.

---

### Step 1.10 — Phase 1 exit review

**Manual verify:** YES

**Do**
1. Paste P-DONE-CHECK for the whole phase.
2. Ask Claude Code: `Produce the rule coverage table: for every rule ID in RULES.md, the tests that cover it (class#method), or "later phase" with the phase, or "NOT COVERED" with reason. Update the Tests column.`
3. If the JaCoCo plugin was approved, record line coverage of `game.engine` (target 90 percent or more for lines, but the rule coverage table matters more).
4. Ask for the Phase 1 test report (TEST_LOG Template D).

**You check**
- No rule marked NOT COVERED without a reason you accept.
- You have read at least two simulated games and the story test list for 1.5, 1.6 and 1.7.
- All S1/S2 bugs closed; S3 listed.

**Exit checklist:** PLAN.md section 10, plus: simulator and fuzz test run logged; leak audit logged.
**Tag and merge:** say "merge" then "tag v0.1-engine".
**Next:** `docs/plan/PHASE_2_MULTIPLAYER.md`, step 2.1.
