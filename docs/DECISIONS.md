# DECISIONS.md

Every choice we make and why, so it is not argued twice. Newest at the bottom. Never edit an old decision; add a new one that supersedes it.

Status: ACCEPTED, PROPOSED (needs owner confirmation), SUPERSEDED by D-xxx.

| ID | Date | Decision | Why | Status |
|---|---|---|---|---|
| D-001 | 2026-12-15 | Game is Cambio as described in `RULES.md`. Points only. Lowest cumulative score wins. | Owner's friends' game | ACCEPTED |
| D-002 | 2026-12-15 | No money of any kind: no wagers, wallets, tradeable or purchasable points. | India's online gaming law (in force 1 May 2026) bans online money games, including skill games; points-only social play is a different category. Not legal advice; ask a lawyer before ever changing this. | ACCEPTED |
| D-003 | 2026-12-15 | Backend: Java 21, Spring Boot, Maven, WebSocket (STOMP). Frontend: Next.js App Router, TypeScript strict, Redux Toolkit, Motion, Tailwind. | Owner's preference (Spring Boot + Next.js/React); TypeScript catches message-shape errors early. | ACCEPTED |
| D-004 | 2026-12-15 | Server is authoritative; browsers send commands and receive per-player views. | Anti-cheat and sync; hidden cards never sent to unauthorised players. | ACCEPTED |
| D-005 | 2026-12-15 | Live game state is in memory. `RoomRepository` interface with `InMemoryRoomRepository`. No database until Phase 5. | Tiny data, constantly changing; avoids transaction and lazy-loading problems with concurrent stacking. | ACCEPTED |
| D-006 | 2026-12-15 | JPA (`JpaRepository`) is used when accounts, XP and match history arrive (Phase 5), injected directly into services. | Natural fit for users and history; no wrapper layer. | ACCEPTED |
| D-007 | 2026-12-15 | Code layout is feature-first with controller/service/repository/dto/model subfolders inside each feature; pure rules in `game/engine`. | Owner wants each layer easy to find and helper classes to keep files small. | ACCEPTED |
| D-008 | 2026-12-15 | Controllers: mapping and `ResponseEntity` only. Services: all logic, no HTTP types. Repositories: storage only. No `Service` + `ServiceImpl`. Records for DTOs. Comments on every class and non-obvious rule. | Owner's production rules, adapted for this project. | ACCEPTED |
| D-009 | 2026-12-15 | Guests first: name + room code, server issues a random token; `playerId` is separate from the connection. Accounts later replace the identity check at one entry point. | Avoids a rewrite when accounts arrive. | ACCEPTED |
| D-010 | 2026-12-15 | Target devices: laptops, tablets OK, phones blocked by a device gate. | Owner's decision; layout of 8 seats needs space. | ACCEPTED |
| D-011 | 2026-12-15 | Cards are 2D: SVG faces, shadows, lighting and Motion animations. No Blender or 3D models for now. | 3D adds effort and risk for little gain on flat cards. Revisit after Phase 4. | ACCEPTED |
| D-012 | 2026-12-15 | Reference sources: CardMeister (Unlicense) for card faces; pakastin/deck-of-cards (MIT code, LGPL for Aguilar art) for shuffle/flip motion ideas; Bisca Multiplayer for React animation ideas (licence unchecked, look only). Do not fork whole games. | Reuse motion ideas, keep one animation system. | ACCEPTED |
| D-013 | 2026-12-15 | Anti-screenshot is detect-and-hide-and-notify only (visibility, blur, fullscreen exit, PrintScreen where reported), short reveals. Photos and recording cannot be prevented. | Web pages cannot block screen capture. | ACCEPTED |
| D-014 | 2026-12-15 | One deck for up to 8 players; discard pile (minus top) reshuffles to become the draw pile. Penalty fallback points if no card is available. | Owner's play experience. | ACCEPTED |
| D-015 | 2026-12-15 | Power resolves first, then the stack window opens. | Lets "Queen shows a Queen, stack it" work. Not explicitly confirmed by owner. | PROPOSED (OQ-03) |
| D-016 | 2026-12-15 | Penalty values (+20 wrong Cambio, +10 others on correct Cambio, +50 per undealt penalty card) are host-adjustable settings with these defaults. | Owner said values can be decided later. | PROPOSED |
| D-017 | 2026-12-15 | Models: `/model opusplan` by default; `/model opus` for stubborn bugs. Claude cannot switch its own main model. No custom agents at first. | Cost and simplicity. | ACCEPTED |
| D-018 | 2026-12-15 | MCPs: Playwright and Context7 only. | Enough for UI testing and current docs. | ACCEPTED |
| D-019 | 2026-12-15 | Work in phases, each with its own plan, build, test and sign-off; every test and bug is logged in the docs. | Owner wants proper structure and traceability. | ACCEPTED |
| D-020 | 2026-12-15 | WebSocket protocol: STOMP. Token sent in the STOMP CONNECT header (not in the URL) and checked by a channel interceptor that sets the user; subscriptions to a room's topics are allowed only for its players. Commands go to `/app/...`; private views to `/user/queue/...`; public events to `/topic/room/{code}/...`. | Spring supports it well and private per-user queues are built in. | PROPOSED (confirm in plan for step 2.2) |
| D-021 | 2026-12-15 | Every view sent to a player includes a `version`; clients ignore older versions. Commands carry a `commandId` for idempotence. | Prevents out-of-order and double-click problems. | PROPOSED (confirm in step 2.3) |
| D-023 | 2026-12-15 | The GitHub repo is created only when it is truly needed; until then the repo is local only. | Owner's choice. No step before the 0.8 exit checklist needs it. Trade-off: no off-machine backup until then. (D-022 is reserved for permissions, step 0.5.) | ACCEPTED |
| D-024 | 2026-12-15 | R-PEEK-03 stays unchanged. It limits when a player may choose to look at their own cards. A wrong stack is a public event (R-STACK-05, R-PEN-03): the card returns to its slot, everyone sees it, and the player gets a hidden penalty card (R-PEN-01). No rule text change. | Owner confirmed. Claude had suggested adding R-PEN-03 to the R-PEEK-03 list; owner declined. | ACCEPTED |
| D-025 | 2026-12-15 | CLAUDE.md section 12: the MODEL line is printed only at session start and at step start and end. Elsewhere it appears only when a different model or effort level is needed, with a one-sentence reason. The "Recommended model" line in PROGRESS "Next action" stays. | Owner approved the wording; the line was noise in ordinary replies. | ACCEPTED |
| D-026 | 2026-12-15 | Risk levels low, medium, high, extreme (CLAUDE.md section 13). Low and medium: keep working without pausing. High: small verified steps, then ask before commit or push. Extreme: stop and ask. | Owner wants fewer stops; git allows rollback. H1 to H11 still apply. | ACCEPTED |
| D-027 | 2026-12-15 | No `Co-Authored-By` trailer and no Claude or AI attribution in commits, PRs or files. Commits use only the owner's git identity. | Owner saw Claude listed as a contributor on GitHub and did not want it. The first three commits had the trailer by mistake; owner is recreating the GitHub repo. | ACCEPTED |
| D-028 | 2026-12-15 | Backend uses Spring Boot 4.2.0 (latest stable on Maven Central 2026-12-15; CLAUDE.md allows "3.x or newer"), Maven wrapper, Java 21. Base `application.yml` is production-safe (health endpoint only); `dev` and `test` profiles only raise log level for now. | Checked with Context7, Spring Initializr and Maven Central. Initializr names it `4.2.0.RELEASE` but Central publishes `4.2.0`. | ACCEPTED |
| D-029 | 2026-12-15 | R-POWER-05: power time is a host setting from 5 to 30 seconds, default 12. R-SETUP-05: number of rounds has no maximum (1 or more), the host decides. The test `r_power_05_powerTimeMustBePositive` (accepted 1 second or more) was replaced by range tests, with the owner's agreement (H4). | Owner delegated the range to Claude. | ACCEPTED |
| D-030 | 2026-12-15 | The owner told Claude to do the waiting owner checks itself ("do it yourself those steps"). Claude did the checks for 0.1 to 0.4 and 1.1 to 1.5 and kept the default answers for OQ-01 to OQ-15. Tags stay [D], so they can still change at playtest. | Owner's instruction. | ACCEPTED |
| D-031 | 2026-12-15 | R-TURN-09: every turn timeout costs one penalty card. Turns skipped automatically while a player is away cost nothing, so an absent player gets at most 3 cards. The power timer (R-POWER-05) stays a plain skip. | Timeout penalty: owner. The two limits: Claude's reading, owner to confirm. | ACCEPTED |
| D-032 | 2026-12-15 | R-ROOM-08: a player who leaves for good has their cards put under the draw pile, mixed so nobody can follow a card they once saw. The rest play on; with one player left the game ends. | Cards under the draw pile: owner. Mixing, held cards and the one-player ending: Claude. | ACCEPTED |
| D-033 | 2026-12-15 | OQ-18: everyone sees which slot a power touches; only the player using the Queen, Jack or Ace sees the card. | Owner. | ACCEPTED |
| D-034 | 2026-12-15 | Owner confirmed: the away rule stays as it is (OQ-17); players who leave stay on the scoreboard marked "left" and cannot win; the host has power over the private lobby (change rules, give timeouts to absent players, R-ROOM-09). The exact host actions are proposed in OQ-19 and are built in Phase 2 with the rooms. | Private lobby among friends, so the host decides. | ACCEPTED (OQ-19 details PROPOSED) |

## Template for new decisions

```
| D-0xx | <date> | <what we decided> | <why, alternatives rejected> | ACCEPTED / PROPOSED |
```
