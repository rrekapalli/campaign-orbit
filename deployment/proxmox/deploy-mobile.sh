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
[[ $flag_rc -eq 2 ]] && { echo "Usage: $0 [--recreate]"; exit 0; }
[[ $flag_rc -eq 0 ]] || exit 1

ideate_load_config "$SCRIPT_DIR" "$ROOT_DIR"
ideate_init_proxmox "$SCRIPT_DIR" || exit 1

CONTAINER_NAME="${APP_CONTAINER_NAME:-campaign-orbit-mobile}"
FIXED_VMID="${APP_VMID:-7402}"
DOMAIN="${APP_HOST:-campaign-orbit-mobile.tailce422e.ts.net}"
APP_DIR="${APP_DIR:-/opt/campaign-orbit-mobile}"
WWW="${APP_DIR}/www"
API_HOST="${API_HOST:-campaign-orbit.tailce422e.ts.net}"
API_BASE="https://${API_HOST}"
ZIP="${DEPLOYMENT_DIR}/artifacts/campaign-orbit-mobile-dist.zip"
[[ -f "$ZIP" ]] || { log_error "Missing $ZIP"; exit 1; }

log_info "Campaign Orbit mobile ${CONTAINER_NAME} VMID ${FIXED_VMID}"
ideate_ensure_container "$CONTAINER_NAME" "$FIXED_VMID" "${APP_CLONE_TEMPLATE:-moneytree-lxc-frontend-base}" "${APP_CLONE_TEMPLATE_VMID:-9002}" "${APP_CORES:-1}" "${APP_MEMORY_MB:-512}" || exit 1
VMID="$BIZMOD_VMID"
ideate_bootstrap_lxc "$VMID" "$CONTAINER_NAME" || exit 1
proxmox_exec_in_container "$VMID" "command -v nginx >/dev/null || (apt-get update && DEBIAN_FRONTEND=noninteractive apt-get install -y nginx unzip)"
proxmox_exec_in_container "$VMID" "command -v unzip >/dev/null || (apt-get update && DEBIAN_FRONTEND=noninteractive apt-get install -y unzip)"
proxmox_exec_in_container "$VMID" "mkdir -p ${WWW}"
ideate_push_file "$VMID" "$ZIP" "/tmp/campaign-orbit-mobile.zip"
proxmox_exec_in_container "$VMID" "rm -rf ${WWW} && mkdir -p ${WWW} && unzip -oq /tmp/campaign-orbit-mobile.zip -d ${WWW} && rm -f /tmp/campaign-orbit-mobile.zip"

NGINX_SRC="$(mktemp)"
sed -e "s|{{DOMAIN}}|${DOMAIN}|g" -e "s|{{APP_ROOT}}|${WWW}|g" -e "s|{{API_BASE}}|${API_BASE}|g" -e "s|{{API_HOST}}|${API_HOST}|g" \
  "${SCRIPT_DIR}/nginx-mobile.template" > "$NGINX_SRC"
ideate_push_file "$VMID" "$NGINX_SRC" "/etc/nginx/sites-available/campaign-orbit-mobile"
rm -f "$NGINX_SRC"
proxmox_exec_in_container "$VMID" "ln -sfn /etc/nginx/sites-available/campaign-orbit-mobile /etc/nginx/sites-enabled/campaign-orbit-mobile && rm -f /etc/nginx/sites-enabled/default && nginx -t && systemctl enable nginx && systemctl restart nginx"
ideate_deploy_final_tailscale "$SCRIPT_DIR" --required "$VMID" "$CONTAINER_NAME"
HTTPS_DOMAIN="$DOMAIN" APP_VMID="$VMID" "${SCRIPT_DIR}/setup-https-frontend-tailscale.sh" "$VMID" || log_warn "HTTPS setup needs a retry"
if ! ideate_wait_for_health "http://${DOMAIN}/health" 6 3 soft; then
  proxmox_exec_in_container "$VMID" "curl -sf http://127.0.0.1/health" || { log_error "Mobile nginx is not healthy"; exit 1; }
fi
log_success "Campaign Orbit mobile deployed: https://${DOMAIN}"
