#!/usr/bin/env bash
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

ideate_parse_flags "$@"
flag_rc=$?
if [[ $flag_rc -eq 2 ]]; then
  echo "Usage: $0 [--recreate]"
  exit 0
fi
[[ $flag_rc -eq 0 ]] || exit 1

ideate_load_config "$SCRIPT_DIR" "$ROOT_DIR"
ideate_init_proxmox "$SCRIPT_DIR" || exit 1

CONTAINER_NAME="${API_CONTAINER_NAME:-campaign-orbit}"
FIXED_VMID="${API_VMID:-7401}"
DOMAIN="${API_HOST:-campaign-orbit.tailce422e.ts.net}"
APP_PORT="${API_PORT:-8080}"
APP_DIR="${API_DIR:-/opt/campaign-orbit}"
JAR="${DEPLOYMENT_DIR}/artifacts/campaign-orbit.jar"
[[ -f "$JAR" ]] || { log_error "Missing $JAR. Run ./deployment/prepare-artifacts.sh first."; exit 1; }

log_info "Campaign Orbit API ${CONTAINER_NAME} VMID ${FIXED_VMID}"
ideate_ensure_container "$CONTAINER_NAME" "$FIXED_VMID" "${API_CLONE_TEMPLATE:-moneytree-lxc-base}" "${API_CLONE_TEMPLATE_VMID:-9001}" "${API_CORES:-2}" "${API_MEMORY_MB:-2048}" || exit 1
VMID="$BIZMOD_VMID"
ideate_bootstrap_lxc "$VMID" "$CONTAINER_NAME" || exit 1

proxmox_exec_in_container "$VMID" "command -v nginx >/dev/null || (apt-get update && DEBIAN_FRONTEND=noninteractive apt-get install -y nginx)"
proxmox_exec_in_container "$VMID" "mkdir -p ${APP_DIR}"
ideate_push_file "$VMID" "$JAR" "${APP_DIR}/campaign-orbit.jar"

