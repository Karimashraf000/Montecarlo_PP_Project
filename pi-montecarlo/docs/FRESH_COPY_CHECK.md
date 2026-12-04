# Fresh-copy check (M1 runs it before submission; M6 repeats it on a different computer)

1. Unzip the final project ZIP into a **new, empty folder** (nothing copied from a working folder, no `out/` folder).
2. `java -version` and `javac -version` show 17 or newer.
3. `scripts/test.sh` (Windows: `scripts\test.bat`) -> **all tests pass**.
4. `scripts/run.sh --help` (Windows: `scripts\run.bat --help`) starts and prints help / runs.
5. `scripts/run_all.sh` (Windows: `scripts\run_all.bat`) creates `results/*.csv` and `plots/*.png` without manual steps.
6. Output files open correctly (CSV in Excel/Python, PNGs readable).

| Check | Machine / OS | Date | Result | Signed |
|-------|--------------|------|--------|--------|
| M1 fresh-copy check | | | | |
| M6 fresh-copy check (other computer) | | | | |

Any failure goes back to the owner of that file; repeat the whole check after the fix.
