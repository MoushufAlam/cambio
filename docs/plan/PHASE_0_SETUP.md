# Phase 0 — Setup

**Goal:** tools installed, repo created with the docs in place, Claude Code configured, rules signed off.
**Entry:** nothing. **Exit:** step 0.8 checklist. **Rough effort:** 1 to 2 evenings.
**Who does the work:** mostly you. Claude Code only starts at step 0.3.

Each step below says: what to do, how to check it worked, and what to log. Where a command may differ on your system (Windows vs Mac vs Linux), the step says so. If a command fails, copy the full error to Claude Code (from step 0.3 on) and ask it to help; do not guess.

---

### Step 0.1 — Install and check tools (you, no Claude)

**Manual verify:** YES (you run the checks)

**Do**
1. **Java 21 (LTS).** Install a JDK such as Eclipse Temurin from adoptium.net. Check: `java -version` shows 21.
2. **Node.js (current LTS)** from nodejs.org. Check: `node -v` and `npm -v` print versions.
3. **Git.** Check: `git --version`. Set your identity once: `git config --global user.name "Your Name"` and `git config --global user.email "you@example.com"`.
4. **GitHub account.** Optional: install the `gh` CLI and run `gh auth login`.
5. **Claude Code.** Install it following the official quickstart at code.claude.com (search "Claude Code quickstart" if the page moved). Check: `claude --version`.
6. **An editor** you will read code in: IntelliJ IDEA Community (best for Java) or VS Code.
7. **Chrome** (latest), and create a second Chrome profile for "player 2" testing.

**Done when:** all of `java -version`, `node -v`, `npm -v`, `git --version`, `claude --version` print versions.

**Log:** write the versions into the "Environment" table in `docs/PROGRESS.md` (you can do this in step 0.3 by asking Claude Code to fill it from your pasted output).

**If it fails:** Java shows an older version → another JDK is first on your PATH; set `JAVA_HOME` to the 21 install. `claude` not found → reopen the terminal after install.

---

### Step 0.2 — Create the repo and place the files (you)

**Manual verify:** YES

**Do**
1. Create the project folder and initialise git:
   ```
   mkdir cambio
   cd cambio
   git init -b main
   ```
2. Unzip the docs bundle into this folder so you have `CLAUDE.md`, `RULES.md`, `PLAN.md` and a `docs/` folder at the top level (not nested in another folder).
3. Check `docs/evidence/.gitkeep` exists (keeps the empty folder in git).
4. Create a minimal `.gitignore` so junk never gets committed:
   ```
   node_modules/
   .next/
   target/
   .env
   .env.*
   *.log
   .idea/
   .vscode/
   .DS_Store
   playwright-report/
   test-results/
   ```
5. Commit: `git add .` then `git commit -m "docs: project plan, rules and logs"`.
6. On GitHub create a new **private** empty repo named `cambio` (no README, no licence). Then follow GitHub's "push an existing repository" commands (`git remote add origin ...`, `git push -u origin main`).

**Done when:** the GitHub repo page shows CLAUDE.md, RULES.md, PLAN.md and docs/.

**If it fails:** push rejected → the GitHub repo was created with a README; either delete it and recreate it empty, or ask Claude Code to help merge. Authentication errors → use `gh auth login` or a personal access token.

---

### Step 0.3 — Start Claude Code and set the model (you, with Claude)

**Manual verify:** YES

**Do**
1. In the repo folder run `claude`.
2. Type `/model` and choose or type `opusplan`. Check `/model` again to confirm.
3. Ask: `List the files in this repository and tell me what each top-level file is for.`
4. Paste the output of your version checks from step 0.1 and say: `Fill in the Environment table in docs/PROGRESS.md from this.`

**Done when:** Claude lists CLAUDE.md, RULES.md, PLAN.md, docs/ correctly, and the Environment table is filled.

**Log:** PROGRESS step table: 0.3 DONE, verified by Owner.

**If it fails:** Claude does not see the files → you started it in the wrong folder; `cd` into `cambio` and restart.

---

### Step 0.4 — Add the MCPs (you, with Claude)

**Manual verify:** YES

