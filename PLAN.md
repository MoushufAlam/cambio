# PLAN.md — Master plan for Cambio

Written 2026-12-15. This is the map. The detailed steps live in `docs/plan/`. If you are Claude Code reading this at the start of a session: read CLAUDE.md first, then docs/PROGRESS.md, then only the current phase file.

---

## 1. The big picture

| Phase | File | Outcome | Rough effort (solo, evenings) |
|---|---|---|---|
| 0 Setup | `docs/plan/PHASE_0_SETUP.md` | Tools installed, repo ready, Claude Code configured, rules signed off | 1 to 2 evenings |
| 1 Rules engine | `docs/plan/PHASE_1_RULES_ENGINE.md` | The whole game in plain Java with tests, no web | 3 to 6 sessions |
| 2 Multiplayer (ugly UI) | `docs/plan/PHASE_2_MULTIPLAYER.md` | You and friends finish a full game in browsers | 5 to 10 sessions |
| 3 Looks and animation | `docs/plan/PHASE_3_LOOKS.md` | Realistic cards, table, dealing, shuffling, swapping | 4 to 8 sessions |
| 4 Chat, reconnect, anti-peek, release | `docs/plan/PHASE_4_RELEASE.md` | Chat, rejoin, leak audit, hardening, deployment | 5 to 10 sessions |
| 5 Accounts (later) | `docs/plan/PHASE_5_ACCOUNTS.md` | Login, profile, XP, avatars, database | Planned separately |

These effort numbers are rough guesses, not promises. Phases 2 and 3 take longest because they depend on playtesting and feel.

**Order matters.** Rules first, because everything stands on them. Do not start a phase before the previous phase's exit checklist is passed.

---

## 2. The step loop (every step in every phase uses this)

You are the tester and the decision maker. Claude Code is the builder and the record keeper.

| Stage | Who | What |
|---|---|---|
| A. Start | You | Open a terminal in the repo, run `claude`, check `/model` shows opusplan, paste **P-START**. |
| B. Plan | Claude | Paste **P-STEP** with the step ID. Claude works in plan mode and proposes a plan for that step only. (Shift+Tab cycles modes until plan mode shows, or start with `claude --permission-mode plan`.) |
| C. Review | You | Read the plan against the step's "Approve only if" list. If anything is missing or wrong, reply with corrections instead of approving. |
| D. Build | Claude | After you approve, Claude builds the step on branch `step/<id>-<slug>`. |
| E. Claude tests | Claude | Claude runs everything in "Claude must run and log", fixes failures, and logs real output in TEST_LOG. |
| F. You test | You | Do the numbered "You test" list exactly. Write the result using the **REPORT template** (section 4) and paste it to Claude. |
| G. Log and fix | Claude | Claude logs your report in TEST_LOG, creates a BUGS entry for every problem, writes a failing regression test, fixes, re-runs, asks you to re-test. |
| H. Done check | Both | Claude lists each "Done when" item with evidence. You agree or push back. |
| I. Commit | You | Say "commit this step". Claude commits. You say "merge" when happy. |
| J. End | You | Paste **P-END**. Then `/clear` before the next step. |

If your terminal closes or the laptop sleeps, nothing is lost: all state is in the files. Just start again at stage A.

---

## 3. Prompts you reuse (copy and paste)

**P-START** (beginning of every session)
```
Follow the Session start procedure in CLAUDE.md. Read CLAUDE.md, RULES.md, docs/PROGRESS.md and the current phase file. Then reply in at most 8 lines: current step, what is done, what you propose now, what I will need to test, and any contradictions or blockers.
```

**P-STEP** (start a step)
```
Work on step <ID> from the current phase file. Use plan mode. Show me the plan, the files you will create or change, the tests you will write (named after rule IDs), and how you will verify. Check it against the step's "Approve only if" list. Do not write code until I approve.
```

