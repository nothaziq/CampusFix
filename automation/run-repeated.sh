#!/bin/sh
# Flakiness check: runs the whole suite N times (default 10) and prints one line per run.
# Usage: sh run-repeated.sh 10
n=${1:-10}
i=1
mkdir -p results
while [ "$i" -le "$n" ]; do
  npx playwright test --reporter=json > "results/run-$i.json" 2>/dev/null || true
  node -e "const s=require('./results/run-$i.json').stats; console.log('run $i: passed', s.expected, 'failed', s.unexpected, 'flaky', s.flaky, 'seconds', (s.duration/1000).toFixed(1))"
  i=$((i + 1))
done