@echo off
rem One command for everything: build, test, run the default experiment, make plots.
cd /d "%~dp0.."
call scripts\test.bat || exit /b 1
if not exist results mkdir results
if not exist plots mkdir plots
java -cp out\main pi.Main --csv results\results_runs.csv %*
if exist scripts\plot_results.py (python scripts\plot_results.py) else (echo NOTE: scripts\plot_results.py not found yet - skipping plots.)
