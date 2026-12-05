# Deployment

Campaign Orbit runs as two Proxmox LXC containers on the tailnet, plus the existing Postgres server.

| Piece | Default |
| --- | --- |
| API | VMID 7401, hostname `campaign-orbit`, `https://campaign-orbit.tailce422e.ts.net` |
| Field app | VMID 7402, hostname `campaign-orbit-mobile`, `https://campaign-orbit-mobile.tailce422e.ts.net` |
| Database | `pg18.tailce422e.ts.net:5432`, database `"campaign-orbit"` |
| API size | 2 cores, 2048 MB, 16 GB, clone of template 9001 |
| Field size | 1 core, 512 MB, 8 GB, clone of template 9002 |

The desk PWA is inside the API jar. nginx on 7401 proxies to `127.0.0.1:8080`. nginx on 7402 serves the field build and proxies `/api`, `/t`, and `/p` to the API host.

Confirm 7401 and 7402 are free before the first recreate. Nearby containers already in use include BizMod 7211–7213, JurisFolio 7301–7305, and MoneyTree mobile 8012.

## Settings

Copy `.env.example` to `.env` in the repo root. `.env` is gitignored.

Required values: `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `PROXMOX_HOST`, `PROXMOX_USER`, `PROXMOX_PASSWORD`, `CONTAINER_USER`, `CONTAINER_PASSWORD`, `TS_AUTHKEY`, `TAILSCALE_API_KEY`, `TAILNET_DNS`, `PUBLIC_BASE_URL`, `MOBILE_PUBLIC_URL`, `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_NAME`, `COMPANY_TIME_ZONE`, `COMPANY_CURRENCY`, `AUTH_BASE`, `GOOGLE_CLIENT_ID`, `MICROSOFT_CLIENT_ID`.

`AUTH_BASE` is this install's own identity service, `https://campaign-orbit.tailce422e.ts.net`. It is not the Recfile host. The identity process listens on port 8081 on the API container, uses the same `campaign-orbit` database, and is published at `/v1` on that same host. `AUTH_SIGNING_SECRET` is at least 32 characters and stays in `.env`.

`GOOGLE_CLIENT_ID` and `MICROSOFT_CLIENT_ID` are public PKCE client ids. No client secret is stored. The API container receives `/opt/campaign-orbit/.env` mode 600 and systemd `EnvironmentFile`.

## Sign-in clients

Microsoft is an Entra app registration named **Campaign Orbit** in the RRCH-LABS directory, personal accounts only, public client, no secret. Azure does not create an enterprise application for a personal-accounts-only registration. Delegated permissions: `openid`, `profile`, `email`, `User.Read`.

```powershell
./deployment/azure/provision-entra.ps1
```

Google is a Google Cloud OAuth client, also public PKCE. Redirect URIs for both providers:

- `https://campaign-orbit.tailce422e.ts.net/auth/callback`
- `https://campaign-orbit-mobile.tailce422e.ts.net/auth/callback`
- `http://localhost:4200/auth/callback`
- `http://localhost:4202/auth/callback`

Add both client ids to `AUTH_APPS` on apps-auth-api under slug `campaignorbit`. The Microsoft client id for this registration is `f1ace689-304d-433f-8b38-466a6bebae4c`. The yaml default in that repo includes it. The live App Service setting overrides that file, so the Azure setting has to be updated and the service restarted or Outlook sign-in returns 404.

`gcloud` is signed in, and it has no command that creates a public PKCE web client. Create that client in Google Cloud Console for a project that is not JurisFolio or Recfile, with the redirect URIs below, then put the client id in `.env`, in `web/src/app/core/env.ts`, and in the same `AUTH_APPS` entry.

## First deploy

From WSL, in this repo, with `.env` filled in:

```bash
./deploy.sh --build --recreate
```

That build copies the desk bundle into the jar, zips the field bundle, creates the database if it is missing, clones or updates both containers, joins Tailscale, and enables HTTPS. Later updates omit `--recreate`. `--build` can be omitted when `deployment/artifacts/` already has the jar and the field zip.

## Smoke

```bash
./deployment/proxmox/smoke-test.sh
```

It checks API health, seeded-admin password login, a contributor, a campaign, activation, the public form, the dashboard, and that the field host serves its shell.

## Later, on Azure

Production can source the same variable names from Azure App Service or Key Vault configuration. The application does not need a code change for that move. The containers above are the current host.
