#!/usr/bin/env bash
# Create the campaign-orbit database on pg18 when it is missing.
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
DEPLOYMENT_DIR="$(cd "${SCRIPT_DIR}/.." && pwd)"
ROOT_DIR="$(cd "${DEPLOYMENT_DIR}/.." && pwd)"
# shellcheck source=../lib/ensure-linux-bash.sh
source "${DEPLOYMENT_DIR}/lib/ensure-linux-bash.sh"
ensure_linux_bash "$@"

# shellcheck source=scripts/deploy-logging.sh
source "${SCRIPT_DIR}/scripts/deploy-logging.sh"
# shellcheck source=deploy-common.sh
source "${SCRIPT_DIR}/deploy-common.sh"

ideate_load_config "$SCRIPT_DIR" "$ROOT_DIR"
ideate_init_proxmox "$SCRIPT_DIR" || exit 1

PG_VMID="${VMID_PG:-107}"
DB_NAME="${DB_NAME:-campaign-orbit}"
if [[ "$DB_NAME" != "campaign-orbit" && ! "$DB_NAME" =~ ^[a-z][a-z0-9_]*$ ]]; then
  log_error "DB_NAME must be campaign-orbit or a plain identifier"
  exit 1
fi
if [[ -z "${DB_PASSWORD:-}" ]]; then
  log_error "DB_PASSWORD must be set in .env"
  exit 1
fi

pg_guest() {
  local cmd="$1"
  ideate_host_exec "qm guest exec ${PG_VMID} -- bash -lc $(printf '%q' "$cmd")"
}

ensure_one() {
  local name="$1"
  log_info "Checking database ${name} on pg18 (VM ${PG_VMID})"
  local exists
  exists="$(pg_guest "sudo -u postgres psql -tAc \"SELECT 1 FROM pg_database WHERE datname = '${name}'\"")" || {
    log_error "qm guest exec failed on VM ${PG_VMID}"
    exit 1
  }
  if printf '%s' "$exists" | grep -Eq '"out-data"[[:space:]]*:[[:space:]]*"(MQ|MQo|MQow|1)'; then
    log_success "Database ${name} already exists"
    return 0
  fi
  log_info "Creating database \"${name}\""
  local created
  created="$(pg_guest "sudo -u postgres psql -v ON_ERROR_STOP=1 -c \"CREATE DATABASE \\\"${name}\\\"\"")"
  printf '%s\n' "$created"
  if ! printf '%s' "$created" | grep -Eq '"exitcode"[[:space:]]*:[[:space:]]*0'; then
    log_error "CREATE DATABASE ${name} failed"
    exit 1
  fi
  log_success "Database ${name} is ready on pg18"
}

ensure_one "$DB_NAME"
