# BUGS.md

Every bug, from first sighting to verified fix. Do not delete entries; close them.

## Severity (same as PLAN.md section 6)

- **S1 Critical:** cheating or leak, crash, corrupted game, unrecoverable room, wrong winner. Blocks everything.
- **S2 Major:** a rule is implemented wrongly, or a feature is broken with a workaround. Blocks phase exit.
- **S3 Minor:** cosmetic or awkward, game still correct.
- **S4 Trivial / idea:** goes to the parking lot in PROGRESS.

## Status flow

`OPEN` → `IN PROGRESS` → `FIXED` (fix merged, tests green) → `VERIFIED` (owner re-tested and passed, with report ID) → closed.
Other end states: `WON'T FIX` (with reason and owner agreement), `DUPLICATE` (of B-xxxx), `CANNOT REPRODUCE` (with what was tried).

## Bug index

| ID | Title | Severity | Status | Found in step | Found by | Opened | Closed |
|---|---|---|---|---|---|---|---|
| B-0001 | A power can be left waiting on a player who just left | S2 | FIXED | 1.9 | CLAUDE (fuzz) | 2026-12-15 | |
| B-0003 | With one player left between rounds, the game would deal a round for a single player | S2 | FIXED | 2.3 | CLAUDE (review) | 2026-12-15 | |
| B-0002 | Two player tokens were committed in an evidence file | S3 | FIXED | 2.1 | OWNER (GitGuardian alert) | 2026-12-15 | |

## Template (copy for each new bug)

```
### B-0000 — <short, specific title>
- Severity: S1 | S2 | S3 | S4
- Status: OPEN
- Found: <date/time>  in step <id>  by OWNER | CLAUDE | PLAYTEST  (test entry: T-0000)
- Build: commit <hash>   Environment: browser/OS, players <n>, room code, round, profile
- Rule(s) affected: R-...
- Steps to reproduce:
  1.
  2.
- Expected:
- Actual:
- Evidence: docs/evidence/<files>, event log export (seq range)
- Frequency: always | sometimes (how often) | once
- Suspected area: <package/class or frontend file>  (a guess is fine, mark it "guess")
- Root cause (after investigation):
- Fix summary (after fix):
- Regression test: <class#method or Playwright title>
- Fix commit(s):
- Verified: by OWNER on <date>, report T-0000   (required to close S1/S2)
- Notes / attempts log (keep each attempt, even failed ones):
```

## Bugs

### B-0003 — With one player left between rounds, the game would deal a round for a single player
- Severity: S2
- Status: FIXED
- Found: 2026-12-15 in step 2.3 by CLAUDE while planning how leaving works over the wire
- Rule(s) affected: R-ROOM-08
- Steps to reproduce: two players finish a round; one leaves before the next round starts.
- Expected: the game ends and the remaining player wins. Actual: the game stayed in ROUND_OVER.
- Root cause: `GameEngine.continueWithout` returned early in ROUND_OVER, and the fuzz bot never left in that phase.
- Fix summary: only GAME_OVER returns early. The fuzz bot now leaves, is timed out by the host, and returns in every phase.
- Regression test: PlayerLeftTest#r_room_08_b0003_lastButOneLeavesBetweenRounds (failed before the fix)

### B-0006 — A host who closes the tab cannot get back in, and nobody else can start
- Severity: S1 (a room can be stuck for good)
- Status: FIXED (tests green; owner to confirm by playing)
- Found: 2026-12-28 by the OWNER during the first remote game with a friend: "i am the host i locked the room, i closed the website, now game cant start, i cant enter back, no new host".
- Rule(s) affected: R-ROOM-04, R-ROOM-05, R-ROOM-10
- Two causes:
  1. The home page "Join a room" form always tried to join as a NEW player. A locked room refuses newcomers (ROOM_LOCKED) and an open one says the name is taken, so a host who typed the code on the home page was shut out of their own room. Only the invite link of the same browser worked.
  2. A host who only closes the tab never "leaves", so nobody else could become host and the game could not start.
