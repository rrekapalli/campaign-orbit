#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
# shellcheck source=deployment/lib/ensure-linux-bash.sh
source "${ROOT}/deployment/lib/ensure-linux-bash.sh"
ensure_linux_bash "$@"

BUILD=false
EXTRA=()
for arg in "$@"; do
  case "$arg" in
    --build) BUILD=true ;;
    --help|-h)
      echo "Usage: $0 [--build] [--recreate]"
      exit 0
      ;;
    *) EXTRA+=("$arg") ;;
  esac
done
if [[ "$BUILD" == true ]]; then
  "${ROOT}/deployment/prepare-artifacts.sh"
fi
"${ROOT}/deployment/proxmox/ensure-database.sh"
"${ROOT}/deployment/proxmox/deploy-app.sh" "${EXTRA[@]}"
"${ROOT}/deployment/proxmox/deploy-mobile.sh" "${EXTRA[@]}"
"${ROOT}/deployment/proxmox/smoke-test.sh" || true
