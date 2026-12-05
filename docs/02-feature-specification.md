# Feature specification

Behaviour for the first version. Screen layout is in [06-clients.md](06-clients.md). Fields and relationships are in [04-domain-model.md](04-domain-model.md).

## 1. Company profile

**Purpose.** Name the workspace and fix the clock and the currency.

An Admin can set:

- Display name
- Optional logo image (PNG or SVG, small file, stored with the app)
- Time zone (IANA name, used for display)
- Currency (one ISO 4217 code for every amount)
- Whether a campaign must be approved before it becomes Active
- Default public form heading, used when a campaign does not set its own

Everyone can read the name, time zone, and currency. Only an Admin can change the profile.

There is exactly one company row. The product does not switch tenants.

## 2. Users, teams, and access

**Purpose.** Know who is allowed to do what, and enforce it on the server.

### Users

An Admin invites a user with name, email, role, optional team, and optional territory label (a city or region name). The user signs in with Gmail or Outlook for that email. The seeded admin keeps a password for recovery.

Email is unique. A user is Active or Disabled. Disabled users cannot sign in. Existing records they own stay in place.

An Admin can reset access by revoking outstanding tokens for that user.

### Teams

A team has a name and a list of users. A user is on at most one team. Teams exist so a manager can filter "my team". They do not grant extra rights. Rights come from the role.

### Rules

| Action | Admin | Manager | Contributor | Viewer |
| --- | --- | --- | --- | --- |
| Company profile, users, teams, channels | Edit | — | — | — |
| Campaigns and activities | Edit | Edit | Read assigned | Read all |
| Approve a campaign | Yes | Yes, if they are not the author | — | — |
| Expenses | Edit | Edit | — | Read |
| Leads | Edit all | Edit all | Create and edit leads they captured or that came from their link | Read |
| Dashboard | All | All | Own numbers only | All |
| Share own link and QR | Yes | Yes | Yes, on assigned campaigns | — |

Deleting is rare. Campaigns, leads, and users are disabled, cancelled, or archived. An Admin may hard-delete a lead that was entered by mistake and contains personal data; that deletion is audited.

The desk and field apps hide actions the role cannot perform. The API rejects them anyway.

## 3. Channels

**Purpose.** A shared vocabulary for activities.

Seed list: Website, WhatsApp, Phone, Field visit, Event, Email, Social, Partner, Other.

An Admin can rename, add, or retire a channel. Retired channels stay on old activities and disappear from the picker.

## 4. Campaigns

**Purpose.** One time-bound marketing or sales effort, with an owner and a budget.

### Fields

| Field | Notes |
| --- | --- |
| Code | Short unique label, for example `HYD-Q1`. Editable while Draft. Locked after that. |
| Title | Required. |
| Objective | What "good" means, in a sentence. |
| Offer title and offer text | Shown on the public form. Plain text. |
| Audience note | Who it is aimed at. Free text. |
| Geography note | Where it runs. Free text. |
| Channel focus | Optional, from the channel list. |
| Start and end dates | End is on or after start. |
| Budget | Amount in the company currency. Zero is allowed. |
| Public destination | Either the built-in lead form, or an external `https` URL. |
| Owner | A Manager or Admin. |
| Status | Draft, Active, Paused, Completed, Cancelled. |

### Status

```text
Draft  -->  Active  -->  Paused  -->  Active
                |            |
                v            v
            Completed    Completed
Any status except Completed --> Cancelled
```

- **Draft.** Being written. Links are not public.
- **Active.** Links work. New leads are accepted.
- **Paused.** Links respond with a short "this offer is paused" page. No new leads.
- **Completed.** Read-only except lead corrections and the won amount. Links show a closed page.
- **Cancelled.** Same as completed, marked as abandoned.

When "campaigns require approval" is on, leaving Draft for Active needs an approver who is an Admin or Manager and who is not the user who created the campaign. The approver records an optional comment. A rejection leaves the campaign in Draft and stores the comment.

While approval is off, a Manager or Admin activates the campaign directly.

Completed and Cancelled campaigns do not accept new activities, new assignments, or new expenses. Lead status and the won amount can still be corrected, because results arrive after the end date.