**P-BUILD-NOTE** (optional, when approving)
```
Approved. Build it on a branch named step/<id>-<slug>. Run everything in "Claude must run and log", log real results in docs/TEST_LOG.md, and tell me exactly how to test it using the step's "You test" list.
```

**P-REPORT** (after you test; paste the filled REPORT template under this)
```
Here is my test report for step <ID>. Log it in docs/TEST_LOG.md as a manual test. For every problem create a docs/BUGS.md entry (severity per PLAN.md section 6). For each bug write a failing regression test first, then fix it, re-run the suite, and tell me what to re-test. Do not mark the step done yet.
```

**P-BUG** (a bug you found outside a formal step)
```
Bug: <one line>. Create a docs/BUGS.md entry from the template. First reproduce it with a failing automated test (or tell me why you cannot). Then fix it, re-run the full suite, log the results, and tell me exactly what to re-test.
```

**P-RULE-CHANGE** (when playtesting shows a rule should change)
```
Rule change request: <rule ID or description>. Do not change code yet. Show me: the current rule text, the proposed text, which tests and code are affected, and any conflict with other rules. After I approve, update RULES.md, DECISIONS.md and the affected tests in the same commit.
```

**P-DONE-CHECK**
```
Run the Done-when check for step <ID>. List each item with the evidence (test names, log entries, my report ID). Say what is still missing. Do not mark done unless every item has evidence.
```

**P-END** (end of session)
```
End session. Follow the Session end procedure in CLAUDE.md: update PROGRESS.md, TEST_LOG.md, BUGS.md, DECISIONS.md and the Tests column in RULES.md. Give me the exact next prompt to paste.
```

**P-STUCK** (after three failed fix attempts; see Stop rules)
```
Stop trying to fix <bug ID>. Write down in docs/BUGS.md: everything you tried, what each attempt showed, your best two hypotheses, and the smallest failing test. Then list what you would need from me or from a different model to continue.
```

---

## 4. Report templates (what you send back, and where evidence goes)

### 4.1 REPORT template (you fill this in after testing)

```
REPORT — step <ID>
Tester: me        Date/time:           Commit (git rev-parse --short HEAD):
Browser/OS:                            Players: <n>       Room code:
Result: PASS | FAIL | PARTIAL

What I did (in order):
1.
2.

What I saw:

What I expected (rule ID if I know it):

Evidence (file names in docs/evidence/, copied console text, exported event log):

Anything else (looks, speed, confusing parts, ideas):
```

Rules for good reports:
- One problem per report when possible; list several if they came from one run.
- Say what you expected, not just what broke.
- For multiplayer bugs, say who did what and in which order. Include the room code and the round.
- Save screenshots in `docs/evidence/` as `T-<test id>_B-<bug id>_short-name.png`. If you do not have the IDs yet, name it `step-<ID>_short-name.png` and Claude renames it.
- If the dev event log exists (from step 2.3 on), export it: `GET /dev/rooms/<code>/events` and save as `docs/evidence/...json`.

### 4.2 What Claude must do with each report

1. Log it in `docs/TEST_LOG.md` as a new T-number (who tested, what, expected, actual, result, evidence).
2. For each problem, create a BUGS entry with severity, suspected area, and link to the test entry.
3. Write a failing automated regression test first.
4. Fix, run the full suite, log the automated run.
5. Tell you exactly what to re-test and the expected result.
6. After you re-test and it passes, mark the bug VERIFIED with your report ID.

### 4.3 What gets recorded (so a production team could pick this up)

| Log | Records |
|---|---|
| TEST_LOG | Every run: who, when, commit, environment, what, expected, actual, result, evidence, linked bugs |
| BUGS | Every bug: severity, status, steps to reproduce, expected, actual, suspected code area, fix summary, regression test, who verified |
| DECISIONS | Every choice and its reason, so it is not re-argued |
| PROGRESS | Current position, status of every step, next action, blockers, parking lot, session history |
| RULES | Rule text, tag, tests covering it |

---

