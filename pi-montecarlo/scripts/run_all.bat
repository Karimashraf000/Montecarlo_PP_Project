@echo off
rem One command for everything: build, test, run all experiments, make plots.
rem   scripts\run_all.bat                          full run
rem   scripts\run_all.bat --points 1e5,1e6 --runs 3    quick run
cd /d "%~dp0.."
call scripts\test.bat || exit /b 1
if not exist results mkdir results
if not exist plots mkdir plots
java -cp out\main pi.Main --experiment all --csv results\results_runs.csv %* || exit /b 1
if exist scripts\plot_results.py (python scripts\plot_results.py) else (echo NOTE: scripts\plot_results.py not found yet - skipping plots.)
