# Working with ZIP files instead of Git

Everybody works inside **the same project folder** (never start a separate project). The danger without Git is two
people editing the same file and overwriting each other, so we follow five rules.

## The five rules
1. **One owner per file.** Only edit files you own (`python scripts/team.py owners` lists them). If you need a change
   in someone else's file, message the owner.
2. **Send only your own changed files**, as `Mx_vN.zip` (for example `M3_v2.zip`), with the same folder paths as in the project.
3. **M1 is the integrator.** M1 merges every ZIP into the master folder, runs the tests, and sends the whole project back
   as `master_vN.zip`. Nobody else merges.
4. **Start every work session from the newest master ZIP.** Never keep working on an old copy.
5. **Every ZIP comes with one changelog line** ("M3 v2: added exception handling and shutdown in finally").

## Step by step

**Everyone (sending your work)**
1. Unzip the newest `master_vN.zip` into a fresh folder and work there.
2. Before sending: `scripts/test.sh` (Windows: `scripts\test.bat`) must still compile and pass the tests that are already
   working.
3. Run `python scripts/team.py pack M3 v2` (use your own member number and the next version number). It creates
   `outbox/M3_v2.zip` containing only your changed files and warns you if you changed somebody else's file.
   *No Python?* Zip your own files by hand, keeping the folder paths (for example `src/main/java/pi/ParallelPiEstimator.java`).
4. Send the ZIP and your changelog line to M1.

**M1 (merging)**
1. `python scripts/team.py merge M3_v2.zip M3` - refuses files the member does not own, saves the old versions in
   `_merge_backup/`, then copies the files in.
2. `scripts/test.sh` - if something breaks, tell the owner; do not fix other people's files.
3. Add the changelog line to `CHANGELOG.md`, update `VERSION.txt`, run `python scripts/team.py manifest`.
4. Zip the project **without** `out/`, `outbox/`, `_merge_backup/` and send it as `master_vN.zip`.

## Review pairs (everyone must be able to explain someone else's code for the oral exam)

| Author | Reviewer | Checks |
|--------|----------|--------|
| M1 - structure, config | M3 | validation, immutability, interface fits both estimators |
| M2 - sequential, tests | M4 | long arithmetic, same sampling rule as parallel, meaningful tests |
| M3 - parallel estimator | M1 + M6 | design / clean code (M1, EARLY - as soon as the first draft compiles); edge cases and exceptions (M6) |
| M4 - runner, data | M2 | warm-up and repeats correct, statistics formulas, CSV content |
| M5 - report, plots | M3 + M6 | technical accuracy (M3); clarity and length (M6) |
| M6 - slides, QA | M5 | slides match report and data |

Reviewers write their remarks in the group chat and the author fixes them in the next ZIP.
