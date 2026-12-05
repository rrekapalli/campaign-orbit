# Register the Campaign Orbit enterprise application in the RRCH-LABS directory.
# Personal Microsoft accounts only. A public client of that audience does not get an enterprise application in the directory. The app registration is the client.
$ErrorActionPreference = 'Stop'
if (-not (Get-Command az -ErrorAction SilentlyContinue)) { throw "Azure CLI is not installed." }
$subs = az account list --query "[].{name:name,id:id}" -o json | ConvertFrom-Json
$match = @($subs | Where-Object { $_.name -match 'RRCH' })
if ($match.Count -ne 1) { throw "Sign in with az and select the RRCH-LABS subscription. Found: $($subs.name -join ', ')" }
az account set --subscription $match[0].id
$name = 'Campaign Orbit'
$existing = az ad app list --display-name $name --query "[0].appId" -o tsv
if (-not $existing) {
  $existing = az ad app create --display-name $name --sign-in-audience PersonalMicrosoftAccount --query appId -o tsv
}
$prev = $ErrorActionPreference
$ErrorActionPreference = 'Continue'
az ad sp create --id $existing 2>&1 | Out-Null
$ErrorActionPreference = $prev
Write-Host "Personal Microsoft accounts do not get an enterprise application in this directory. The app registration is the public client."
$uris = @(
  'https://campaign-orbit.tailce422e.ts.net/auth/callback',
  'https://campaign-orbit-mobile.tailce422e.ts.net/auth/callback',
  'http://localhost:4200/auth/callback',
  'http://localhost:4202/auth/callback'
)
$objectId = az ad app show --id $existing --query id -o tsv
$payload = @{
  spa = @{ redirectUris = $uris }
  web = @{ implicitGrantSettings = @{ enableIdTokenIssuance = $true } }
} | ConvertTo-Json -Depth 6
$payload | Out-File -Encoding utf8 "$env:TEMP\campaign-orbit-app.json"
az rest --method PATCH --uri "https://graph.microsoft.com/v1.0/applications/$objectId" --headers "Content-Type=application/json" --body "@$env:TEMP\campaign-orbit-app.json"
$graph = '00000003-0000-0000-c000-000000000000'
az ad app permission add --id $existing --api $graph --api-permissions e1fe6dd8-ba31-4d61-89e7-88639da4683d=Scope 37f7f235-527c-4136-accd-4a02d197296e=Scope 14dad69e-099b-42c9-810b-d002981feec1=Scope 64a6cdd6-aab1-4aaf-94b8-3cc8405e90d0=Scope
Write-Host "MICROSOFT_CLIENT_ID=$existing"
Write-Host "Add this client id to AUTH_APPS on apps-auth-api under slug campaignorbit."
