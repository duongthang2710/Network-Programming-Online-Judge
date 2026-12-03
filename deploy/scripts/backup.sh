#!/usr/bin/env bash
set -Eeuo pipefail

SCRIPT_DIR="$(cd -- "$(dirname -- "${BASH_SOURCE[0]}")" && pwd)"
ROOT_DIR="$(cd -- "${SCRIPT_DIR}/../.." && pwd)"
BACKUP_DIR="${BACKUP_DIR:-${ROOT_DIR}/backups}"
ENV_FILE="${ROOT_DIR}/.env"

if [[ -f "${ENV_FILE}" ]]; then
  if [[ -z "${BACKUP_S3_URI:-}" ]]; then
    BACKUP_S3_URI="$(sed -n 's/^BACKUP_S3_URI=//p' "${ENV_FILE}" | tail -n 1 | tr -d '\r')"
  fi
  if [[ -z "${BACKUP_RETENTION_DAYS:-}" ]]; then
    BACKUP_RETENTION_DAYS="$(sed -n 's/^BACKUP_RETENTION_DAYS=//p' "${ENV_FILE}" | tail -n 1 | tr -d '\r')"
  fi
fi

RETENTION_DAYS="${BACKUP_RETENTION_DAYS:-14}"
if [[ ! "${RETENTION_DAYS}" =~ ^[0-9]+$ ]]; then
  echo "Backup refused: BACKUP_RETENTION_DAYS must be a non-negative integer" >&2
  exit 2
fi
if [[ -n "${BACKUP_S3_URI:-}" && ! "${BACKUP_S3_URI}" =~ ^s3://[^[:space:]]+$ ]]; then
  echo "Backup refused: BACKUP_S3_URI must be a valid s3:// URI without whitespace" >&2
  exit 2
fi

STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
TARGET="${BACKUP_DIR}/npoj-${STAMP}.dump"
COMPOSE=(docker compose -f "${ROOT_DIR}/compose.yml" -f "${ROOT_DIR}/compose.network.yml" -f "${ROOT_DIR}/compose.production.yml")

umask 077
mkdir -p -- "${BACKUP_DIR}"

"${COMPOSE[@]}" exec -T postgres sh -c \
  'exec pg_dump -Fc --no-owner --no-privileges -U "$POSTGRES_USER" "$POSTGRES_DB"' \
  > "${TARGET}"

if [[ ! -s "${TARGET}" ]]; then
  rm -f -- "${TARGET}"
  echo "Backup failed: dump is empty" >&2
  exit 1
fi

sha256sum "${TARGET}" > "${TARGET}.sha256"
find "${BACKUP_DIR}" -maxdepth 1 -type f -name 'npoj-*.dump*' -mtime "+${RETENTION_DAYS}" -delete

if [[ -n "${BACKUP_S3_URI:-}" ]]; then
  aws s3 cp --only-show-errors "${TARGET}" "${BACKUP_S3_URI%/}/$(basename -- "${TARGET}")"
  aws s3 cp --only-show-errors "${TARGET}.sha256" "${BACKUP_S3_URI%/}/$(basename -- "${TARGET}.sha256")"
fi

echo "Backup created: ${TARGET}"