- Regression tests: GameServiceTest-independent: RoomServiceTest#r_room_05_absentHostHandsTheRoomOver (and 5 more, all failed before the fix); forms.test.tsx "typing the code of a room I already have a seat in takes me back, even if the room is locked" and MyRooms.test.tsx (failed before); e2e/rejoin.spec.ts replays the owner's story in browsers.
- Fix summary: after the reconnect time (default 60 s) an absent host hands the role to the earliest-joined connected player (checked every 5 seconds); the old host stays in the room as a normal player. The home page lists "Your rooms" with a way back, and the join form enters a room I already have a seat in instead of joining again.
- Not fixed, by design: a player who loses the browser data (private window, another computer, cleared storage) has no way back, because guests have no accounts and a name must not be enough to take a seat. In a locked room they are shut out; the host can unlock.

### B-0008 — A visible box around the emblem, and a stuttering turn glow
- Severity: S3 (looks)
- Status: FIXED (tests green; owner to confirm)
- Found: 2026-12-28 by the OWNER looking at the table.
- Causes: (1) the table had five background layers but four sizes, so the felt colour was drawn in a box the size of the emblem; (2) the glow animated a large box-shadow, which is redrawn every frame.
- Regression tests: e2e/look.spec.ts "no box around the emblem" and "the turn glow animates only its strength" (both failed before the fix).
- Fix: the texture has its own layer behind the content, the table has three layers with three sizes; the glow is a fixed shadow whose opacity fades.

### B-0010 — The stack race test sometimes failed
- Severity: S3 (test only)
- Status: FIXED
- Found: 2026-12-29 by CLAUDE (about 1 run in 5)
- Cause: the test keeps about 100 rooms open and "fired the newest timer" to end the peek; sometimes that was another room's disconnect countdown, so the draw was rightly refused (WRONG_PHASE). The server was correct. Why one of the test's sockets dropped is not investigated.
- Fix: the test fires the 8 second peek timer. 12 of 12 runs and 2 full runs passed afterwards.

