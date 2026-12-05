# Domain model

Records stored by the first version. Names below are concepts; table names can match them in snake case.

Every id is a UUID. Every timestamp is UTC. Every amount is a decimal in the company currency.

```text
Company
├── User ──── Team
├── Channel
├── Campaign
│   ├── Activity ──► User (assignee)
│   ├── Assignment ─► User
│   │     └── TrackingLink ──► Visit
│   ├── Expense
│   └── Lead ──► TrackingLink (source, optional)
├── Notification ──► User
└── AuditEvent
```

A lead's source link is historical. Changing the lead's owner does not change that link.

## Company

One row.

| Field | Required |
| --- | --- |
| id | yes |
| name | yes |
| logo_path | no |
| time_zone | yes |
| currency_code | yes, 3 letters |
| campaigns_require_approval | yes, default false |
| default_form_heading | no |

## Team

| Field | Required |
| --- | --- |
| id | yes |
| name | yes, unique |

## User

| Field | Required |
| --- | --- |
| id | yes |
| name | yes |
| email | yes, unique, stored lower-case |
| password_hash | yes |
| role | yes: `ADMIN`, `MANAGER`, `CONTRIBUTOR`, `VIEWER` |
| team_id | no |
| territory_label | no |
| status | yes: `ACTIVE`, `DISABLED` |
| must_change_password | yes |
| created_at | yes |

## Channel

| Field | Required |
| --- | --- |
| id | yes |
| name | yes, unique |
| retired | yes |

## Campaign

| Field | Required |
| --- | --- |
| id | yes |
| code | yes, unique |
| title | yes |
| objective | no |
| offer_title | no |
| offer_text | no |
| audience_note | no |
| geography_note | no |
| channel_id | no |
| starts_on, ends_on | yes, dates |
| budget_amount | yes, default 0 |
| destination_type | yes: `FORM`, `EXTERNAL` |
| external_url | required when destination is external; `https` only |
| owner_user_id | yes |
| status | yes: `DRAFT`, `ACTIVE`, `PAUSED`, `COMPLETED`, `CANCELLED` |
| created_by | yes |
| created_at, updated_at | yes |

Approval comments live in the audit log, not in a workflow table.

## Activity

| Field | Required |
| --- | --- |
| id | yes |
| campaign_id | yes |
| title | yes |
| notes | no |
| channel_id | no |
| assignee_user_id | yes |
| due_on | no |
| status | yes: `TODO`, `DOING`, `DONE` |
| completion_note | no |

## Assignment

One row per user per campaign. Created when a person is assigned directly or via an activity.

| Field | Required |
| --- | --- |
| id | yes |
| campaign_id | yes |
| user_id | yes |
| status | yes: `ACTIVE`, `REVOKED` |
| created_at | yes |

Unique on `(campaign_id, user_id)`.

## TrackingLink

One live link per active assignment. A revoked assignment keeps its old link row with status `REVOKED`. A later reassignment inserts a new link.

| Field | Required |
| --- | --- |
| id | yes |
| assignment_id | yes |
| token | yes, unique |
| status | yes: `LIVE`, `REVOKED` |
| created_at | yes |

Tokens are created when the campaign first becomes Active, and when an assignee is added to an already Active campaign.

## Visit

| Field | Required |
| --- | --- |
| id | yes |
| tracking_link_id | yes |
| visited_at | yes |
| user_agent_family | no |
| ip_hash | no |
| dedupe_key | no |

Index `(tracking_link_id, visited_at)`. The 30-minute collapse can be done by looking for an existing row with the same dedupe key and link in that window, or by a unique constraint on `(tracking_link_id, dedupe_key)` if the key itself includes a time bucket. Pick one in implementation and test the "refresh does not double count" case.

## Lead

| Field | Required |
| --- | --- |
| id | yes |
| campaign_id | yes |
| tracking_link_id | no |
| captured_by_user_id | no; empty means the public form |
| owner_user_id | yes |
| name | yes |
| phone | no |
| email | no |
| note | no |
| status | yes: `NEW`, `CONTACTED`, `QUALIFIED`, `WON`, `LOST` |
| won_amount | required when status is `WON` |
| won_on | required when status is `WON` |
| external_ref | no |
| lost_reason | no |
| created_at, updated_at | yes |

At least one of phone or email is required. Index `(campaign_id, created_at)` and `(owner_user_id, created_at)`.

## Expense

| Field | Required |
| --- | --- |
| id | yes |
| campaign_id | yes |
| spent_on | yes |
| amount | yes, greater than 0 |
| category | yes: `ADS`, `PRINT`, `EVENT`, `TRAVEL`, `INCENTIVE`, `OTHER` |
| note | no |
| entered_by | yes |
| created_at | yes |

## Notification

| Field | Required |
| --- | --- |
| id | yes |
| user_id | yes |
| title | yes |
| record_path | yes, an in-app path such as `/campaigns/{id}` |
| read_at | no |
| created_at | yes |

## AuditEvent

| Field | Required |
| --- | --- |
| id | yes |
| at | yes |
| actor_user_id | no; empty for the public form |
| action | yes, a short stable code such as `LEAD_WON_AMOUNT_CHANGED` |
| entity_type | yes |
| entity_id | yes |
| detail | no, short JSON of the old and new values |

## AccessToken

| Field | Required |
| --- | --- |
| id | yes |
| user_id | yes |
| token_hash | yes, unique |
| expires_at | yes |
| last_used_at | yes |
| created_at | yes |

## PasswordResetToken

| Field | Required |
| --- | --- |
| id | yes |
| user_id | yes |
| token_hash | yes |
| expires_at | yes |
| used_at | no |

## What is deliberately not a table

- Initiative, audience segment, promotion, redemption, customer, attribution result, territory tree, incentive rule, integration subscription.

The lead row is enough to answer "who brought this revenue" for the first version. Visits stay in their own table so a later attribution rule can read history without rewriting links that were already printed.
