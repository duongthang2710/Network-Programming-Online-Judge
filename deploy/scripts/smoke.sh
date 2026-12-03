#!/usr/bin/env bash
set -Eeuo pipefail

BASE_URL="${1:-${SMOKE_BASE_URL:-http://127.0.0.1:8080}}"
ATTEMPTS="${SMOKE_ATTEMPTS:-30}"

for ((i = 1; i <= ATTEMPTS; i++)); do
  if curl --fail --silent --show-error --max-time 5 \
      "${BASE_URL%/}/actuator/health/readiness" | grep -q '"status":"UP"'; then
    curl --fail --silent --show-error --max-time 5 \
      "${BASE_URL%/}/api/v1/system/info" > /dev/null
    echo "Smoke check passed: ${BASE_URL}"
    exit 0
  fi
  sleep 2
done

echo "Smoke check failed after ${ATTEMPTS} attempts: ${BASE_URL}" >&2
exit 1
