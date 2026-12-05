# Delivery plan

Build in slices that can be clicked through. Each slice ends with the service and at least one client doing something a person can see. Do not start the dashboard before leads exist, and do not start the field PWA before the API for links and leads exists.

## Slice 1 — Sign in and the shell

- Spring Boot service on Java 25, PostgreSQL, Flyway, health check.
- Company row, invited users, apps-auth sessions, a recovery password for the seeded admin, role checks.
- Angular shell served from the jar in the production build, with the PWA manifest in place.
- Sign-in, sign-out, and a home page that only shows the user's name and role.

Done when an Admin can create a Contributor, that person can sign in through the browser, and a disabled user cannot.

## Slice 2 — Campaigns and activities

- Campaign CRUD, status changes, optional approval.
- Activities and assignments.
- Angular list, form, and detail.

Done when a Manager can create a draft, assign a Contributor, and activate it, and the Contributor can see that campaign and no others.

## Slice 3 — Links, visits, and the public form

- Issue tokens on activate.
- `GET /t/{token}`, visit row, redirect.
- Server-rendered form and thank-you page.
- QR endpoint.
- Angular link dialog.

Done when two assignees produce two tokens, a form submission creates a lead on the right person, and a second submission inside 30 minutes does not create a second lead. A paused campaign does not accept a lead.

## Slice 4 — Leads, expenses, dashboard

- Lead list and edit, duplicate warning, won amount, CSV.
- Expenses and remaining budget.
- Dashboard queries and the Angular home page.
- Notifications for assignment and for a public lead.
- Audit events for the actions listed in the feature spec.

Done when the acceptance list in the feature specification passes in the browser.

## Slice 5 — Field PWA

- Sign in, Today, Share, Lead, Results.
- Phone layout and a wider layout with Share and Lead side by side.
- Points at the same API. Deployed as its own static host.

Done when the field checks in the client document pass on a phone-sized window and a window at least 800px wide.

## Slice 6 — Hardening

- Rate limit on login and on the public form.
- Export and audit pages.
- Backup note: nightly database dump, and one restore tried on a copy.
- Run the packaged jar and exercise the PWA from that origin, not from `ng serve`.

## Later, only if the first version is in use

In rough order, each one is a small follow-on rather than a new platform:

1. Outbound email for password reset and for assignment notices.
2. Push notifications on the field PWA.
3. Offline queue for a lead captured with no signal, synced when the phone returns.
4. Inbound webhook so a shop can post a won amount with an external reference.
5. A second won-amount adjustment row, if refunds become common.
6. Saved visit history used for a real last-touch rule, if leads start arriving from more than one link.

Multi-company hosting, incentive payroll, and a partner portal stay off this list until a real customer asks and the single-company app is already dull to operate.

## Test focus

Spend automated tests on rules that are easy to get wrong:

- Status graph and "author cannot approve".
- Contributor visibility for campaigns and leads.
- Token issue, revoke, and pause.
- Visit dedupe and public double-submit.
- Won amount required, and audit of a changed amount.
- Money totals for budget, expenses, and won amount.

UI checks for both clients are in [06-clients.md](06-clients.md).

## Decisions already made

These were open in the original specification. They are closed here so implementation does not relitigate them.

| Topic | Decision |
| --- | --- |
| First customer shape | One company per installation |
| Brands | One brand, the company profile |
| Partners | Contributor role, no portal |
| Approval | Off by default; one step when the company turns it on |
| Attribution | The link stored on the lead |
| Incentives | Show won amount by person; do not calculate payouts |
| Currency | One, set on the company |
| Hosting | One jar behind TLS, PostgreSQL beside it |
