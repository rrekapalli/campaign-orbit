# Clients

Two clients, one API.

| | Angular PWA | Flutter |
| --- | --- | --- |
| Who it is for | Admins, managers, viewers, and contributors at a desk or on a tablet browser | Contributors in the field, on a phone or a tablet |
| Install | Browser "Add to Home Screen" or install prompt | Android and iOS store builds, plus a tablet layout in the same app |
| Campaign editing | Yes | No. The phone app consumes assignments; it does not design campaigns |
| Lead capture | Yes | Yes, this is the primary screen |
| Share link and QR | Yes | Yes |

A manager with a tablet uses the PWA. Shipping campaign administration in Flutter as well would double the first version for little gain. The Flutter tablet layout exists so a rep can sit with a prospect, show the QR code on one pane, and enter the lead on the other.

## Angular

Angular 22 or later. Standalone components. The app is a PWA, as described in the architecture document.

### Navigation

```text
Home
Campaigns
Leads
Notifications
Settings          Admin: company, users, teams, channels
                  Others: profile and password only
```

Viewers see Home, Campaigns, and Leads without create buttons. Contributors see Home (their numbers), their campaigns, and their leads.

Audit is a page under Settings, visible to Admin and Viewer.

### Layout

- Width under 800px: top bar and a single column. Tables become stacked rows.
- 800px and up: side navigation, tables, and a campaign page with summary cards beside the activity list.

This is the tablet experience for the web app. Test at a 768px-wide portrait tablet and at a desktop width.

### Screens

| Screen | Behaviour |
| --- | --- |
| Sign in | Email and password. If `mustChangePassword` is set, the next screen is change password and nothing else is reachable. |
| Home | Dashboard for the role. Date range defaults to this month. |
| Campaign list | Filters and a clear status. Create opens a form, not a wizard. |
| Campaign form | The fields in the feature spec, one page. |
| Campaign detail | Status action, offer, budget against expenses, activities, people and their links, expense list. |
| Link dialog | Copy link, show QR, print. |
| Lead list | Search, status filter, duplicate hint on the row when the API says so. Export. |
| Lead form | Create and edit. Won reveals amount, date, and external reference. |
| Settings | Only the sections the role can use. |

Empty states say what to do next ("Create a campaign", "Assign someone to issue links"). Errors from the API show the `message` field.

The public lead form is server-rendered and is not an Angular route. That keeps printed QR codes working when the service worker is cold or JavaScript is blocked.

## Flutter

One project, Android and iOS, Material 3. Phone and tablet are layouts, not flavors.

### Phone

Bottom navigation:

1. **Today** — assigned campaigns that are Active, with due activities.
2. **Share** — pick an assigned campaign, large QR code, share sheet for the link.
3. **Lead** — short form: name, phone, email, note, campaign. Campaign defaults to the one last shared.
4. **Results** — the contributor dashboard block: visits, leads, won amount.

A lead list sits behind Results so the rep can update status. They can set Contacted, Qualified, Won, or Lost on their own leads. Won asks for the amount.

### Tablet

Navigation rail with the same four destinations. Share and Lead can sit side by side: QR on the left, form on the right, for a counter or a store.

### Behaviour

- The server URL is configured in the build, with a hidden field on the sign-in screen for a self-hosted install so one binary can point at the company's host.
- Token in secure storage. Launch with a saved token calls `/auth/me` and goes straight to Today.
- Share uses the platform share sheet. QR is requested from `GET /links/{id}/qr` and cached for the session.
- No campaign create, no expenses, no user admin, no audit.

## Shared UX rules

- Show money with the company currency code, using the company time zone for dates.
- Status labels use the words from the feature spec, not the enum names.
- After a successful save, return to the list or detail that was open, with the new record visible.
- Do not block the public form behind an account. Prospects never sign in.

## What to verify when the UI is built

- Angular: sign in as each role and confirm the nav matches the permission table. Reload a deep link such as `/campaigns/{id}` and get the app shell, then the record. Install the PWA and open it from the home screen.
- Angular on a narrow tablet width: campaign detail is usable without horizontal scrolling of the whole page.
- Flutter phone: share a link, submit a lead, see it under Results.
- Flutter tablet: Share and Lead are visible together.
- Pausing a campaign in Angular makes the Flutter share screen show that the link is paused, after a refresh.
