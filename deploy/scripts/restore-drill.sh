#!/usr/bin/env bash
set -Eeuo pipefail

if [[ $# -ne 1 ]]; then
  echo "Usage: $0 /absolute/path/to/backup.dump" >&2
  exit 2
fi

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd -- "${SCRIPT_DIR}/../.." && pwd)"
DUMP_FILE="$(realpath -- "$1")"
DRILL_DB="npoj_restore_drill_$(date -u +%Y%m%d%H%M%S)"
COMPOSE=(docker compose -f "${ROOT_DIR}/compose.yml" -f "${ROOT_DIR}/compose.network.yml" -f "${ROOT_DIR}/compose.production.yml")

if [[ ! -f "${DUMP_FILE}" || ! -s "${DUMP_FILE}" ]]; then
  echo "Restore drill refused: backup is missing or empty" >&2
  exit 2
fi
if [[ ! "${DRILL_DB}" =~ ^npoj_restore_drill_[0-9]{14}$ ]]; then
  echo "Restore drill refused: unsafe temporary database name" >&2
  exit 2
fi

cleanup() {
  "${COMPOSE[@]}" exec -T postgres sh -c \
    'exec dropdb --if-exists -U "$POSTGRES_USER" "$1"' sh "${DRILL_DB}" > /dev/null
}
trap cleanup EXIT

"${COMPOSE[@]}" exec -T postgres sh -c \
  'exec createdb -U "$POSTGRES_USER" "$1"' sh "${DRILL_DB}"
"${COMPOSE[@]}" exec -T postgres sh -c \
  'exec pg_restore --no-owner --no-privileges -U "$POSTGRES_USER" -d "$1"' sh "${DRILL_DB}" \
  < "${DUMP_FILE}"

TABLE_COUNT="$("${COMPOSE[@]}" exec -T postgres sh -c \
  'exec psql -Atq -U "$POSTGRES_USER" -d "$1" -c "SELECT count(*) FROM information_schema.tables WHERE table_schema = '\''public'\''"' \
  sh "${DRILL_DB}")"
if [[ ! "${TABLE_COUNT}" =~ ^[0-9]+$ || "${TABLE_COUNT}" -lt 10 ]]; then
  echo "Restore drill failed: only ${TABLE_COUNT:-0} public tables were restored" >&2
  exit 1
fi

echo "Restore drill passed: ${TABLE_COUNT} public tables; temporary database will be removed"
