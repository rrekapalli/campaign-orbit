# Clients

Two Angular PWAs, one API.

| | Desk PWA | Field PWA |
| --- | --- | --- |
| Who it is for | Admins, managers, viewers, and contributors at a desk or on a tablet browser | Contributors in the field, on a phone or a tablet browser |
| Install | Browser "Add to Home Screen" | Browser "Add to Home Screen" on its own host |
| Campaign editing | Yes | No. The field app consumes assignments; it does not design campaigns |
| Lead capture | Yes | Yes, this is a primary screen |
| Share link and QR | Yes | Yes |

A manager with a tablet uses the desk PWA. The field tablet layout puts Share and Lead side by side so a rep can show the link and enter the lead together.

## Desk

Angular 22. Standalone components. The production build is copied into the Spring Boot jar.

### Navigation

```text
Home
Campaigns
Leads
Notifications
Settings          Admin: company, users, teams, channels
                  Others: profile
```

Viewers see Home, Campaigns, and Leads without create buttons. Contributors see Home (their numbers), their campaigns, and their leads.

Audit is a page under Settings, visible to Admin and Viewer.

### Layout

- Width under 800px: top bar and a single column.
- 800px and up: side navigation and tables.

### Screens

| Screen | Behaviour |
| --- | --- |
| Sign in | Continue with Gmail, Continue with Outlook, and a password form for the seeded admin. |
| Home | Dashboard for the role. Tiles and a campaign chart. |
| Campaign list | Status and budget in a data grid. Create opens a form, not a wizard. |
| Campaign detail | Status action, offer, budget against expenses, activities, people and their links, expense list. |
| Lead list | Search and status. Export. |
| Lead form | Create and edit. Won reveals the amount. |
| Settings | Only the sections the role can use. |

Lists use `@rrchlabs/mt-data-grid`. Home charts use `@rrchlabs/d3-dashboards` tiles and `vis-d3-chart`. The workspace compiles those packages from the sibling `rrchlabs-ui-libs` checkout.

Empty states say what to do next. Errors from the API show the `message` field.

The public lead form is server-rendered and is not an Angular route.

## Field

Same Angular workspace, project `campaign-orbit-mobile`. Deployed as its own static site. nginx proxies `/api`, `/t`, and `/p` to the API host.

### Phone

Bottom navigation:

1. **Today** — assigned campaigns that are Active.
2. **Share** — assigned active campaigns and the personal link.
3. **Lead** — name, phone, email, note, campaign.
4. **Results** — visits, leads, won amount.

### Wider layout

From 800px, a navigation rail. Today, Share, and Lead are on one screen: assignments on top, the link and the lead form side by side. Results stays its own screen.

## Sign-in on both apps

1. The PWA finishes PKCE on its own origin and receives an ID token.
2. It posts that token to `{AUTH_BASE}/v1/session` with `"app": "campaignorbit"`.
3. It stores the refresh token in `sessionStorage` and sends the access token to Campaign Orbit as `Authorization: Bearer`.

Redirect path is `/auth/callback` on the desk host, the field host, `http://localhost:4200`, and `http://localhost:4202`.

## Checks

- Desk: create a campaign, assign a person, activate, open the public form from the link.
- Field phone width: share a link, submit a lead, see it under Results.
- Field wide layout: Share and Lead are visible together.
- Pausing a campaign in the desk app makes the field share screen show that the link is paused, after a refresh.
