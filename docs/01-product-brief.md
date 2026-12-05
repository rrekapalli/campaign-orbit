# Product brief

**Product:** Campaign Orbit
**Status:** Working specification
**Category:** Marketing and sales execution for one company

## Promise

Campaign Orbit shows what a campaign was, who carried it out, which link or QR code a prospect used, and which of those contacts became revenue.

It is an operations app for a marketing or sales team. It is not an advertising desk, an email sender, or a CRM.

## Who it is for

A single company with a small marketing team and people in the field: sales reps, store staff, dealers, or partners who share an offer and bring back leads.

Typical size for the first version: one organisation, tens of users, tens of campaigns a year, thousands of leads. The design stays comfortable a step beyond that. It does not assume a multi-tenant SaaS, a partner portal, or a data warehouse.

## Users

| Role | Person | Can |
| --- | --- | --- |
| Admin | Owner or IT | Manage the company profile, users, teams, and channel list. See and edit everything. |
| Manager | Marketing or sales lead | Create campaigns, assign people, approve when approval is on, record expenses, see all results. |
| Contributor | Rep, field agent, partner | See assigned campaigns, share their link and QR code, add leads, update those leads. |
| Viewer | Analyst or finance | Read campaigns, leads, expenses, and the dashboard. Change nothing. |

A partner is a Contributor who only sees campaigns they are assigned to. There is no separate partner product.

## What we kept from the original idea

- A campaign with an owner, dates, a budget, and a clear status.
- Activities so the work is a list of assignments, not a slide in a deck.
- A unique link and QR code per person per campaign, so credit has a source.
- Leads captured with that source still attached.
- A simple conversion amount when a lead is won.
- Expenses against the campaign budget.
- A dashboard by campaign and by person.
- Server-side permissions. The screen hiding a button is not the control.

## What we changed, and why

The original specification is a coherent platform vision. Built as written, the first release would include nine roles, eleven campaign states, an initiative layer, a promotion-redemption engine, multi-touch attribution, incentive calculation, a partner portal, territories, multi-currency, an event bus, and a second analytics database. That is several products.

The working app is smaller on purpose.

| Original idea | Working decision |
| --- | --- |
| Many organisation types, brands, and business units | One company per installation. Company profile holds name, logo, time zone, and one currency. |
| Nine roles plus scopes by territory and business unit | Four roles. A user optionally belongs to one team. Territory is a label on the user, not a tree. |
| Initiative above campaign | The campaign has an objective field. A parent initiative record can wait. |
| Eleven lifecycle states, separate from approval | Five statuses: Draft, Active, Paused, Completed, Cancelled. Optional single-step approval before Active. |
| Channel catalogue, audience segments, eligibility rules | A short editable channel list. Audience and geography are text on the campaign. |
| Promotions, code batches, redemption limits | The campaign has an offer title and offer text. The tracking link is the code. No redemption engine. |
| First-touch, last-touch, and later multi-touch models | The lead stores the link that created it. Reports use that source. Visits are kept so a later version can add models. |
| Customers, conversions, refunds, external commerce | A lead moves to Won or Lost. Won records one amount, a date, and an optional external reference. |
| Incentive rules, disputes, payroll export | Out of this version. Won value by person is visible, which is the number incentives would use later. |
| Configurable approval chains and escalation | One organisation switch: campaigns require approval, or they do not. The author cannot approve their own campaign. |
| Email, SMS, and push notifications | An in-app list. Clients refresh it when the screen opens. |
| CRM connectors, ad platforms, webhooks, Kafka | A JSON API. Another system can post a lead or a won amount. No connector framework in this version. |
| Separate web, mobile web, gateway, and services | One Spring Boot service. The Angular app is static files inside that service. Flutter is a second client of the same API. |

Nothing in that table is forbidden forever. Each cut has a place to grow: visits are stored, the lead has a source, money uses decimals, ids are stable. The first build just refuses to productise those extensions.

## Scope of the first version

In:

- Sign-in, users, teams, four roles.
- Campaigns, activities, assignments.
- Personal tracking links, QR codes, and a public lead form.
- Visit log, leads, one won amount per lead.
- Expenses and a campaign dashboard.
- In-app notifications for assignments.
- A short audit trail for sign-in, user changes, campaign status, and lead source.

Out:

- Ad buying, social publishing, and bulk email or SMS.
- Pipeline stages beyond New, Contacted, Qualified, Won, Lost.
- Multi-touch attribution, forecasting, and AI planning.
- Payouts, commissions, and payroll.
- Multiple companies in one database, white-label portals, and a workflow designer.
- Offline lead capture. The phone app works when it has a network. The PWA caches its shell so it opens promptly; live data comes from the API.

## Success for this version

A manager can create a campaign, assign two people, and hand each a different link. A prospect who opens a link can submit their name and phone. The lead shows under that person and that campaign. Marking the lead won with an amount updates the dashboard. A contributor cannot open another person's leads. An admin can turn a user off and that user can no longer call the API.
