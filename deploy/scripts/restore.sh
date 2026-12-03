#!/usr/bin/env bash
set -Eeuo pipefail

if [[ $# -ne 1 ]]; then
  echo "Usage: CONFIRM_RESTORE=RESTORE_NPOJ $0 /absolute/path/to/backup.dump" >&2
  exit 2
fi
if [[ "${CONFIRM_RESTORE:-}" != "RESTORE_NPOJ" ]]; then
  echo "Restore refused: set CONFIRM_RESTORE=RESTORE_NPOJ" >&2
  exit 2
fi

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd -- "${SCRIPT_DIR}/../.." && pwd)"
DUMP_FILE="$(realpath -- "$1")"
COMPOSE=(docker compose -f "${ROOT_DIR}/compose.yml" -f "${ROOT_DIR}/compose.network.yml" -f "${ROOT_DIR}/compose.production.yml")

if [[ ! -f "${DUMP_FILE}" || ! -s "${DUMP_FILE}" ]]; then
  echo "Restore refused: backup is missing or empty" >&2
  exit 2
fi
if [[ -f "${DUMP_FILE}.sha256" ]]; then
  sha256sum --check "${DUMP_FILE}.sha256"
fi

BACKUP_DIR="${BACKUP_DIR:-${ROOT_DIR}/backups}" "${SCRIPT_DIR}/backup.sh"
"${COMPOSE[@]}" stop app
trap 'echo "Restore failed; app remains stopped for investigation" >&2' ERR

"${COMPOSE[@]}" exec -T postgres sh -c \
  'exec pg_restore --clean --if-exists --no-owner --no-privileges -U "$POSTGRES_USER" -d "$POSTGRES_DB"' \
  < "${DUMP_FILE}"

"${COMPOSE[@]}" start app
"${SCRIPT_DIR}/smoke.sh" "${SMOKE_BASE_URL:-http://127.0.0.1:8080}"
trap - ERR
echo "Restore completed: ${DUMP_FILE}"
