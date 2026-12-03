#!/usr/bin/env bash
set -Eeuo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd -- "${SCRIPT_DIR}/../.." && pwd)"
STATE_FILE="${ROOT_DIR}/.deploy/previous-image"
COMPOSE=(docker compose --profile production -f "${ROOT_DIR}/compose.yml" -f "${ROOT_DIR}/compose.network.yml" -f "${ROOT_DIR}/compose.production.yml")

if [[ ! -s "${STATE_FILE}" ]]; then
  echo "Rollback refused: no previous image is recorded" >&2
  exit 2
fi

export APP_IMAGE="$(<"${STATE_FILE}")"
if [[ "${APP_IMAGE}" != npoj-app:* ]]; then
  echo "Rollback refused: unexpected image ${APP_IMAGE}" >&2
  exit 2
fi

"${COMPOSE[@]}" up -d --no-build app caddy
"${SCRIPT_DIR}/smoke.sh" "${SMOKE_BASE_URL:-http://127.0.0.1:8080}"
echo "Rollback completed: ${APP_IMAGE}"
