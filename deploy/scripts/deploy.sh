#!/usr/bin/env bash
set -Eeuo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd -- "${SCRIPT_DIR}/../.." && pwd)"
STATE_DIR="${ROOT_DIR}/.deploy"
REVISION="${1:-$(git -C "${ROOT_DIR}" rev-parse --short=12 HEAD)}"
NEW_IMAGE="npoj-app:${REVISION}"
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

mkdir -p -- "${STATE_DIR}"
CURRENT_CONTAINER="$("${COMPOSE[@]}" ps -q app 2>/dev/null || true)"
if [[ -n "${CURRENT_CONTAINER}" ]]; then
  docker inspect --format '{{.Config.Image}}' "${CURRENT_CONTAINER}" > "${STATE_DIR}/previous-image"
fi

export APP_IMAGE="${NEW_IMAGE}"
"${COMPOSE[@]}" build --pull app
"${COMPOSE[@]}" up -d --remove-orphans

if ! "${SCRIPT_DIR}/smoke.sh" "${SMOKE_BASE_URL:-http://127.0.0.1:8080}"; then
  echo "Deploy health check failed; starting rollback" >&2
  "${SCRIPT_DIR}/rollback.sh"
  exit 1
fi

echo "${NEW_IMAGE}" > "${STATE_DIR}/current-image"
persist_image "${NEW_IMAGE}"
echo "Deploy completed: ${NEW_IMAGE}"