## 5. Stop rules and model switching

**Stop rules**
- Same bug, three failed fix attempts: stop. Paste **P-STUCK**. Start a fresh session (`/clear`), switch to `/model opus` for that bug alone, and re-read the BUGS entry.
- Claude proposes changing a test to pass it: stop. That needs your decision (H4).
- Claude wants a dependency or architecture change not in the plan: it must ask first (H10).
- A rule feels wrong while playing: do not patch around it. Use **P-RULE-CHANGE**.
- A step is much bigger than described: ask Claude to split it into sub-steps (1.5a, 1.5b) and add them to PROGRESS.
- Anything about money, real prizes, or points that can be traded: stop (H1).

**Models (you switch; Claude cannot switch itself)**

| Situation | Command |
|---|---|
| Default for everything | `/model opusplan` (plans with Opus, builds with Sonnet) |
| Stubborn bug, race condition, protocol design | `/model opus`, then back to opusplan |
| Bulk mechanical work, many small tests, renames | `/model sonnet` |
| Very large ambiguous task after Opus has struggled (optional, costs more) | `/model fable` |
| Context getting long and slow | `/compact` |
| New step | `/clear` (state is in files, nothing is lost) |

---

## 6. Bug severity

| Severity | Meaning | Examples | Rule |
|---|---|---|---|
| S1 Critical | Cheating or leak, crash, corrupted game, unrecoverable room, wrong winner | Opponent's card visible in network frames; stack lets two players overwrite each other | Fix before anything else; blocks phase exit |
| S2 Major | A rule is implemented wrongly, or a feature is broken with a workaround | Wrong stack returns card to the wrong slot; desync fixed only by refresh | Blocks phase exit |
| S3 Minor | Cosmetic or awkward but game is correct | Misaligned card at 1366 px wide; animation stutters | Fix when convenient; list at phase exit |
| S4 Trivial / idea | Nice to have | Better emote icon | Goes to the parking lot |

---

## 7. Git workflow

- `main` always passes tests.
- Branch per step: `step/1.4-turn-flow`.
- Commit when you say "commit this step". Conventional messages (`feat`, `test`, `fix`, `docs`).
- Merge to `main` when you say "merge". Tag at phase end: `v0.1-engine`, `v0.2-playable`, `v0.3-pretty`, `v0.4-release-candidate`.
- Never force-push. Never commit secrets.

---

## 8. Tooling cheat sheet

| Need | Command or tool |
|---|---|
| Run backend tests | `cd backend && ./mvnw test` (Windows: `mvnw.cmd test`) |
| Run backend | `cd backend && ./mvnw spring-boot:run` (default port 8080) |
| Backend health | open `http://localhost:8080/actuator/health` |
| Run frontend | `cd frontend && npm run dev` (default port 3000) |
| Frontend unit tests | `cd frontend && npm test` |
| E2E tests | `cd frontend && npx playwright test` |
| Second player on your own laptop | A different browser profile or an incognito window (sessions are per browser profile) |
| Look up library docs | Say "use context7" in the prompt |
| Check current commit | `git rev-parse --short HEAD` |

---

## 9. Definition of done

See CLAUDE.md section 11. In short: Done-when items met with evidence, real test output logged, your manual result logged, no open S1/S2 for the step, docs updated, committed on your word.

---

## 10. Phase exit checklist (used at the end of every phase)

- [ ] Every step in the phase is DONE in PROGRESS.
- [ ] Full automated suite is green; the run is logged with commit hash.
- [ ] Every rule touched by the phase has tests listed in RULES.md, or a note why not.
- [ ] No open S1 or S2 bugs. S3 bugs listed in the phase report.
- [ ] Phase test report written in TEST_LOG (what was tested, by whom, results, known gaps).
- [ ] DECISIONS updated; open questions resolved or consciously deferred.
- [ ] PROGRESS updated with the next phase's first action.
- [ ] Tag created and merged to `main`.