**Do**
1. Exit Claude Code (`/exit`) and in your normal terminal add the two MCP servers. These are the commonly documented commands; if either fails, check the project's README for the current command:
   ```
   claude mcp add playwright -- npx @playwright/mcp@latest
   claude mcp add context7 -- npx -y @upstash/context7-mcp
   ```
2. Check: `claude mcp list` shows both.
3. Start `claude` again. Test Playwright: `Use Playwright to open https://example.com and tell me the page title.` (Expect "Example Domain". It may ask to install a browser; allow it.)
4. Test Context7: `Use context7 to tell me how to configure STOMP over WebSocket in the latest Spring Boot.` (Expect an answer that cites current docs.)

**Done when:** both tests produce correct answers.

**Log:** TEST_LOG manual entry T-0001 (Template B) with the results; DECISIONS D-018 already covers the choice.

**If it fails:** `npx` not found → Node is not on PATH. Playwright browser missing → run `npx playwright install chromium`. Context7 tool not used → say "use context7" explicitly in the prompt.

---

### Step 0.5 — Permissions (you, with Claude)

**Manual verify:** YES

**Why:** otherwise Claude Code asks permission for every command, which defeats working while you are away from the keyboard.

**Do**
1. Ask Claude Code: `Propose a permissions configuration for this project. Allow: reading files in the repo, editing files in the repo, running ./mvnw, npm run/test/install, npx playwright, git status/diff/log/add/commit/checkout/branch. Deny: git push --force, rm -rf, reading or writing outside the repo, reading .env files. Show me the exact settings and how to apply them, and wait for my approval.`
2. Read what it proposes. Approve only if there is **no** blanket "allow everything" and the deny list is present.
3. Apply it as Claude Code instructs (via `/permissions` or the project settings file).

**Done when:** a harmless command like `git status` runs without a prompt, and a denied command (ask Claude to run `git push --force --dry-run`) is refused.

**Log:** DECISIONS entry D-022 with the final allow and deny lists.

---

### Step 0.6 — Orientation check (you, with Claude)

**Manual verify:** YES

This step proves Claude Code understood the project before any code exists.

**Prompt**
```
Paste P-START from PLAN.md, then additionally: in your own words, explain Cambio in at most 15 lines (setup, a turn, powers, stacking, penalties, Cambio call, scoring). Then list any contradictions, gaps or ambiguities you noticed across CLAUDE.md, RULES.md and PLAN.md. Then list the phases in one line each.
```

**You check**
- Does its explanation match how you play? Pay attention to: absolute slot positions, powers triggering on any normal throw, stacking giving no power, wrong stack returning the card to its slot, tie = penalty, only the current player can call Cambio.
- Did it flag the same open questions you expected?

**Done when:** you are satisfied it understands, or you have corrected it and it restated correctly.

**Log:** PROGRESS "Last session summary"; any misunderstanding becomes a fix to the docs, logged in DECISIONS.

---

### Step 0.7 — Rules sign-off (you, with Claude)

**Manual verify:** YES

**Do**
1. Open `RULES.md` section 14 (Open questions OQ-01 to OQ-15). In the "Answer" column write `Accept` or your changed answer. It is fine to accept defaults and revisit at playtest.
2. Also scan every row tagged **[D]** in the tables. Change any you disagree with.
3. Tell Claude Code: `Update RULES.md from my answers: change [D] to [C] where I accepted or changed it, update rule text where I changed it, fill the rules change log, and add DECISIONS entries. Show me the diff before committing.`

**Done when:** every OQ has an answer (or an explicit "decide before step X"), and the diff matches what you meant.

**Log:** DECISIONS; RULES change log; commit `docs: rules signed off`.

---

### Step 0.8 — Phase 0 exit (you, with Claude)

**Do:** paste P-DONE-CHECK for Phase 0, then P-END. Create the first session-history row in PROGRESS.

**Exit checklist**
- [ ] 0.1 to 0.7 DONE with evidence in TEST_LOG / PROGRESS
- [ ] `claude mcp list` shows playwright and context7
- [ ] Permissions applied and tested
- [ ] RULES.md signed off, all OQs answered or deferred with a "before step X" note
- [ ] Repo pushed to GitHub, working tree clean
- [ ] PROGRESS "Current position" points to step 1.1

**Next:** `docs/plan/PHASE_1_RULES_ENGINE.md`, step 1.1.