### List

Managers see all campaigns. Contributors see campaigns they are assigned to. Viewers see all, read-only.

Filters: status, owner, team of the owner, date overlap, text on title or code.

## 5. Activities and assignments

**Purpose.** Turn a campaign into a short list of work.

An activity has a title, optional notes, a channel, one assignee, a due date, and a status of To do, Doing, or Done.

The assignee must be an Active user. Assigning someone also assigns them to the campaign if they were not already, which is what issues their tracking link once the campaign is Active.

Creating an activity notifies the assignee in the app.

A campaign assignment can also be made without an activity, for a person who only needs a link. That person is an assignee of the campaign.

Contributors can mark their own activities Doing or Done and add a completion note. They cannot reassign.

## 6. Tracking links and QR codes

**Purpose.** Give every assigned person a source that cannot be confused with someone else's.

When a campaign becomes Active, the server creates one tracking link for each assignee who does not already have one. The token is random, URL-safe, at least 10 characters, and unique. It contains no name, email, or campaign title.

The public URL is:

```text
https://<host>/t/<token>
```

The QR code is that same URL, rendered as a PNG. The web app and the phone app both show it. Printing is the browser or device print dialog. There is no artwork editor.

Revoking an assignee disables their token. Past visits and leads remain attributed to them. A new assignment creates a new token. Old tokens are not reused.

Paused, Completed, Cancelled, and revoked tokens do not create leads. They still resolve, so a printed QR code fails softly.

## 7. Public visit and lead form

**Purpose.** Record that a real person arrived, then let them identify themselves.

`GET /t/{token}`:

1. If the token is unknown, respond with a plain "link not recognised" page. Do not hint at valid tokens.
2. If the campaign is Active and the token is live, store a visit and redirect.
3. Redirect to the built-in form `/p/{token}`, or to the campaign's external URL with the token added as the query parameter `co`.
4. If the campaign is not Active, show a one-line status page and do not store a lead.

A visit stores the time, the tracking link, a coarse user-agent family (browser or in-app webview), and a hash of the IP address. It does not store the raw IP, and it does not set a third-party cookie. Repeat opens by the same browser within 30 minutes on the same link count as one visit. The dedupe key is a short-lived first-party cookie on the Campaign Orbit host, plus the token.

The built-in form shows the offer title, offer text, and campaign end date. The visitor enters:

- Name
- Phone or email (at least one)
- Optional note

Submit creates a lead in status New, owned by the assignee of the token, with that tracking link as its source. The visitor sees a thank-you page. Submitting twice from the same browser within 30 minutes updates nothing; the thank-you page is shown again.

The form is rate-limited per token and per IP hash.

If the campaign uses an external page, that page is responsible for sending the lead to the API with the `co` token. The built-in form is the path that works with no other website.

## 8. Leads and won value

**Purpose.** Keep the prospect and the money on the source that produced them.

### Fields

| Field | Notes |
| --- | --- |
| Name | Required. |
| Phone | Optional if email is present. |
| Email | Optional if phone is present. |
| Note | Optional. |
| Status | New, Contacted, Qualified, Won, Lost. |
| Campaign | Required. |
| Source link | The tracking link, when there is one. Manual leads still store the contributor's link for that campaign when they have one. |
| Captured by | The signed-in user, or "public form". |
| Owner | Defaults to the link's assignee. A Manager can reassign. Reassignment does not change the source link. |
| Won amount | Required when status becomes Won. Company currency. |
| Won date | Defaults to today. |
| External reference | Optional order, invoice, or CRM id. |
| Lost reason | Optional, when status is Lost. |

### Behaviour

- Contributors add leads on assigned campaigns and update leads they own.
- A Manager can move a lead to any status and can reassign the owner.
- Won amount is editable later by a Manager or Admin, for corrections. The previous amount is written to the audit trail.
- One won amount per lead. Partial payments and refunds are a later problem; until then, edit the amount.
- If phone or email matches another open lead on the same campaign, the form warns and still saves. Matching is exact after trimming and lower-casing the email.
- Viewers can export the leads they are allowed to see as CSV. Contributors export only their own.

