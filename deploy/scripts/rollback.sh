#!/usr/bin/env bash
set -Eeuo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd -- "${SCRIPT_DIR}/../.." && pwd)"
STATE_FILE="${ROOT_DIR}/.deploy/previous-image"
COMPOSE=(docker compose --profile production -f "${ROOT_DIR}/compose.yml" -f "${ROOT_DIR}/compose.network.yml" -f "${ROOT_DIR}/compose.production.yml")

persist_image() {
  local image="$1"
  local env_file="${ROOT_DIR}/.env"
  [[ -f "${env_file}" ]] || return 0
  if grep -q '^APP_IMAGE=' "${env_file}"; then
    sed -i "s|^APP_IMAGE=.*|APP_IMAGE=${image}|" "${env_file}"
  else
    printf '\nAPP_IMAGE=%s\n' "${image}" >> "${env_file}"
  fi
  chmod 600 "${env_file}"
}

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
echo "${APP_IMAGE}" > "${ROOT_DIR}/.deploy/current-image"
persist_image "${APP_IMAGE}"
echo "Rollback completed: ${APP_IMAGE}"
