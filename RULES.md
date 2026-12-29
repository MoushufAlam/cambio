# RULES.md — Cambio rulebook

This is the single source of truth for how the game works. Tests refer to these rule IDs.
Last updated: 2026-12-15.

**Status tags**
- **[C] Confirmed**: stated by the project owner.
- **[D] Default**: proposed by Claude to fill a gap. Adjustable. Confirm or change in step 0.7 or at playtest.
- **[O] Open**: see the Open Questions table; a default is used until answered.

The "Tests" column is filled in by Claude Code as tests are written (class#method). `—` means not yet covered.

---

## 1. The game in short

Cambio is a memory and bluffing card game. Each player holds 5 face-down cards and tries to finish a round with the lowest card total. You only know a card if you remembered it, peeked at it, or saw it through a power. Everyone can also throw matching cards onto the discard pile ("stacking") to shrink their hand, but a wrong guess costs a penalty card. A player whose turn it is may call **Cambio** to end the round. The lowest total over all rounds wins. Points only. No money.

Card values: Ace = 1, 2 to 10 = face value, Jack = Queen = King = 10.

---

## 2. Setup

| ID | Tag | Rule | Tests |
|---|---|---|---|
| R-SETUP-01 | [C] one deck, [D] no jokers | One standard 52-card deck, no jokers. | DeckFactoryTest#r_setup_01_*, GameSetupTest#r_setup_01_*, RandomPlayInvariantTest#r_setup_01_*, CambioScoringTest#r_setup_06_newRoundResetsEverything, FuzzTest#r_setup_01_* (2000 games) |
| R-SETUP-02 | [C] max 8, [D] min 2 | 2 to 8 players per room. | GameSetupTest#r_setup_02_*, RoomApiTest#r_setup_02_*, RoomServiceTest#r_setup_02_* (20 threads) |
| R-SETUP-03 | [C] | Each player is dealt 5 cards face down into slots 1 to 5. Slot numbers are fixed for the whole round. | GameSetupTest#r_setup_03_* |
| R-SETUP-04 | [D] | After dealing, the top card of the draw pile is flipped face up to start the discard pile. It triggers no power and opens no stack window. | GameSetupTest#r_setup_04_* (power/window part in 1.5, 1.6) |
| R-SETUP-05 | [C] | The host chooses the number of rounds when creating the party. The game ends after that many rounds. | GameSetupTest#r_setup_05_roundsAreKept (round counting: 1.7), CambioScoringTest#r_score_05_threeRoundsAccumulate, RoomApiTest#r_setup_05_roundsRequiredAndNotCapped, GameServiceTest#r_setup_05_*; e2e/game.spec.ts |
| R-SETUP-06 | [D] | Round 1 starts with a random player. Each later round starts with the next player clockwise from the previous round's starter. Turn order is clockwise by seat (how seats are assigned: R-SETUP-07). | GameSetupTest#r_setup_06_* (round 1 only; later rounds in 1.7), TurnFlowTest#r_setup_06_* (turn order), CambioScoringTest#r_setup_06_* (later rounds); e2e/game.spec.ts |
| R-SETUP-07 | [C] random seating wanted, [D] the three modes and the default | The host chooses how players are placed around the table: **in the order they joined**, **drawn by lot when the game starts** (the default for a new room), or **drawn again before every round**. Seat order decides who plays after whom (R-SETUP-06), so drawing the seats stops the same friends always sitting next to each other. When the seats are drawn again before a round, the player who was next in line to start (the next one clockwise from the previous starter) still starts, and the draw only changes who sits where. Players who left stay out. The host can change this setting between rounds like the other settings (R-ROOM-09), so "draw the seats for the next round" is a switch the host can turn on before pressing Next round. | SeatingTest#r_setup_07_*, GameSettingsTest#r_setup_07_*, RoomApiTest#r_setup_07_*, GameServiceTest#r_setup_07_*, FuzzTest (all three modes); frontend: forms.test.tsx, e2e/home.spec.ts |

## 3. Peek (start of round)

| ID | Tag | Rule | Tests |
|---|---|---|---|
| R-PEEK-01 | [C] | At the start of a round every player may see two of their own cards for a short window, then those cards are hidden again. | ViewLeakTest#r_sec_02_noPayloadHoldsAForbiddenCard (peek step); table UI: GameTable.test.tsx (peek), e2e/round.spec.ts |
| R-PEEK-02 | [D] | The two cards are slots 1 and 2. The window is 8 seconds (host setting 3 to 15). | GameSetupTest#r_peek_02_*, GameSettingsTest#r_peek_02_* (timing: 1.4), GameServiceTest#r_peek_02_* (timer) |
| R-PEEK-03 | [C] | A player may never look at their own cards at any other time, except through a Queen power, a drawn card they are holding, or an Ace power view. | ViewLeakTest#r_sec_02_noPayloadHoldsAForbiddenCard, r_peek_03_samplePayloadsForTheOwner |
| R-PEEK-04 | [D] | If a player leaves the screen (tab hidden, window blurred, full screen exited) during any reveal, the reveal is hidden at once and the table is told "<name> left the screen during a reveal". | GameServiceTest#r_peek_04_* (server side); browser side: 4.3; frontend e2e/guard.spec.ts |
| R-PEEK-05 | [D] | The first turn starts when every player's peek window has ended. | TurnFlowTest#r_peek_05_* |

## 4. Piles and reshuffling

| ID | Tag | Rule | Tests |
|---|---|---|---|
| R-DECK-01 | [C] | The draw pile is face down. The discard pile is face up and only its top card can be taken. Everyone can see the discard top. | GameSetupTest#r_deck_01_* (take rules: 1.4) |
| R-DECK-02 | [C] | The moment the last card leaves the draw pile, every card in the discard pile except its top card is shuffled and becomes the new draw pile, so the pile is never seen empty. If there is nothing under the top card at that moment, the refill happens as soon as a card lands there. (Owner, 2026-12-29, D-073: before this it refilled only at the next draw.) | TurnFlowTest#r_deck_02_*, StackTest#r_pen_01_*, FuzzTest, e2e/game.spec.ts |
| R-DECK-03 | [D] | If the draw pile is still empty after a reshuffle (all other cards are in hands), drawing from the deck is unavailable; the player may only take the discard top. Penalty cards fall back to R-PEN-02. | TurnFlowTest#r_deck_03_* |
| R-DECK-04 | [D] | Shuffles use a per-round seed generated from a secure random source. The seed is logged only under the `dev` profile so a bug can be replayed. | DeckShufflerTest#r_deck_04_*, EngineIsolationTest#r_deck_04_* (seed logging: later) |

## 5. Turns

| ID | Tag | Rule | Tests |
|---|---|---|---|
| R-TURN-01 | [D] | On their turn a player must either call Cambio (if allowed, R-CAMBIO-01) or take a card (R-TURN-02). | TurnFlowTest#r_turn_01_*, CambioScoringTest#r_cambio_01_* |
| R-TURN-02 | [C] | A player takes either the top card of the draw pile (only they see it) or the top card of the discard pile (everyone already sees it). A card taken from the discard pile stays visible to everyone while it is held; a drawn card does not (D-072). | TurnFlowTest#r_turn_02_*; table UI: GameTable.test.tsx, AllowedActionsTest#r_turn_02_* |
| R-TURN-03 | [C] | A card drawn from the draw pile can be swapped into any one of the player's occupied slots (the old card goes face up onto the discard pile) or thrown straight onto the discard pile. | TurnFlowTest#r_turn_03_*; table UI: slotActions.test.ts, GameTable.test.tsx |
| R-TURN-04 | [C] swap or put back | A card taken from the discard pile is either swapped into one of the player's occupied slots, known or unknown, or put back on the discard pile, which ends the turn (R-TURN-10). It cannot be thrown for its power. (Owner changed the old "cannot be put back", 2026-12-29, D-072.) | TurnFlowTest#r_turn_04_*, AllowedActionsTest#r_turn_04_*, GameTable.test.tsx, e2e/powers.spec.ts |
| R-TURN-10 | [C] | A player may skip their turn: at the start of the turn, or with a card taken from the discard pile by putting it back. It costs nothing, gives no power and opens no stack window, and it counts as a turn for the Cambio circle (R-CAMBIO-02). A card drawn from the draw pile cannot be skipped away: it is swapped in or thrown. (D-072.) | TurnFlowTest#r_turn_10_*, RandomLegalBot (fuzz), GameTable.test.tsx, e2e/powers.spec.ts |
| R-TURN-05 | [C] | A card swapped into a hand stays face down to everyone, including its owner. The owner only knows it if they remember it. | TurnFlowTest#r_turn_05_* |
| R-TURN-06 | [C] | Any card that goes onto the discard pile through a normal action (thrown drawn card, or old card replaced by a swap) triggers its power if it is an Ace, Jack, Queen or King. This is true even if it was an unknown card from a slot. Stacked cards never trigger powers (R-POWER-06). | PowerTest#r_turn_06_* (stacked cards never trigger: 1.6) |
| R-TURN-07 | [C] | Positions are absolute. Slot numbers never change. A stacked card leaves its slot empty. A penalty card gets a new slot number at the end. A returned wrong-stack card goes back to its original slot. | StackTest#r_turn_07_*, r_stack_04_*; e2e/game.spec.ts |
| R-TURN-08 | [D] | A card cannot be swapped into an empty slot. Powers can only target occupied slots. | TurnFlowTest#r_turn_08_* |
| R-TURN-09 | [C] timeout penalty, [D] rest | Turn timer 60 seconds (host setting, 0 = off). On timeout the turn is skipped and the player gets a penalty card (R-PEN-01). A card they were holding goes face up on the discard pile with no power and no stack window. Three skips in a row marks the player away (their turns are skipped automatically until they act); automatic skips cost no further penalty. Disconnecting, or choosing "Step away" (I need a break), costs no penalty; the player comes back with "I'm back" or by reconnecting (R-ROOM-04). | TurnFlowTest#r_turn_09_* (engine only; timers in 2.3), GameServiceTest#r_turn_09_* (timers, step away and back), GamePanel.test.tsx |

## 6. Powers

A power is resolved when its card is thrown by a normal action. Resolving a power is optional; the player may skip it. Any time limit expiry counts as a skip.

| ID | Tag | Rule | Tests |
|---|---|---|---|
| R-POWER-01 | [C] | **Ace (visible swap):** choose any occupied slot of an opponent and privately view it. Then choose to swap it with any one of your own occupied slots, or not. After a swap both cards are face down again; the opponent is not shown anything. | PowerTest#r_power_01_*; e2e/game.spec.ts |
| R-POWER-02 | [C] | **King (blind swap):** choose any one of your own occupied slots and any occupied slot of an opponent and swap them. Nobody sees either card. | PowerTest#r_power_02_*; table UI: slotActions.test.ts and GameTable.test.tsx (two clicks); e2e/game.spec.ts |
| R-POWER-03 | [C] | **Queen:** privately view one of your own occupied slots. | PowerTest#r_power_03_*; e2e/game.spec.ts |
| R-POWER-04 | [C] | **Jack:** privately view one occupied slot of an opponent. | PowerTest#r_power_04_*; e2e/game.spec.ts |
| R-POWER-05 | [D] | The power must be used within 12 seconds (host setting 5 to 30). Expiry counts as a skip. | PowerTest#r_power_05_*, GameSettingsTest#r_power_05_*, GameServiceTest#r_power_05_* (timer) |
| R-POWER-06 | [C] | A card thrown by stacking never triggers its power, even if it is an Ace, Jack, Queen or King. | StackTest#r_power_06_*; e2e/game.spec.ts |
| R-POWER-07 | [D] | When a swap (Ace or King) happens, everyone is told which two slots swapped places (as they would see cards move on a real table), but not what the cards are. | PowerTest#r_power_01_aceViewThenSwap, PowerTest#r_power_02_kingBlindSwap |
| R-POWER-08 | [D] | If no opponent has an occupied slot, a power that needs a target is skipped automatically. | PowerTest#r_power_08_*, PlayerLeftTest#r_room_08_b0001_* (target leaves) |
| R-POWER-09 | [C] | What a player learned through a power can be used immediately, including stacking: for example a Queen power shows an unknown card that is itself a Queen, and the player may stack it in the stack window that follows. | StackTest#r_power_09_*; e2e/game.spec.ts |
| R-POWER-10 | [C] | A card a player saw through a power (Queen, Jack, Ace) goes back to hidden as soon as the viewing time is up or the turn is over, whichever comes first. Nobody keeps seeing it indefinitely. The viewing time is 10 seconds (host setting 3 to 20). During the stack window that follows the power the card is still visible, so it can be stacked (R-POWER-09). The start-of-round peek works the same way with its own time (R-PEEK-02, default 8 s). | ViewLeakTest#r_power_10_*, r_peek_01_*; table UI: revealSweeper.test.ts (deleted from the store at expiry), GameTable.test.tsx, GameSettingsTest#r_power_10_*, GameServiceTest#r_power_10_* |

## 7. Stacking

| ID | Tag | Rule | Tests |
|---|---|---|---|
| R-STACK-01 | [C] | After a card is put on the discard pile by a normal action, a stack window opens for all players, including the player who threw it. | StackTest#r_stack_01_*, r_stack_06_throwerStacksTwoOwnCards; table UI: slotActions.test.ts, GameTable.test.tsx, AllowedActionsTest#r_stack_01_* |
| R-STACK-02 | [C] | During the window a player may try to throw one of their own cards that has the same **rank** as the card that opened the window (suit does not matter; 4 of spades matches 4 of hearts; King matches King). | StackTest#r_stack_04_*, r_stack_05_* |
| R-STACK-03 | [C] | A player can only stack their own cards. They cannot stack another player's card. | StackTest#r_stack_03_* |
| R-STACK-04 | [C] | **Correct stack:** the card goes onto the discard pile and its slot becomes empty permanently. The hand is smaller, so the total is lower. | StackTest#r_stack_04_*; e2e/game.spec.ts |
| R-STACK-05 | [C] | **Wrong stack:** the card is not thrown; it goes back to the exact same slot. It is shown to everyone (R-PEN-03) and the player gets a penalty card (R-PEN-01). | StackTest#r_stack_05_*; e2e/game.spec.ts |
| R-STACK-06 | [D] | Several players may stack in the same window. A player holding several matching cards may stack each of them, one action per card. The window does not extend. | StackTest#r_stack_06_*; e2e/game.spec.ts |
| R-STACK-07 | [D] | The window lasts 5 seconds (host setting 3 to 10), owned by the server. Each window has an ID. Attempts for a closed or older window are ignored with no penalty. | StackTest#r_stack_07_*, GameSettingsTest#r_stack_07_* (clock: 2.3), GameServiceTest#r_stack_07_* (timer, late timers) |
| R-STACK-08 | [C] stack first, then the power; a second stack time only after Queen and Ace | When a power card is thrown: **1.** a stack window opens and the power is locked; **2.** when it closes the power unlocks, if still possible, and nobody can stack while it is used; **3.** what happens next depends on whether the player saw a card that may now be theirs to stack: after a **Queen**, and after an **Ace that swapped**, a second stack window runs (R-POWER-09); after a **Jack** there is only a short **look time** (5 seconds, host setting 3 to 20; the card stays visible, nobody can stack), then the next turn; after a **King**, and after any power that was skipped, ran out or lost its target (including an Ace that was viewed and not swapped), the next turn starts at once. For a non-power card there is one window and then the next turn. (Owner, D-055, D-071.) | StackTest#r_stack_08_*, r_power_09_*, GameServiceTest#r_power_05_*, PlayerLeftTest#r_room_08_*, FuzzTest, e2e/game.spec.ts, e2e/sandbox.spec.ts, GameTable.test.tsx |
| R-STACK-09 | [D] | A stack attempt is judged against the player's hand at the moment the server processes it, in the order the server receives attempts. | StackTest#r_stack_09_*, GameOverTheWireTest#r_stack_09_stackRace; e2e/game.spec.ts |
| R-STACK-10 | [C] | A stack attempt does not need the player to "know" the card. A wrong guess is simply a wrong stack. | StackTest#r_stack_10_* |
| R-STACK-11 | [D] | If a correct stack empties a player's hand, the round ends (R-CAMBIO-06) after the window closes. | StackTest#r_stack_11_* |

## 8. Penalties

| ID | Tag | Rule | Tests |
|---|---|---|---|
| R-PEN-01 | [C] | A penalty is one extra unknown card from the top of the draw pile, added face down as a new slot at the end of the player's hand. The owner is not shown it. | StackTest#r_stack_05_*, r_pen_01_*; e2e/game.spec.ts |
| R-PEN-02 | [D] / [O] | If no card can be dealt (draw pile and reshuffle are both empty), the player instead receives **+50 round points per undealt penalty card** (host setting). | StackTest#r_pen_02_* |
| R-PEN-03 | [C] | After a wrong stack, the wrongly stacked card is revealed to all players. | StackTest#r_stack_05_*, ViewLeakTest#r_sec_02_noPayloadHoldsAForbiddenCard (wrong-stack step); e2e/game.spec.ts |
| R-PEN-04 | [D] | The reveal in R-PEN-03 is a 3-second flash (host setting 2 to 10). It is not a permanent marker; after it, the card is face down like the others and players must remember it. | ViewLeakTest#r_sec_02_noPayloadHoldsAForbiddenCard (the 3-second end is sent with the card; the browser deletes it: 2.6) |

## 9. Cambio and ending a round

| ID | Tag | Rule | Tests |
|---|---|---|---|
| R-CAMBIO-01 | [C] | Only the player whose turn it is may call Cambio, at the start of their turn instead of taking a card. | CambioScoringTest#r_cambio_01_*; table UI: AllowedActionsTest#r_cambio_01_*, e2e/round.spec.ts (whole round) |
| R-CAMBIO-02 | [C] min required, [D] value | Cambio can be called only after the minimum number of full circles. Default 1 circle (every player has had one turn). Host setting 1 or 2. | CambioScoringTest#r_cambio_02_* |
| R-CAMBIO-03 | [C] | When Cambio is called the round ends at once. Nobody gets a last turn. | CambioScoringTest#r_cambio_04_* |
| R-CAMBIO-04 | [C] | All hands are revealed and each player's total is computed. | CambioScoringTest#r_cambio_04_*; table UI: GameTable.test.tsx (round summary shows every hand); e2e/game.spec.ts |
| R-CAMBIO-05 | [C] | The caller is **correct** only if their total is strictly the lowest. If another player has an equal or lower total, the caller is **wrong** (a tie is a penalty). | CambioScoringTest#r_cambio_05_*; e2e/game.spec.ts |
| R-CAMBIO-06 | [C] | A player with no cards left ends the round automatically, as an automatic Cambio. | StackTest#r_stack_11_* (scoring: 1.7), CambioScoringTest#r_cambio_06_*; e2e/game.spec.ts |
| R-CAMBIO-07 | [D] | An automatic Cambio is judged by R-CAMBIO-05 like a normal call (total 0 is lowest unless someone else also has 0). | CambioScoringTest#r_cambio_07_*; e2e/game.spec.ts |

## 10. Scoring

| ID | Tag | Rule | Tests |
|---|---|---|---|
| R-SCORE-01 | [C] | Values: Ace 1, 2 to 10 face value, Jack/Queen/King 10. | CardValueTest#r_score_01_*, DeckFactoryTest#r_score_01_fullDeckTotal |
| R-SCORE-02 | [C] | A round total is the sum of the values of all cards still in a hand, including penalty cards. | CambioScoringTest#r_score_02_* |
| R-SCORE-03 | [D] | Wrong Cambio: the caller gets **+20** added to their round score (host setting). | CambioScoringTest#r_cambio_05_*; e2e/game.spec.ts |
| R-SCORE-04 | [D] | Correct Cambio: every **other** player gets **+10** added to their round score (host setting). | CambioScoringTest#r_cambio_05_correctCall; e2e/game.spec.ts |
| R-SCORE-05 | [D] | Round score = total + adjustments. Each round score is added to the player's cumulative score. After the last round the **lowest cumulative score wins**. Equal lowest scores share the win. | CambioScoringTest#r_score_05_*; e2e/game.spec.ts |
| R-SCORE-06 | [C] | The leaderboard shows each round's score and the cumulative score. | CambioScoringTest#r_score_06_* (leaderboard screen: 2.6) |

## 11. Rooms and players

| ID | Tag | Rule | Tests |
|---|---|---|---|
| R-ROOM-01 | [C] | A host creates a party, sets the rules (rounds and the host settings above) and shares a room code. | RoomApiTest#r_room_01_*, r_setup_05_* (REST); UI: 2.4, frontend: forms.test.tsx, e2e/home.spec.ts (create form), frontend RoomPage.test.tsx (start button, host only, two players), e2e/lobby.spec.ts (start with two works) |
| R-ROOM-02 | [D] | Room codes are 5 characters from an unambiguous alphabet (no 0/O, 1/I/L). | RoomServiceTest#r_room_02_*, RoomApiTest#r_room_02_* |
| R-ROOM-03 | [D] | A player joins with a name (1 to 20 characters) and a code. The server issues a random secret token that identifies them from then on. | RoomApiTest#r_room_03_*, RoomServiceTest#r_room_03_*, LobbySocketTest#r_room_03_*, frontend: forms.test.tsx, e2e/home.spec.ts (join form, clear error messages), frontend RoomPage.test.tsx (live joins, invite link), e2e/lobby.spec.ts (join by link, full room) |
| R-ROOM-04 | [D] | No new players after the game starts. A disconnected player can rejoin with their token and keeps their seat. **When a connection drops during a game** the table shows a countdown for that player (default 60 seconds, host setting 30 to 600, R-ROOM-09); the host can add 60 seconds for that player as often as needed. While the countdown runs the game does not move on if it is that player's turn (no turn timer, no penalty); a stack window is not paused. When the countdown ends the player is put away (no penalty, their turns are skipped) and can still come back by reconnecting; after 10 minutes away they are removed as if they left (R-ROOM-08). | RoomApiTest#r_room_04_*, LobbySocketTest#r_room_04_* (seat kept, same token reconnects); GameServiceTest#r_room_04_* (countdown, waiting, away, give time, 10-minute removal, not connected at start, leave during countdown, stack window not paused, late timer), GameOverTheWireTest#r_room_04_dropAndReturnOverTheWire; the engine side of leaving: PlayerLeftTest#r_room_08_*; frontend GamePanel.test.tsx (countdown, server clock offset, host buttons), socket.test.ts, socketMiddleware.test.ts, e2e/lobby.spec.ts (offline then online, refresh keeps seat), e2e/moderation.spec.ts (window closes mid-game, host adds time, return clears it); getting back in: the home page lists my rooms and the join form recognises my seat, also in a locked room (B-0006): MyRooms.test.tsx, forms.test.tsx, session.test.ts, e2e/rejoin.spec.ts |
| R-ROOM-05 | [D] | If the host leaves, the player who joined earliest becomes host. **The same happens when the host stays disconnected for longer than the reconnect time (R-ROOM-04; default 60 seconds, host setting): the host role passes to the player who joined earliest among those connected.** The old host keeps their seat and is a normal player if they return. Nothing changes while nobody else is connected. (Owner bug report 2026-12-28, D-057.) | RoomApiTest#r_room_05_*, LobbySocketTest#r_room_05_*, RoomServiceTest#r_room_05_* (absent host, announced, setting, never connected, only connected players); lobby UI: 2.5, frontend RoomPage.test.tsx, e2e/lobby.spec.ts (host leaves), e2e/rejoin.spec.ts (host closes the tab and stays away), e2e/game.spec.ts |
| R-ROOM-06 | [D] | A room with nobody connected for 10 minutes is deleted. | RoomServiceTest#r_room_06_* |
| R-ROOM-07 | [C] | The game is for laptops and tablets. Phone-size screens see a block screen asking them to use a laptop or tablet. | frontend: deviceGate.test.ts, DeviceGate.test.tsx, e2e/home.spec.ts ("R-ROOM-07 ...") |
| R-ROOM-08 | [C] cards under the draw pile, [D] rest | When a player leaves the game for good (or their 10 minutes in R-ROOM-04 run out), their cards go face down, mixed, under the draw pile, not on the discard pile. Turns pass over their seat and the others play on. A drawn card they were holding goes under the draw pile too; a taken discard goes back on the discard pile. If only one player is left the game ends. A player who left stays on the scoreboard marked "left", with the score they had, and cannot win; during scoring they are ignored (their returned cards do not count as a low total). | PlayerLeftTest#r_room_08_*, CambioScoringTest#r_room_08_*, PlayerLeftTest#r_room_08_b0001_*, FuzzTest, PlayerLeftTest#r_room_08_b0003_*, GameServiceTest#r_room_08_* |
| R-ROOM-09 | [C] | The host has power over the private lobby: they can change the rules (settings) and give a timeout to players who are not present. Settings change only before the game and between rounds. Mid-round the host's only power is a timeout for an absent player (put them away at once, or remove them as if they left); the host can never pause the game indefinitely (OQ-19). | RoomApiTest#r_room_09_*, GameServiceTest#r_room_09_*, TurnFlowTest#r_room_09_*, frontend RoomPage.test.tsx (host form, guest read-only, locked during a round), e2e/lobby.spec.ts (rounds change seen live); e2e/game.spec.ts |
| R-ROOM-11 | [C] | The host can hand the host role to any other player in the room, in the lobby, between rounds or in the middle of a game (two clicks on **Make host**). Everyone sees the change at once; the old host is a normal player afterwards and can be handed the role again. Together with R-ROOM-05 (host leaves or is gone for the reconnect time) the room always has a host who is there. (Owner, 2026-12-28, D-058.) | RoomApiTest#r_room_11_*, RoomServiceTest#r_room_11_*, GameServiceTest#r_room_11_*; frontend PlayersTable.test.tsx, GamePanel.test.tsx, e2e/makehost.spec.ts |
| R-ROOM-10 | [C] kick wanted, [D] lock instead of ban | The host can remove any other player (two clicks) and can lock the room so nobody new can join (and unlock it again). A removed player cannot be banned by identity, because guests have no accounts, so the lock is the reliable way to keep a stranger out. A locked room answers a newcomer with ROOM_LOCKED; players already in (also those who reconnect) are not affected. Everyone sees that the room is locked. | RoomApiTest#r_room_10_* (lock is host-only, needs the token, join refused), GameServiceTest#r_room_10_* (kick in the lobby), frontend PlayersTable.test.tsx, e2e/moderation.spec.ts |

## 12. Chat

| ID | Tag | Rule | Tests |
|---|---|---|---|
| R-CHAT-01 | [C] | Players in a room can chat with text, emojis and quick emotes. | ChatServiceTest#r_chat_01_*, ChatSocketTest#r_chat_03_*; frontend: ChatPanel.test.tsx, e2e/chat.spec.ts |
| R-CHAT-02 | [D] | Messages are at most 200 characters; at most 5 messages per 5 seconds per player. | ChatServiceTest#r_chat_02_*; frontend: ChatPanel.test.tsx, e2e/chat.spec.ts |
| R-CHAT-03 | [D] | The room keeps the last 100 messages; a rejoining player receives them. | ChatServiceTest#r_chat_03_*, ChatSocketTest#r_chat_03_*; e2e/chat.spec.ts (reload) |
| R-CHAT-04 | [D] | Messages are shown as plain text only. No HTML is ever rendered. | ChatSocketTest#r_chat_03_*, ChatServiceTest#r_chat_02_cleaning; ChatPanel.test.tsx, e2e/chat.spec.ts (attack text) |

## 13. Security and fairness

| ID | Tag | Rule | Tests |
|---|---|---|---|
| R-SEC-01 | [C] | The server holds all game state and validates every command. | ViewLeakTest#r_sec_02_* (server-built views; command checks: TurnFlowTest#r_sec_03_*) |
| R-SEC-02 | [C] | Hidden card values are sent only to the player allowed to see them, only for the reveal window, and nowhere else. Face-down cards are blank slots on the wire. | TurnFlowTest#r_sec_02_* (engine events only; wire views in 1.8), PowerTest#r_power_03_*, r_power_04_* (private view events), ViewLeakTest#r_sec_02_* (full engine-level leak test; wire/STOMP check: 2.3 and 4.4), FuzzTest (JSON leak audit after every action of 2000 games), GameOverTheWireTest#r_sec_02_* (every frame on the wire) |
| R-SEC-03 | [C] | A player can act only on their own turn (for turn actions) and only on their own cards (for stacking). Identity comes from the token on every command, never from a field the client fills in. | TurnFlowTest#r_sec_03_* (engine only; token check in 2.2), RoomApiTest#r_sec_03_* (REST); over the socket: 2.2, LobbySocketTest#r_sec_03_* (socket), GameServiceTest#r_sec_03_*, GameOverTheWireTest#r_sec_03_*, CorsTest#r_sec_03_*; frontend: api.test.ts (token only in a header), frontend socket.test.ts (token only in the CONNECT headers, closed sockets silent) |
| R-SEC-04 | [D] | Card instance IDs are random per game and reveal nothing about the card or deck order. | DeckFactoryTest#r_sec_04_* (ids only; wire check in 1.8), ViewLeakTest#r_sec_04_viewsCarryNoCardIds |
| R-SEC-05 | [D] | Dev and test endpoints (event log, ground truth, fixed seeds) do not exist in production. | DevConsoleTest#r_sec_05_*, GameFactoryTest#r_sec_05_*; full check: 4.5 |
| R-SEC-06 | [D] | We cannot prevent photos, screen recording or most screenshots. We hide reveals when the player leaves the screen, try to detect the PrintScreen key, keep reveals short, and tell the table. This is documented as a known limit. | GameServiceTest#r_peek_04_screenLeft, e2e/guard.spec.ts. Known limit: tab switch, window change, leaving full screen and (in some browsers) PrintScreen are noticed; OS screenshot tools, screen recording and cameras usually are not (not yet checked by the owner) |
| R-SEC-07 | [D] | Commands are rate limited per player and size limited. | RateLimitTest#r_sec_07_*, RoomApiTest#r_sec_07_*, ApiExceptionHandlerTest#r_sec_07_* (REST); per-player command limits and message size: 2.3, 4.1, 4.5, GameServiceTest#r_sec_07_* (commands per player) |
| R-SEC-08 | [C] | No money of any kind (CLAUDE.md H1). | NoMoneyTest#r_sec_08_* (guard on the code); reviewed again at every phase exit |

---

## 14. Open questions

Answer in step 0.7. "Accept" means the default stays. Anything unanswered keeps its default but must be settled before the step listed.

| ID | Question | Default | Needed before | Answer (owner) |
|---|---|---|---|---|
| OQ-01 | Which two slots are peeked at the start? | Slots 1 and 2, fixed | 1.3 | Default kept (owner left it to Claude, D-030) |
| OQ-02 | Flip a card to start the discard pile? | Yes, no power, no window | 1.3 | Default kept (owner left it to Claude, D-030) |
| OQ-03 | Power resolves first, then stack window (R-STACK-08)? Or stack window first? | Power first | 1.6 | Default kept (owner left it to Claude, D-030) |
| OQ-04 | No-card penalty fallback: +50 per undealt penalty card, or +50 to everyone who has had a penalty that round? | +50 per undealt card | 1.6 | Default kept (owner left it to Claude, D-030) |
| OQ-05 | Does a correct caller get a bonus (for example 0 for the round)? | No bonus; their total counts | 1.7 | Default kept (owner left it to Claude, D-030) |
| OQ-06 | Can King swap two opponents' cards with each other? | No, own card with an opponent's | 1.5 | Default kept (owner left it to Claude, D-030) |
| OQ-07 | Jokers? | None | 1.2 | Default kept (owner left it to Claude, D-030) |
| OQ-08 | Can a player skip a power? | Yes | 1.5 | Default kept (owner left it to Claude, D-030) |
| OQ-09 | Tie for lowest cumulative score at game end: shared win or tiebreak? | Shared win | 1.7 | Default kept (owner left it to Claude, D-030) |
| OQ-10 | When a swap happens, are the swapped slots announced to everyone (R-POWER-07)? | Yes | 1.5 | Default kept (owner left it to Claude, D-030) |
| OQ-11 | Stack window length and can one player stack several cards in one window? | 5 s, yes | 1.6 | Default kept (owner left it to Claude, D-030) |
| OQ-12 | Turn timer and away rule (R-TURN-09)? | 60 s, 3 skips = away | 2.3 | Default kept (owner left it to Claude, D-030) |
| OQ-13 | Minimum players? | 2 | 1.3 | Default kept (owner left it to Claude, D-030) |
| OQ-14 | Can a player who took the discard top put it back? | No | 1.4 | Default kept (owner left it to Claude, D-030) |
| OQ-15 | Cambio only at the start of a turn (before taking a card)? | Yes | 1.7 | Default kept (owner left it to Claude, D-030) |
| OQ-16 | The turn timer runs out while a player holds a card they took. What happens to it? | A drawn card goes face up on the discard pile with no power; a taken discard goes back on the discard pile; the turn is skipped | 2.3 | The player gets a penalty card for the timeout (owner, 2026-12-15); what happens to the held card stays as the default |
| OQ-18 | When someone looks at a card with a power (Queen, Jack, Ace), does the table see who looked at which slot (never the card)? | Yes, like at a real table; swaps are always announced (R-POWER-07) | 1.5 | Yes: everyone sees which slot is touched, only the power user sees the card (owner, 2026-12-15) |
| OQ-19 | What exactly can the host do? Claude's proposal: change settings while the game has not started and between rounds (never in the middle of a round); put an absent player "away" at once (their turns are skipped automatically, like after 3 timeouts); remove an absent player (same as that player leaving, R-ROOM-08). | As proposed | 2.1 | Yes (owner, 2026-12-15): mid-round the host's only power is to time out an absent player, never to pause the game indefinitely; settings change only between rounds |
| OQ-20 | Cambio is judged on card totals only (R-CAMBIO-05); penalty points for undealt penalty cards (R-PEN-02) and the +20/+10 adjustments are not part of that comparison, only of the round score. Right? | As built | 1.7 | Yes (owner, 2026-12-15): correct call gives everyone else +10, wrong call gives the caller +20 |
| OQ-21 | How long does a card stay visible after a power view (Queen, Jack, Ace)? | 10 seconds | 1.8 | Hidden when the time is up or the turn is over, whichever first (owner, 2026-12-15). Length is 10 seconds (owner, 2026-12-15) |
| OQ-17 | How does an away player (3 skipped turns, R-TURN-09) come back? | Any action by them clears away (in the app: a "I'm back" button or any move), the engine has `playerReturned` | 2.3 | Fine as proposed (owner, 2026-12-15) |

---

## 15. Rules change log

| Date | Rule | Change | Reason | Decision ID |
|---|---|---|---|---|
| 2026-12-15 | all | Initial rulebook written from owner's description | — | D-001 |
| 2026-12-15 | R-POWER-05 | Host setting range 5 to 30 seconds (default stays 12). Number of rounds (R-SETUP-05) has no maximum: the host decides. | Owner asked Claude to choose a realistic power time and said rounds are the host's choice | D-029 |
| 2026-12-15 | R-TURN-09 | A turn timeout also costs a penalty card | Owner | D-031 |
| 2026-12-15 | R-ROOM-08 | New rule: a leaving player's cards go under the draw pile | Owner | D-032 |
| 2026-12-15 | R-ROOM-09 | New rule: the host can change rules and give timeouts to absent players (details open, OQ-19) | Owner | D-034 |
| 2026-12-16 | R-SETUP-07 | New rule: seats can be drawn by lot (at the start or every round); the host chooses | Owner: "can we randomize it, or give an option to randomize seating for next round" | D-048 |
| 2026-12-15 | R-POWER-10 | New rule: a power view is hidden when its time is up or the turn is over, whichever is first | Owner | D-038 |
| 2026-12-29 | R-POWER-10, R-STACK-08, R-PEN-04 | The card viewing time (10 s), the look time after a Jack (5 s, before it followed the stack window) and the wrong-stack flash (3 s) are now host settings | Owner: the host decides the time for each, with a default | D-076 |
