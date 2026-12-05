# Register the Campaign Orbit enterprise application in the RRCH-LABS directory.
# Personal Microsoft accounts only. Public PKCE client. No secret.
$ErrorActionPreference = 'Stop'
$sub = az account list --query "[?name=='RRCH-LABS'].id" -o tsv
if (-not $sub) { throw "Sign in with az and select a subscription named RRCH-LABS." }
az account set --subscription $sub
$name = 'Campaign Orbit'
$existing = az ad app list --display-name $name --query "[0].appId" -o tsv
if (-not $existing) {
  $existing = az ad app create --display-name $name --sign-in-audience PersonalMicrosoftAccount --query appId -o tsv
}
az ad sp create --id $existing 2>$null
$uris = @(
  'https://campaign-orbit.tailce422e.ts.net/auth/callback',
  'https://campaign-orbit-mobile.tailce422e.ts.net/auth/callback',
  'http://localhost:4200/auth/callback',
  'http://localhost:4202/auth/callback'
)
az ad app update --id $existing --enable-id-token-issuance true --spa-redirect-uris $uris
$graph = '00000003-0000-0000-c000-000000000000'
az ad app permission add --id $existing --api $graph --api-permissions e1fe6dd8-ba31-4d61-89e7-88639da4683d=Scope 37f7f235-527c-4136-accd-4a02d197296e=Scope 14dad69e-099b-42c9-810b-d002981feec1=Scope 64a6cdd6-aab1-4aaf-94b8-3cc8405e90d0=Scope
Write-Host "MICROSOFT_CLIENT_ID=$existing"
Write-Host "Add this client id to AUTH_APPS on apps-auth-api under slug campaignorbit."