ENV_TEMP="$(mktemp)"
cat > "$ENV_TEMP" <<EOF
DB_HOST=${DB_HOST:-pg18.tailce422e.ts.net}
DB_PORT=${DB_PORT:-5432}
DB_NAME=${DB_NAME:-campaign-orbit}
DB_USERNAME=${DB_USERNAME:-postgres}
DB_PASSWORD=${DB_PASSWORD}
SERVER_PORT=${APP_PORT}
PUBLIC_BASE_URL=${PUBLIC_BASE_URL:-https://${DOMAIN}}
AUTH_BASE=http://127.0.0.1:8081
ADMIN_EMAIL=${ADMIN_EMAIL:-}
ADMIN_PASSWORD=${ADMIN_PASSWORD:-}
ADMIN_NAME=${ADMIN_NAME:-Admin}
COMPANY_TIME_ZONE=${COMPANY_TIME_ZONE:-Asia/Kolkata}
COMPANY_CURRENCY=${COMPANY_CURRENCY:-INR}
CORS_ORIGINS=${CORS_ORIGINS:-}
GOOGLE_CLIENT_ID=${GOOGLE_CLIENT_ID:-}
MICROSOFT_CLIENT_ID=${MICROSOFT_CLIENT_ID:-}
EOF
sed -i 's/\r$//' "$ENV_TEMP"
ideate_push_file "$VMID" "$ENV_TEMP" "${APP_DIR}/.env"
rm -f "$ENV_TEMP"

START_TEMP="$(mktemp)"
cat > "$START_TEMP" <<EOF
#!/bin/bash
set -euo pipefail
cd ${APP_DIR}
exec java -jar ${APP_DIR}/campaign-orbit.jar
EOF
sed -i 's/\r$//' "$START_TEMP"
ideate_push_file "$VMID" "$START_TEMP" "${APP_DIR}/start.sh"
rm -f "$START_TEMP"

UNIT_TEMP="$(mktemp)"
sed -e "s|User=raja|User=${CONTAINER_USER:-raja}|" -e "s|Group=raja|Group=${CONTAINER_USER:-raja}|" \
  "${SCRIPT_DIR}/systemd/campaign-orbit.service" > "$UNIT_TEMP"
sed -i 's/\r$//' "$UNIT_TEMP"
ideate_push_file "$VMID" "$UNIT_TEMP" "/etc/systemd/system/campaign-orbit.service"
rm -f "$UNIT_TEMP"

AUTH_JAR="${DEPLOYMENT_DIR}/artifacts/apps-auth-api.jar"
[[ -f "$AUTH_JAR" ]] || { log_error "Missing $AUTH_JAR"; exit 1; }
[[ -n "${AUTH_SIGNING_SECRET:-}" ]] || { log_error "AUTH_SIGNING_SECRET must be set in .env"; exit 1; }
ideate_push_file "$VMID" "$AUTH_JAR" "${APP_DIR}/apps-auth-api.jar"
AUTH_ENV="$(mktemp)"
python3 - "$AUTH_ENV" <<PY
import json, os, pathlib, sys
google = os.environ.get("GOOGLE_CLIENT_ID", "").strip()
microsoft = os.environ.get("MICROSOFT_CLIENT_ID", "").strip()
apps = [{
    "slug": "campaignorbit",
    "googleClientIds": [google] if google else [],
    "microsoftClientIds": [microsoft] if microsoft else [],
}]
text = f"""PORT=8081
DATABASE_URL=jdbc:postgresql://{os.environ['DB_HOST']}:{os.environ['DB_PORT']}/{os.environ['DB_NAME']}
DATABASE_USER={os.environ['DB_USERNAME']}
DATABASE_PASSWORD={os.environ['DB_PASSWORD']}
AUTH_ISSUER={os.environ.get('PUBLIC_BASE_URL', 'https://campaign-orbit.tailce422e.ts.net')}
AUTH_SIGNING_SECRET={os.environ['AUTH_SIGNING_SECRET']}
AUTH_APPS={json.dumps(apps, separators=(',', ':'))}
"""
pathlib.Path(sys.argv[1]).write_text(text, newline='\n')
PY
ideate_push_file "$VMID" "$AUTH_ENV" "${APP_DIR}/auth.env"
rm -f "$AUTH_ENV"
AUTH_START="$(mktemp)"
cat > "$AUTH_START" <<EOF
#!/bin/bash
set -euo pipefail
cd ${APP_DIR}
exec java -jar ${APP_DIR}/apps-auth-api.jar
EOF
sed -i 's/\r$//' "$AUTH_START"
ideate_push_file "$VMID" "$AUTH_START" "${APP_DIR}/start-auth.sh"
rm -f "$AUTH_START"
AUTH_UNIT="$(mktemp)"
sed -e "s|User=raja|User=${CONTAINER_USER:-raja}|" -e "s|Group=raja|Group=${CONTAINER_USER:-raja}|" \
  "${SCRIPT_DIR}/systemd/campaign-orbit-auth.service" > "$AUTH_UNIT"
sed -i 's/\r$//' "$AUTH_UNIT"
ideate_push_file "$VMID" "$AUTH_UNIT" "/etc/systemd/system/campaign-orbit-auth.service"
rm -f "$AUTH_UNIT"

NGINX_SRC="$(mktemp)"
sed -e "s|{{DOMAIN}}|${DOMAIN}|g" -e "s|{{PORT}}|${APP_PORT}|g" "${SCRIPT_DIR}/nginx-api.template" > "$NGINX_SRC"
ideate_push_file "$VMID" "$NGINX_SRC" "/etc/nginx/sites-available/campaign-orbit"
rm -f "$NGINX_SRC"
proxmox_exec_in_container "$VMID" "ln -sfn /etc/nginx/sites-available/campaign-orbit /etc/nginx/sites-enabled/campaign-orbit && rm -f /etc/nginx/sites-enabled/default && nginx -t && systemctl enable nginx && systemctl restart nginx"

proxmox_exec_in_container "$VMID" "chown -R ${CONTAINER_USER:-raja}:${CONTAINER_USER:-raja} ${APP_DIR} && chmod 600 ${APP_DIR}/.env ${APP_DIR}/auth.env && chmod 755 ${APP_DIR}/start.sh ${APP_DIR}/start-auth.sh"
ideate_deploy_final_tailscale "$SCRIPT_DIR" --required "$VMID" "$CONTAINER_NAME"
ideate_restore_magicdns "$VMID"
proxmox_exec_in_container "$VMID" "systemctl daemon-reload && systemctl enable campaign-orbit campaign-orbit-auth && systemctl restart campaign-orbit-auth campaign-orbit"
if ! ideate_wait_for_health "http://${DOMAIN}/health" 20 3 soft; then
  proxmox_exec_in_container "$VMID" "curl -sf http://127.0.0.1/health" || {
    log_error "API did not become healthy"
    exit 1
  }
fi
HTTPS_DOMAIN="$DOMAIN" "${SCRIPT_DIR}/setup-https-frontend-tailscale.sh" "$VMID" || log_warn "HTTPS setup needs a retry"
log_success "Campaign Orbit API deployed: https://${DOMAIN}"
