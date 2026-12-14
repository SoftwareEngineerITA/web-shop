#!/bin/sh
# Smoke test: waits until <base-url>/actuator/health reports UP.
# Usage: scripts/smoke-test.sh <base-url> [timeout-seconds]
set -eu

base="${1:?usage: smoke-test.sh <base-url> [timeout-seconds]}"
timeout="${2:-60}"
url="${base%/}/actuator/health"

waited=0
until curl -fsS --max-time 5 "$url" 2>/dev/null | grep -q '"status":"UP"'; do
  waited=$((waited + 1))
  if [ "$waited" -ge "$timeout" ]; then
    echo "smoke test FAILED: $url did not report UP within ${timeout}s" >&2
    exit 1
  fi
  sleep 1
done
echo "smoke test passed: $url reports UP after ~${waited}s"
