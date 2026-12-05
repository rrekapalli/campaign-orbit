#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
# shellcheck source=lib/ensure-linux-bash.sh
source "${ROOT}/deployment/lib/ensure-linux-bash.sh"
ensure_linux_bash "$@"

ART="${ROOT}/deployment/artifacts"
mkdir -p "$ART" "${ROOT}/server/src/main/resources/static"
cd "${ROOT}/web"
npm ci
LIB_NM="${ROOT}/../rrchlabs-ui-libs/node_modules"
APP_NM="${ROOT}/web/node_modules"
mkdir -p "${LIB_NM}/@katoid"
for name in @angular rxjs tslib d3 d3-array d3-axis d3-ease d3-format d3-hierarchy d3-interpolate d3-scale d3-selection d3-shape d3-transition d3-sankey; do
  if [[ -e "${APP_NM}/${name}" && ! -e "${LIB_NM}/${name}" ]]; then
    ln -s "${APP_NM}/${name}" "${LIB_NM}/${name}"
  fi
done
if [[ -e "${APP_NM}/@katoid/angular-grid-layout" && ! -e "${LIB_NM}/@katoid/angular-grid-layout" ]]; then
  ln -s "${APP_NM}/@katoid/angular-grid-layout" "${LIB_NM}/@katoid/angular-grid-layout"
fi
npx ng build campaign-orbit --configuration production
npx ng build campaign-orbit-mobile --configuration production
DESK="$(find dist -type d -path '*/campaign-orbit/browser' | head -1)"
MOBILE="$(find dist -type d -path '*/campaign-orbit-mobile/browser' | head -1)"
rm -rf "${ROOT}/server/src/main/resources/static"
mkdir -p "${ROOT}/server/src/main/resources/static"
cp -a "${DESK}/." "${ROOT}/server/src/main/resources/static/"
rm -f "${ART}/campaign-orbit-mobile-dist.zip"
(cd "$MOBILE" && zip -qr "${ART}/campaign-orbit-mobile-dist.zip" .)
cd "${ROOT}/server"
if [[ -x "${JAVA_HOME:-}/bin/java" ]]; then
  export PATH="${JAVA_HOME}/bin:${PATH}"
fi
MVN="${MVN:-mvn}"
if ! command -v "$MVN" >/dev/null 2>&1; then
  MVN="${HOME}/.local/apache-maven/bin/mvn"
fi
"$MVN" -q package
cp -f target/campaign-orbit-*.jar "${ART}/campaign-orbit.jar" 2>/dev/null || cp -f target/campaign-orbit.jar "${ART}/campaign-orbit.jar"
echo "Artifacts in ${ART}"
