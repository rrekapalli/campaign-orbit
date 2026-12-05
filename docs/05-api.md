# HTTP API

Base path: `/api/v1`

The public redirect and the public form are outside that prefix so they stay short enough to print.

Both the desk PWA and the field PWA use this API. Responses are JSON. Times are ISO-8601 in UTC. Amounts are decimal strings, for example `"5000.00"`, so a client cannot lose precision by treating them as binary floats.

## Conventions

- Authenticated calls send `Authorization: Bearer <token>`.
- Errors use one shape:

```json
{
  "code": "VALIDATION",
  "message": "End date is before the start date.",
  "fields": { "endsOn": "must be on or after startsOn" }
}
```

Common codes: `VALIDATION`, `UNAUTHENTICATED`, `FORBIDDEN`, `NOT_FOUND`, `CONFLICT`.

Unknown ids return `NOT_FOUND` even when the real reason is "not your record", so a contributor cannot probe other people's ids. The exception is a genuine permission failure on a record they already know about, which returns `FORBIDDEN`.

- Lists accept `page` (0-based), `size` (default 20, max 100), and `sort`.
- List bodies are `{ "items": [], "page": 0, "size": 20, "total": 0 }`.
- Writes that break a uniqueness rule return `CONFLICT`.

## Auth

| Method | Path | Who | Effect |
| --- | --- | --- | --- |
| POST | `/api/v1/auth/login` | public | Recovery for the seeded admin. Body `{ "email", "password" }`. Returns `{ "token", "expiresAt", "user" }`. |
| POST | `/api/v1/auth/logout` | signed in | Revokes the current opaque token. Gmail and Outlook sessions end in the browser. |
| GET | `/api/v1/auth/me` | signed in | Current user, role, team, company display settings. |
| POST | `/api/v1/auth/change-password` | signed in | Replaces the password and revokes other tokens. |

Password reset, when email is not configured:

| Method | Path | Who | Effect |
| --- | --- | --- | --- |
| POST | `/api/v1/admin/users/{id}/reset-link` | Admin | Returns a one-time URL the Admin can hand over. |
| POST | `/api/v1/auth/reset-password` | public | Body `{ "token", "password" }`. |

## Company, users, teams, channels

| Method | Path | Who |
| --- | --- | --- |
| GET | `/api/v1/company` | any signed-in user |
| PUT | `/api/v1/company` | Admin |
| POST | `/api/v1/company/logo` | Admin, multipart image |
| GET | `/api/v1/users` | Admin |
| POST | `/api/v1/users` | Admin |
| PATCH | `/api/v1/users/{id}` | Admin. Role, team, territory, status, name. |
| POST | `/api/v1/users/{id}/revoke-sessions` | Admin |
| GET, POST | `/api/v1/teams` | GET any signed-in; POST Admin |
| PATCH, DELETE | `/api/v1/teams/{id}` | Admin. Delete only when no users remain. |
| GET | `/api/v1/channels` | any signed-in user |
| POST, PATCH | `/api/v1/channels` and `/api/v1/channels/{id}` | Admin. Patch can set `retired`. |

## Campaigns and work

| Method | Path | Who |
| --- | --- | --- |
| GET | `/api/v1/campaigns` | Role rules in the feature spec. Query: `status`, `q`, `from`, `to`. |
| POST | `/api/v1/campaigns` | Admin, Manager. Creates Draft. |
| GET | `/api/v1/campaigns/{id}` | As list visibility. Includes budget, expense total, assignee count. |
| PATCH | `/api/v1/campaigns/{id}` | Admin, Manager, and only while the field is still editable. |
| POST | `/api/v1/campaigns/{id}/status` | Body `{ "status", "comment" }`. Enforces the status graph and the approval rule. |
| GET, POST | `/api/v1/campaigns/{id}/activities` | Read with the campaign. Create: Admin, Manager. |
| PATCH | `/api/v1/activities/{id}` | Admin, Manager. A Contributor may patch `status` and `completionNote` on their own activity. |
| POST | `/api/v1/campaigns/{id}/assignments` | Admin, Manager. Body `{ "userId" }`. |
| POST | `/api/v1/assignments/{id}/revoke` | Admin, Manager. |

## Tracking

| Method | Path | Who |
| --- | --- | --- |
| GET | `/api/v1/campaigns/{id}/links` | Admin, Manager see all. Contributor sees their own. |
| GET | `/api/v1/links/{id}/qr` | Same visibility. Returns `image/png`. |

Public, no bearer token:

| Method | Path | Effect |
| --- | --- | --- |
| GET | `/t/{token}` | Records a visit when the link is live and the campaign is Active, then redirects. |
| GET | `/p/{token}` | HTML form, or a paused/closed/unknown page. |
| POST | `/p/{token}` | Form body creates a lead. Returns the thank-you HTML. |

External sites use:

| Method | Path | Effect |
| --- | --- | --- |
| POST | `/api/v1/public/leads` | JSON `{ "token", "name", "phone", "email", "note" }`. Same rules as the form. Rate-limited. |

## Leads and expenses

| Method | Path | Who |
| --- | --- | --- |
| GET | `/api/v1/leads` | Query: `campaignId`, `status`, `ownerId`, `q`, `from`, `to`. Contributors are forced to their own owner id. |
| POST | `/api/v1/leads` | Admin, Manager, Contributor on an assigned Active campaign. |
| GET | `/api/v1/leads/{id}` | Visibility as above. Includes a `possibleDuplicate` flag. |
| PATCH | `/api/v1/leads/{id}` | Admin, Manager. Contributor if they are the owner, and they cannot change `ownerUserId` or the source link. |
| GET | `/api/v1/leads/export` | Same visibility. Returns CSV. |
| GET, POST | `/api/v1/campaigns/{id}/expenses` | Read: anyone who can read the campaign, except a Contributor. Write: Admin, Manager. |
| PATCH, DELETE | `/api/v1/expenses/{id}` | Admin, Manager. |

## Dashboard, notifications, audit

| Method | Path | Who |
| --- | --- | --- |
| GET | `/api/v1/dashboard` | Query `from`, `to`, optional `campaignId`. Contributors receive only their own block: assignments, visits, leads, won amount. Others receive the company dashboard. |
| GET | `/api/v1/notifications` | Current user. |
| POST | `/api/v1/notifications/{id}/read` | Current user. |
| POST | `/api/v1/notifications/read-all` | Current user. |
| GET | `/api/v1/audit` | Admin, Viewer. Query `entityType`, `entityId`, `from`, `to`. |

## Status codes worth testing

- Contributor `GET /api/v1/leads/{someoneElsesId}` → `NOT_FOUND`
- Contributor `POST` a lead on a campaign they are not assigned to → `FORBIDDEN`
- Second campaign with the same code → `CONFLICT`
- Activate a campaign that requires approval, called by its author → `FORBIDDEN`
- `POST /p/{token}` while the campaign is Paused → `CONFLICT` or a 409 HTML page, and no lead row
- Won status without `wonAmount` → `VALIDATION`
