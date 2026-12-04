#!/usr/bin/env bash
# One command for everything: build -> test -> run the default experiment -> make plots.
#   ./scripts/run_all.sh
# Wiring by Member 1; Member 4 fills in the experiment options, Member 5 provides scripts/plot_results.py.
set -euo pipefail
cd "$(dirname "$0")/.."

bash ./scripts/test.sh
mkdir -p results plots
java -cp out/main pi.Main --csv results/results_runs.csv "$@"   # TODO (M4): final default options

if [ -f scripts/plot_results.py ]; then
  python3 scripts/plot_results.py
else
  echo "NOTE: scripts/plot_results.py not found yet (Member 5) - skipping plots."
fi
