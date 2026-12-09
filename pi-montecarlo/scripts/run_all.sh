#!/usr/bin/env bash
# One command for everything: build -> test -> run all experiments -> make plots.
#   ./scripts/run_all.sh                      full run (N up to 1e8, takes a while)
#   ./scripts/run_all.sh --points 1e5,1e6 --runs 3    quick run (extra options override the defaults)
set -euo pipefail
cd "$(dirname "$0")/.."

bash ./scripts/test.sh
mkdir -p results plots
java -cp out/main pi.Main --experiment all --csv results/results_runs.csv "$@"

if [ -f scripts/plot_results.py ]; then
  (python3 scripts/plot_results.py || python scripts/plot_results.py)
else
  echo "NOTE: scripts/plot_results.py not found yet (Member 5) - skipping plots."
fi
