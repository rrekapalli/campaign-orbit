#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
# shellcheck source=../lib/ensure-linux-bash.sh
source "${ROOT}/deployment/lib/ensure-linux-bash.sh"
ensure_linux_bash "$@"
# shellcheck source=deploy-common.sh
source "$(dirname "${BASH_SOURCE[0]}")/deploy-common.sh"
ideate_load_config "$(dirname "${BASH_SOURCE[0]}")" "$ROOT"

BASE="${PUBLIC_BASE_URL:-https://campaign-orbit.tailce422e.ts.net}"
MOBILE="${MOBILE_PUBLIC_URL:-https://campaign-orbit-mobile.tailce422e.ts.net}"
EMAIL="${ADMIN_EMAIL:-admin@example.com}"
PASSWORD="${ADMIN_PASSWORD:-}"

echo "Health ${BASE}"
curl -sf "${BASE}/actuator/health" || curl -sf "${BASE}/health"
echo
echo "Mobile shell ${MOBILE}"
curl -sf "${MOBILE}/" | head -c 200
echo
if [[ -n "$PASSWORD" ]]; then
  TOKEN="$(curl -sf -H 'Content-Type: application/json' -d "{\"email\":\"${EMAIL}\",\"password\":\"${PASSWORD}\"}" "${BASE}/api/v1/auth/login" | sed -n 's/.*"token":"\([^"]*\)".*/\1/p')"
  echo "Signed in"
  curl -sf -H "Authorization: Bearer ${TOKEN}" "${BASE}/api/v1/auth/me"
  echo
fi
echo "Smoke checks finished"