Campaign Orbit does not keep a separate customer book. A won lead is the customer record for this version.

## 9. Expenses

**Purpose.** Compare the budget with money actually spent.

An expense has a date, an amount, a category (Ads, Print, Event, Travel, Incentive, Other), a short note, and the user who entered it.

Managers and Admins add, edit, and remove expenses on campaigns that are not Cancelled. Removing an expense is audited.

The campaign page shows budget, total expenses, and remaining (budget minus expenses). Remaining may be negative; the UI shows it as over budget. There is no approval workflow for an expense and no multi-currency conversion.

## 10. Dashboard

**Purpose.** Answer "how is this going?" without a report builder.

Company dashboard, for Admin, Manager, and Viewer:

- Campaigns by status
- Sum of budgets and sum of expenses for campaigns overlapping the selected period
- Leads created in the period
- Leads won in the period, and the sum of won amounts
- A table of campaigns: leads, won leads, won amount, expenses
- A table of people: leads from their links, won amount from those leads

The source of a lead is the tracking link stored on it. Visits are counted next to leads so a scan is not presented as a customer.

Filters: a date range, defaulting to the current month, and an optional campaign.

Contributor home shows only their assignments, their visit count, their leads, and their won amount. It does not show other people's numbers.

Definitions, shown in the UI in plain words:

| Figure | Meaning |
| --- | --- |
| Visits | Deduped opens of a tracking link in the period |
| Leads | Leads created in the period |
| Won | Leads whose won date falls in the period |
| Won amount | Sum of won amounts for those leads |
| Spend | Sum of expenses dated in the period |
| Cost per lead | Spend divided by leads, when leads are not zero |

These figures describe the selected period. They are not an attribution model and the screen says so: "Source is the link captured on the lead."

## 11. Notifications

**Purpose.** Tell someone they have work, inside the app.

Events that create a notification:

- You were assigned to a campaign
- An activity was assigned to you
- A campaign you submitted was approved or sent back
- A public form created a lead on your link

Each item has a title, a time, a read flag, and a link to the record. Users can mark one or all as read. Items older than 90 days are removed. There is no email and no push in this version.

## 12. Audit

**Purpose.** Reconstruct the few changes that matter when someone disputes a number.

Record who, when, and what for:

- Sign-in success and failure, and user disabled
- Role changes
- Campaign status changes, including approval comments
- Lead source, owner, status, and won amount changes
- Expense create, edit, and delete
- Tracking link revoked

The log is append-only. Admin and Viewer can read it. It is a table with filters, not a SIEM. Personal data in the log is limited to record ids and the fields that changed.

## 13. Sign-in

**Purpose.** One login for the desk app and the field app.

Everyday sign-in is **Continue with Gmail** or **Continue with Outlook**. The browser finishes PKCE on its own origin, then posts the identity token to apps-auth (`AUTH_BASE`, slug `campaignorbit`). Campaign Orbit does not verify Google or Microsoft tokens itself. It accepts the apps-auth access token when the token's app is `campaignorbit` and the email is already an invited user.

Outlook is personal Microsoft accounts only. The authority is `https://login.microsoftonline.com/consumers`. Work and school accounts are refused.

The seeded admin from `.env` can also sign in with email and password. That path is recovery. Invited users do not get a password. A Disabled user receives the same generic error as a bad password.

Sign-out drops the browser session. An Admin can disable a user, which stops the next request.

## Acceptance for the whole app

The version is complete when all of the following are true:

1. An Admin creates two users, a Manager and a Contributor.
2. The Manager creates a campaign with a budget and an offer, assigns the Contributor, and activates it.
3. The Contributor opens their link and their QR code from the field app.
4. A visitor submits the public form. A visit and a lead exist, both tied to that Contributor.
5. The Manager marks the lead won with an amount. The dashboard shows that amount on the campaign and on the Contributor.
6. The Contributor cannot read a lead owned by someone else, and the API returns an authorisation error if they try.
7. Pausing the campaign stops the public form from accepting new leads.
8. An expense reduces the remaining budget on the campaign page.