### B-0015 — Seats collide on an upright tablet with long names
- Severity: S2
- Status: FIXED
- Found: 2026-12-29 by CLAUDE (step 3.7): at 820x1180 with 4 to 8 players and 20-character names, seats overlapped and left the table.
- Root cause: names could not shrink or wrap (made worse by B-0014's no-wrap change).
- Regression test: e2e/visual.spec.ts "step 3.7 eight players with 20-character names..."
- Fix: a long name is cut short with the full name on hover. Also fixed: Make host, Remove and two fold headers were under 44 px; a three-way crowned podium showed before any round was scored; the "Debug: public events" panel is now only in developer builds.

### B-0014 — The table jumps when things appear
- Severity: S3 (looks and feel)
- Status: FIXED (tests green; owner to confirm)
- Found: 2026-12-29 by the OWNER: the table grows suddenly and cards shift when a card is drawn.
- Root cause: the Stack buttons, the ring, the drawn card, the turn buttons and penalty cards all took new room when they appeared (drawing changed the table height by 71 px).
- Regression test: e2e/steady.spec.ts "R-TURN-07 nothing on the table moves..." at 1400, 1000 and 820 px (failed before the fix)
- Fix: every one of them has its place held all the time; Stack buttons lie over the card's lower edge; the hand has a fixed width and penalty cards spill to its right.

### B-0013 — A sandbox browser test failed once in a full run
- Severity: S3 (test only, so far)
- Status: OPEN, watching
- Found: 2026-12-29 by CLAUDE (T-0056): e2e/sandbox.spec.ts "R-STACK-08 one page, chosen cards..." failed once on a toContainText wait; passed alone and in the next full run.
- Cause: not known.
- Regression test: the test itself. Not changed.

### B-0012 — Some sounds are not heard the first time
- Severity: S3 (sound only)
- Status: FIX TO BE CONFIRMED by the owner (not reproducible here)
- Found: 2026-12-29 by the OWNER: some sounds only play when the button is spammed.
- Checked: in the automated browser every move starts its sound on the first press, so the wiring is right.
- Likely cause (not proven): the output device sleeps after silence and swallows short sounds. Also possible: sounds scheduled 10 ms ahead or while the audio clock was paused.
- Regression test: none possible, the fault is in the audio hardware. e2e/sound.spec.ts still covers that moves start sounds.
- Fix: a faint inaudible noise keeps the device awake while sound is on; sounds are scheduled 60 ms ahead and only once the audio clock runs.

### B-0011 — A moving card was seen at its new place before it flew there
- Severity: S3 (looks)
- Status: FIXED (tests green; owner to confirm)
- Found: 2026-12-29 by the OWNER: drawing showed the card at its spot for a moment, then animated it in; the same for watching others.
- Root cause: the view and the events arrived as two messages, and the animation started 80 ms after the events, so the new card was painted first (about 11 frames).
- Regression test: e2e/movement.spec.ts "R-TURN-02 B-0011 a drawn card is never seen at its spot before it has flown there" (failed before with 11 frames)
- Fix: each view carries the events that led to it; they are played before the browser paints that view, the waiting card stays covered until the flying copy is removed, and the copy starts at its starting point at once. The deal uses the same path.

### B-0009 — A drawn or taken card seemed to go straight into the first slot
- Severity: S2 (looks like the game made a move for the player)
- Status: FIXED (tests green; owner to confirm)
- Found: 2026-12-28 by the OWNER taking the discard.
- Root cause: the flight's destination was "the player's hand", and the card box was measured from the first card picture inside it, which is slot 1. Also nothing on the table showed a card being held. The server and rules were right: the card was still held.
- Regression tests: plan.test.ts "R-TURN-02 B-0009 ..." and e2e/movement.spec.ts "R-TURN-04 B-0009 ..." (both failed before the fix)
- Fix: a holding spot (mine face up beside the piles, "In your hand"; others' as a back by their name); cards fly there and only move into a slot when the player picks one. Places are remembered so the move out of the spot still animates.

### B-0007 — The frontend unit tests sometimes fail to load, all files at once
- Severity: S3 (test tool only)
- Status: OPEN
- Found: by CLAUDE, several times in Phase 2 and 3 ("Vitest failed to find the current suite", or "no tests").
- What happened: every test file fails to load; a later run with no code change passes. Seen twice in a row from Git Bash on 2026-12-28 while PowerShell passed; Git Bash passed again minutes later.
- Suspected area: guess, how the working folder is spelled on Windows when the tool starts. Not proven.

### B-0005 — LobbySocketTest sometimes fails while closing its sockets
- Severity: S3 (test only, so far)
- Status: FIXED (2026-12-16, step 2.7). Root cause: the test teardown checked `isConnected()` and then called `disconnect()`; these tests make the server close the socket, and it could close between the two calls. Fix: the teardown (and PlayingClient.close) ignores MessageDeliveryException on disconnect. No assertion changed. Three full backend runs green after the fix.
- Found: 2026-12-16 by CLAUDE, one full backend run while working on D-055; seen again the same day in step 2.7
- What happened: `r_sec_03_foreignSubscriptionsAreRefused` errored in its teardown (`closeSockets`, MessageDelivery exception). The same class then passed 3 times alone and the full suite passed (315/315) with no change.
- Suspected area: guess, a race between the server closing a refused socket and the test closing it.
- Regression test: none yet.

### B-0004 — A second click on a slot becomes a wrong stack and deals penalty cards
- Severity: S2
- Status: FIXED (tests green; owner to confirm by playing)
- Found: 2026-12-16 in step 2.6 by the OWNER, playing by hand ("i was able to use the powers multiple times and i think i was getting penalty and penalty ... at the end i had like more thant 7 cards")
- Rule(s) affected: R-STACK-05, R-STACK-10
- Steps to reproduce: click one of your slots to swap a drawn card in (or to use a Queen), then click the same box again.
- Expected: the second click does nothing.
- Actual: the stack window opened on the first click and the same box had become the Stack button, so the second click was a wrong stack: the card flashed face up and a penalty card was dealt. Each further click dealt another.
- Regression test: GameTable.test.tsx "R-STACK-10 B-0004 clicking the same box again after a swap does not stack it" and "... one press per slot per window" (both failed before the fix)
- Root cause: `slotActions` mapped the slot box itself to STACK during a window. The server behaved correctly, including refusing a second use of a power.
- Fix summary: Stack is its own button under the slot; the box never stacks; one press per slot per window.

### B-0002 — Two player tokens were committed in an evidence file
- Severity: S3 (breaks H9, but the tokens were already useless)
- Status: FIXED
- Found: 2026-12-15 after step 2.1, by the OWNER through a GitGuardian alert on the GitHub repo
- What happened: Claude saved raw curl output, including the "token" values of two test players, in docs/evidence/T-0014_step-2.1_curl-session.txt and pushed it (commit 407b58d).
- Risk: none left. The tokens only worked in room MEB3N on a local test server that was stopped before the commit; rooms live in memory only, so both room and tokens are gone.
- Fix summary: the values are replaced with <redacted>. The old commit still shows them; removing it would need a history rewrite and force-push, which only the owner can decide.
- Also found while checking: the GitHub repo is PUBLIC, although the docs called it private. Claude had never checked.
- Prevention: evidence files are redacted when they are written, and the files being committed are searched for tokens before every push.

### B-0001 — A power can be left waiting on a player who just left
- Severity: S2
- Status: FIXED (tests green; the owner delegated verification to Claude, D-030, D-040)
- Found: 2026-12-15 in step 1.9 by CLAUDE (fuzz test, seed 2, 4 players, 2 rounds, step 103; test entry: T-0012)
- Build: step/1.9-simulator-fuzz   Environment: unit test
- Rule(s) affected: R-ROOM-08, R-POWER-01, R-POWER-08
- Steps to reproduce:
  1. p3 throws an Ace and uses it to look at p1's slot 7.
  2. p1 leaves the game for good (their cards go under the draw pile).
  3. p3 tries to swap with the viewed slot.
- Expected: the power ends at once because its target is gone (like R-POWER-08), and the stack window opens.
- Actual: the power stays open; the swap is refused with SLOT_EMPTY; the player has to skip or wait for the power timer.
- Evidence: `java -cp "target/classes;target/test-classes" com.cambio.game.engine.GameSimulator --seed 2 --players 4 --rounds 2`
- Frequency: always, whenever the viewed or only-possible target leaves during a power
- Suspected area: GameEngine.continueWithout (does not check a pending power after someone else leaves)
- Regression test: PlayerLeftTest#r_room_08_b0001_viewedPlayerLeavesDuringAnAce
- Root cause: `GameEngine.continueWithout` reacted to a leaving player only when it was their turn; a power waiting on someone else was not re-checked.
- Fix summary: after any player leaves, a waiting power that has lost its target (an Ace whose viewed slot is gone, or no target left) ends like R-POWER-08 and the stack window opens (`PowerResolver.stillUsable`).
- Fix commit(s): see `git log` on step/1.9-simulator-fuzz.
- Notes / attempts log: attempt 1 fixed it. Putting the bug back makes the fuzz fail on seed 2 at step 104 again (T-0012).

(Entries start here.)

### EXAMPLE — do not count. B-0000 — Wrong stack puts card into the next slot
- Severity: S2
- Status: OPEN
- Found: 2026-12-21 20:02 in step 1.6 by CLAUDE (test entry: T-0007)
- Build: commit a1b2c3d   Environment: unit test, profile test
- Rule(s) affected: R-STACK-05, R-TURN-07
- Steps to reproduce:
  1. Player A holds Ace in slot 1; a 4 is thrown.
  2. A attempts to stack slot 1.
- Expected: Ace stays in slot 1, penalty card becomes slot 6.
- Actual: Ace returned to slot 2.
- Evidence: test output in T-0007
- Frequency: always
- Suspected area: guess — hand compaction after removal
- Regression test: StackRulesTest#r_stack_05_wrongStackReturnsCardToSameSlot

### B-0016 — Turn glow stays a fixed box while penalty cards spill out

- Seen: 2026-12-30, owner, with 11 cards in one hand.
- What: the glow around the player whose turn it is stayed a fixed box while penalty cards spilled out of it.
- Fix: the glow and a solid gold plate are on the name only (D-081).
- Test: none automated for the look; e2e/look.spec.ts turn glow and own-hand-on-screen checks pass. Screenshot checked by Claude.
- Status: FIXED, owner check left.
