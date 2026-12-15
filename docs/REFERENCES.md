# REFERENCES.md

Open-source and asset references for cards and animation. Rule: **before copying any code or asset, record its licence here, add a notice to `THIRD_PARTY_NOTICES.md`, and tell the owner.** A public repo with no licence is look-only.

We are not forking any whole game. We reuse ideas, and small pieces where the licence allows.

## Candidates

| Reference | Link | What it gives us | Licence (as known 2026-12-15) | Allowed use | Used in step | Findings (fill in at step 3.1) |
|---|---|---|---|---|---|---|
| CardMeister | https://github.com/cardmeister/cardmeister.github.io | SVG faces for 52 cards as custom elements (`<card-t rank="Queen" suit="Hearts">`) | Unlicense (public domain) per its README | Use freely; verify before use | 3.2 | Custom elements need client-only rendering in Next.js and a Safari polyfill per its notes. Confirm it works, otherwise fall back. |
| pakastin/deck-of-cards | https://github.com/pakastin/deck-of-cards | Plain-JS shuffle, fan, flip and deal motion; live demo at pakastin.github.io/deck-of-cards | MIT for the code; LGPL if you use Chris Aguilar's vector card art | Use motion ideas and small code with the MIT notice; do NOT use the Aguilar art unless we accept LGPL | 3.1 to 3.4 | |
| Bisca Multiplayer | https://github.com/n-alex-goncalves/BiscaMultiplayer | React + Framer Motion card animation, multiplayer | Not checked | Look only until licence verified | 3.1 | |
| svg-cards (fork of David Bellot's) | https://github.com/violacase/svg-cards | SVG card set | LGPL-2.1 | Fallback only; LGPL conditions apply | 3.2 | |
| Yaniv on Board Game Arena | https://en.boardgamearena.com/gamepanel?game=yaniv | Feel and layout of a similar lowest-score game | Proprietary site | Look only, never copy | 3.1 | |
| bga-cards docs | https://en.boardgamearena.com/doc/BgaCards | Ideas on stocks, moving, flipping, rotating | Documentation | Look only | 3.1 | |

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
