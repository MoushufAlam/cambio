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
| (none yet) | | | | | | | |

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
