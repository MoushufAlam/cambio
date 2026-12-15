# Phase 3 — Looks and animation

**Goal:** it looks good, not AAA: realistic-feeling cards, a nice table, smooth shuffling, dealing, drawing, swapping and throwing. Gameplay and rules do not change in this phase.
**Entry:** Phase 2 exit (a playable, rule-correct game). **Exit:** step 3.8. **Rough effort:** 4 to 8 sessions. **Tag at exit:** `v0.3-pretty`.

**Principles**
- 2D only (D-011): SVG card faces, soft shadows, lighting, and Motion animation. No Blender or 3D for now.
- Animation never changes game state and never blocks it. The server state is the truth; the animation layer catches up and can fast-forward.
- Animations are driven by **public events** from the server, with opaque card IDs. A face-down card animates as a back. Hidden values are never needed to animate.
- Respect `prefers-reduced-motion`.
- Timing constants live in one file (`animations/timing.ts`) so the feel can be tuned in one place.
- Do not fork whole games. Reuse ideas; copy only what REFERENCES.md allows.

**Every step:** branch per step; run lint, unit tests, build and the Playwright suite from Phase 2 (the plain UI's E2E tests must keep passing, using stable test IDs on elements).

---

> **Note from 2026-12-16 (D-047):** the home page and room page already have a finished look (felt theme, fonts, avatars, decorative cards in `frontend/src/components/common`). Steps 3.2 to 3.5 should build the real cards, table and animations in that same style and replace `DecorativeCard`.

### Step 3.1 — Reference study (read only)

**Manual verify:** YES (you read and choose)

**Goal:** know exactly what the reference projects do before we write anything. **No code in the repo changes.**

**Prompt:** `Work on step 3.1 from docs/plan/PHASE_3_LOOKS.md. Use plan mode first. Tell me which repos you will clone and into which folder (outside the project) and wait for my OK before cloning. (use context7 for Motion and Next.js specifics.)`

**Approve only if:** clones go to `/tmp/refs` (or a temp folder outside the repo); only the repos in `docs/REFERENCES.md` are studied; no files are copied into the project.

**Claude must do and log:** fill the "Findings" column and the findings list in `docs/REFERENCES.md` (see its "What 3.1 must produce" section): files holding shuffle, deal, flip, swap, fan logic; how each animation works in 3 to 5 lines; what we can recreate with Motion; licence confirmed from each repo's LICENSE file; a recommendation per animation (shuffle, deal, flip, draw, swap, discard, reshuffle). Check whether CardMeister works inside Next.js (custom elements, client-only rendering, Safari polyfill) and report the answer with a small throwaway test outside the repo.

**You test**
1. Open the live demos Claude links (for example pakastin.github.io/deck-of-cards and the CardMeister demo page). Play with shuffle, fan, flip and deal.
2. Read `docs/REFERENCES.md` findings.
3. Decide: which animations you want to feel like, which card face set to use, which to skip. Tell Claude; it records the choice in DECISIONS.

**Done when:** findings written, licences confirmed, your choices recorded.

---

### Step 3.2 — Visual foundation

**Manual verify:** YES

**Build:** design tokens (colours, shadows, radii) in Tailwind config; table background (felt-like gradient and vignette; optionally a CC0 texture recorded in REFERENCES); `PlayingCard` component (face and back, sizes, subtle shadow and edge highlight, rounded corners), an **original card back design**, card faces from the chosen library (D-012; confirm in the plan) rendered client-side if needed; draw pile and discard pile visuals (stack thickness grows with count); seat layout algorithm for 2 to 8 players around an oval table (positions computed, your seat at the bottom); hand layout (slots in a row with consistent spacing; slot numbers shown subtly so absolute positions are clear); responsive from 1024 px wide up (laptops, tablets).

**Dev-only pages (not in prod):** `/dev/cards` renders all 52 faces and backs at 3 sizes; `/dev/table?players=N` renders the table with fake data for any N from 2 to 8.

**Approve only if**
- Original card back; no copyrighted artwork.
- Card face source and licence match D-012 and REFERENCES.md; notice added to THIRD_PARTY_NOTICES.md.
- Face-down cards still render no rank or suit in the DOM.

**Claude must run and log:** component and snapshot tests for `PlayingCard`; the DOM leak scan from 2.6; build; Playwright screenshots of `/dev/cards` and `/dev/table` for N = 2, 4, 8 at 1366x768, 1920x1080 and 820x1180 saved in `docs/evidence/`.

**You test**
1. `/dev/cards`: check all 52 faces are correct (suits and ranks), crisp, and the back looks good.
2. `/dev/table?players=2`, `4`, `8` at your laptop's size: no overlaps, your seat at the bottom, readable names.
3. Resize the window; test on a tablet or the browser's tablet mode.
4. Tell Claude what you want changed (colours, card size, density).

**Done when:** you are happy with the static look; logged with screenshots.

---

### Step 3.3 — Animation system

**Manual verify:** YES

**Goal:** the machinery that makes animations smooth and reliable, with no flashy effects yet.

**Build:** `animations/timing.ts` (all durations and easings), an **animation queue** that consumes public server events in order, a policy to fast-forward when the queue is long (for example after a reconnect or lag spike) and to skip entirely under reduced motion, a method for moving a card between places (shared-element or FLIP style using measured positions; Claude proposes, with Motion's layout animations as the default), an `AnimatedCard` wrapper, and a dev-only page `/dev/animations` with buttons to trigger each animation on fake data.

**Approve only if**
- Real state is rendered immediately and correctly even if animations are skipped (animations are cosmetic).
- Queue ordering and fast-forward are unit tested.
- No animation depends on a hidden card value.

**Claude must run and log:** unit tests for queue ordering, fast-forward, skip; build; Playwright test that with animations disabled (reduced motion) the final state is correct.

**You test:** open `/dev/animations`; trigger the placeholder animation repeatedly and quickly; confirm it never gets stuck or flickers; turn on reduced motion in your OS or via the browser's emulation and confirm animations are skipped.

**Done when:** logged.

---

### Step 3.4 — Core animations

**Manual verify:** YES

**Build** (each driven by public events, tuned via `timing.ts`):
1. **Shuffle** (start of a round).
2. **Deal**: cards fly one at a time from the deck to each seat's slots, staggered, for 2 to 8 players; the initial discard flips.
3. **Peek reveal**: your two cards flip face up, hold, flip back (with a clear countdown).
4. **Draw from deck**: the card moves to a hover spot near the drawer; for others it appears as a back; for the drawer it shows face up privately.
5. **Take from discard**: top discard lifts out.
6. **Swap**: the held card slides into the chosen slot while the old card slides to the discard pile.
7. **Throw (discard)**: card slides to the discard pile and lands with a small settle.

**Approve only if:** each animation can be triggered from `/dev/animations`; 8-player deal does not overlap or jank; opponents' drawn cards are shown only as backs.

**Claude must run and log:** event-to-animation mapping tests; Playwright tests that play a round and assert the final DOM state equals the server view after animations; a performance note (frames dropped while dealing 8 hands; use the browser performance tools via Playwright where practical, or state NOT RUN).

**You test**
1. In `/dev/animations` trigger each animation. Judge feel: speed, smoothness, weight.
2. Play a real 3-player game with a friend or two profiles: deal, peek, draw, swap, throw. Look for stutter, wrong card positions, anything covering buttons.
3. Report feel with the REPORT template (for example "deal is too slow", "swap should cross over"). Claude tunes `timing.ts`.

**Done when:** you approve the feel of these seven; logged.

---

### Step 3.5 — Rule animations

**Manual verify:** YES

**Build:** power effects (target highlight, eye icon for views, arrows for Ace/King swaps with the two slots visibly trading places without showing faces); stack window ring countdown; successful stack (card flies from slot to discard, slot becomes a ghost outline); **wrong stack** (card shakes, flips face up for 3 seconds for everyone, flips back, penalty card is dealt from the deck to a new slot at the end); reshuffle animation when the deck refills; empty-slot visual; Cambio call banner; round-end reveal (all hands flip face up, totals tally, scores animate); turn indicator; "left the screen" notice style (behaviour comes in 4.3); away/disconnected badge.

**Approve only if:** every animation matches the rule text exactly (for example: returned wrong-stack card goes back to its **original** slot; penalty goes to the **next** slot number; empty slots keep their position).

**Claude must run and log:** Playwright story tests with a rigged deck: Queen-shows-Queen-then-stack; wrong stack returns to slot 1 and penalty appears at slot 6; Ace swap; King swap; round end reveal and scores. Assert DOM positions of slots after each.

**You test:** play with friends or profiles, deliberately try each situation: correct stack, wrong stack, penalty, Ace/King swaps, Cambio, reshuffle (play until the deck empties). Report with the template.

**Done when:** logged with your sign-off per animation.

---

### Step 3.6 — Sound and polish (optional)

**Manual verify:** YES

**Build:** a small set of CC0 sounds (card flip, deal, shuffle, stack success, wrong stack, turn bell) with a mute toggle and volume remembered per browser; small polish items from your list (hover states, focus rings, button states, loading states, empty states, error toasts).

**Approve only if:** every sound asset's licence is recorded in REFERENCES.md and THIRD_PARTY_NOTICES.md; sound is off until the player interacts (browser autoplay rules) and can be muted in one click.

**Claude must run and log:** build; a test that the mute setting persists after a reload; a test that no sound plays before the first user interaction.

**You test:** play a round with sound on and off; judge whether sound helps or annoys.

**Done when:** you accept or decide to skip sound (record the decision).

---

### Step 3.7 — Visual QA and playtest

**Manual verify:** YES

**Checklist (Claude runs what it can, you run the rest; log every item as pass/fail)**
- [ ] 1366x768, 1536x864, 1920x1080, tablet landscape 1180x820 and portrait 820x1180: no overlaps with 2, 4, 6 and 8 players
- [ ] All text readable; contrast acceptable; no clipped names (long names of 20 characters)
- [ ] Touch targets at least 44 px on tablet; no hover-only actions
- [ ] Animation frame rate is smooth on your laptop during an 8-player deal (use browser performance tools)
- [ ] Slow network (throttle to "Slow 4G" in DevTools): state stays correct, animation queue fast-forwards, no stuck states
- [ ] Tab hidden and shown again mid-game: UI catches up
- [ ] Reduced motion works
- [ ] Face-down card DOM scan still passes
- [ ] No console errors during a full game
- [ ] A 4+ friend playtest (Template C) focused on how it looks and feels

**Done when:** all items logged; S3 visual bugs listed; S1/S2 fixed.

---

### Step 3.8 — Phase 3 exit

**Do:** P-DONE-CHECK for the phase; Phase 3 test report (Template D).

**Exit checklist:** PLAN.md section 10, plus
- [ ] Looks accepted by you on laptop and tablet
- [ ] Phase 2 E2E tests still pass
- [ ] Licences and notices complete (REFERENCES.md, THIRD_PARTY_NOTICES.md)
- [ ] Parking lot reviewed

**Tag and merge:** `v0.3-pretty`. **Next:** `docs/plan/PHASE_4_RELEASE.md`, step 4.1.
