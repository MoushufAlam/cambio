# REFERENCES.md

Open-source and asset references for cards and animation. Rule: **before copying any code or asset, record its licence here, add a notice to `THIRD_PARTY_NOTICES.md`, and tell the owner.** A public repo with no licence is look-only.

We are not forking any whole game. We reuse ideas, and small pieces where the licence allows.

## Candidates

| Reference | Link | What it gives us | Licence (as known 2026-12-15) | Allowed use | Used in step | Findings (fill in at step 3.1) |
|---|---|---|---|---|---|---|
| CardMeister | https://github.com/cardmeister/cardmeister.github.io | SVG faces for 52 cards as custom elements (`<card-t rank="Queen" suit="Hearts">`) | Unlicense (public domain) per its README | Use freely; verify before use | 3.2 | Studied 2026-12-28 (commit 0ce99ba). Works in Next.js 16.5.1 in Chromium and WebKit. Recommended for faces. See "Step 3.1 findings". |
| pakastin/deck-of-cards | https://github.com/pakastin/deck-of-cards | Plain-JS shuffle, fan, flip and deal motion; live demo at pakastin.github.io/deck-of-cards | MIT for the code; LGPL if you use Chris Aguilar's vector card art | Use motion ideas and small code with the MIT notice; do NOT use the Aguilar art unless we accept LGPL | 3.1 to 3.4 | Studied (54f2c47). Live demo: https://deck.of.cards/old/ (the pakastin.github.io address is gone). Borrow motion ideas only. |
| Bisca Multiplayer | https://github.com/n-alex-goncalves/BiscaMultiplayer | React + Framer Motion card animation, multiplayer | Not checked | Look only until licence verified | 3.1 | Studied (ac43a63). Licence is MIT (LICENSE.txt). Nothing worth copying. |
| svg-cards (fork of David Bellot's) | https://github.com/violacase/svg-cards | SVG card set | LGPL-2.1 | Fallback only; LGPL conditions apply | 3.2 | Licence checked (4e35bb4): LGPL-2.1. Not needed since CardMeister works. |
| Yaniv on Board Game Arena | https://en.boardgamearena.com/gamepanel?game=yaniv | Feel and layout of a similar lowest-score game | Proprietary site | Look only, never copy | 3.1 | NOT STUDIED. |
| bga-cards docs | https://en.boardgamearena.com/doc/BgaCards | Ideas on stocks, moving, flipping, rotating | Documentation | Look only | 3.1 | NOT STUDIED (Motion covers what we need). |

## Step 3.1 findings (2026-12-28)

Studied from shallow copies in a temporary folder outside the project. Nothing was copied into Cambio.

### Licences, as read from the repositories

| Repo | Where it says so | Licence |
|---|---|---|
| CardMeister | no LICENSE file; README.md ("License: Unlicense", full text at the end) and package.json ("CC0"). README says the card drawings started from Adrian Kennard's CC0 cards | Public domain both ways |
| pakastin/deck-of-cards | file LICENSE | MIT for code; LGPL if the Aguilar card art is used |
| BiscaMultiplayer | file LICENSE.txt | MIT |
| svg-cards | file LICENSE | LGPL-2.1 |

### Where the motion lives and how it works

**deck-of-cards** (`lib/modules/shuffle.js`, `intro.js`, `fan.js`, `flip.js`, `lib/card.js`, `lib/ease.js`, `lib/queue.js`)
- Every move is one function, `animateTo(x, y, rot, delay, duration)`, on a frame loop, with a cubic ease in and out.
- **Shuffle:** each card jumps sideways by a random 20 to 60 px (200 ms), then returns to the pile (200 ms); cards start 2 ms apart, so the pile "boils".
- **Deal in:** cards drop from 250 px above while fading in (1000 ms), 10 ms apart.
- **Fan:** gather to the middle (300 ms), then spread on an arc of 260 degrees (300 ms), 10 ms apart.
- **Flip:** no real 3D turn: the face and back elements are swapped at once.
- Moves are chained in a small queue so one finishes before the next starts.

**BiscaMultiplayer** (`src/components/subcomponent/Card.js`, `Deck.js`)
- Framer Motion. A card measures where the deck or hand is (`getBoundingClientRect`) and springs in from there (bounce 0.5, about 1 s).
- Measuring during rendering is fragile; Motion's `layoutId` does the same job properly. Card backs are loaded from a third-party website, which we will not do.

**CardMeister** (`elements.cardmeister.min.js`, 27 KB)
- One custom element, `<playing-card cid="Queen-of-Hearts">`, which builds its SVG itself and shows it as an `img`. No outside requests.

### CardMeister inside Next.js (throwaway test outside the repo)

| Question | Answer |
|---|---|
| Renders in Next.js 16.5.1 with React 19.3 | Yes, 5 of 5 cards, no console errors, redraws when `cid` changes |
| Safari engine (WebKit 27.2, via Playwright) | Yes. No polyfill needed: the Safari note is only about the old `<img is=...>` form, which the library no longer creates. NOT RUN on a real iPad |
| How to load it | As a plain script from `public/` (`next/script`). It reads `document.currentScript` and `customElements`, so it must not be imported into the bundle or run on the server |
| Hidden cards (H2) | The element writes the card into the page (`cid`, `alt="queen of hearts"`). Use it only for cards the player may see. A face-down card must be our own back with no `playing-card` element at all |

Screenshot: `docs/evidence/T-0031_step-3.1_cardmeister-webkit.png`.

### What we can rebuild with Motion, and the recommendation per animation

Durations are Claude's starting proposals for `animations/timing.ts`, to be tuned by feel in 3.4.

| Animation | Recommendation | Starting duration |
|---|---|---|
| Shuffle | Copy the deck-of-cards idea (sideways "boil", then settle) with about 12 backs, not 52 | 500 ms |
| Deal | One card at a time from the deck to each slot, short arc, staggered | 250 ms per card, 80 ms apart |
| Flip | A real 3D turn (`rotateY` with hidden back faces); better than the references | 300 ms |
| Draw | `layoutId` move from the deck to a raised "holding" spot; face only for the drawer | 300 ms |
| Swap | Two moves at once: held card into the slot, old card to the discard pile | 350 ms |
| Discard / stack | Slide to the pile with a slight random tilt and a small settle | 280 ms |
| Reshuffle | Discard backs gather onto the draw pile, then the shuffle | 700 ms |

- Skip the fan: Cambio hands are face-down slots in fixed positions.
- Reduced motion: Motion's `MotionConfig reducedMotion="user"` turns off movement; `useReducedMotion` for anything hand-made.
- `layoutId` values must come from slot positions or opaque ids, never from a card's rank or suit.

## Visual references studied for the home and room pages (2026-12-16, look only)

Opened in a browser and looked at; no code, art, logo, text or layout was copied. The ideas below were taken and everything on our pages is drawn or written by us.

| Site | What we took as an idea | Licence |
|---|---|---|
| https://skribbl.io | One friendly centre panel, a big bright primary button, a patterned background, chunky playful title | Proprietary, look only |
| https://colonist.io | A large picture of the game itself on one side and a bold headline with two big buttons on the other | Proprietary, look only |
| https://playingcards.io | The room-code box close to the top so that joining takes one glance; no sign-up needed | Proprietary, look only |

Also read (general advice only): Unity's lobby sample documentation (a room code field and a clear room list), and Board Game Arena's lobby news (grouping by game; readability complaints about hard-to-see card movement, which matters for Phase 3).

## Free assets (verify licence page of each asset before use)

| Source | For | Licence | Notes |
|---|---|---|---|
| Poly Haven | Table and fabric textures | CC0 | Check each asset page |
| Kenney | Sounds and UI bits | CC0 | Check each asset page |

## Original assets we make ourselves

- The home page card fan, suit shapes, card back and the "Cambio" wordmark (drawn in code in `frontend/src/components/common`; replaced by the real card set in Phase 3)

- Card back design (original, our own)
- Table felt gradient and vignette
- Emote set (emoji; no copyrighted characters)

## What 3.1 must produce (read-only study, no code in repo)

For each reference actually studied:
1. Which files hold the shuffle, deal, flip, swap and fan logic.
2. How each animation works (CSS transforms, JS tweening, layout animation) in 3 to 5 lines.
3. What we can recreate in React with Motion, and what is not worth it.
4. Licence confirmed from the repo's LICENSE file, quoted by file name (not pasted).
5. A recommendation per animation (shuffle, deal, flip, draw, swap, discard, reshuffle).

Clone references into `/tmp/refs` (outside the project), never into the repo.

## Logo fonts (dev-only logo sheet, 2026-12-29)

Loaded through next/font from Google Fonts; no font file is in the repo.

| Font | Licence |
|---|---|
| Lilita One | SIL Open Font License 1.1 |
| Luckiest Guy | Apache License 2.0 |
| Titan One | SIL Open Font License 1.1 |
| Bungee | SIL Open Font License 1.1 |

Looked at for technique only (nothing copied): the Steam header art of Balatro, UNO, Stumble Guys, Among Us, Liar's Bar, Slay the Spire and Pummel Party.
