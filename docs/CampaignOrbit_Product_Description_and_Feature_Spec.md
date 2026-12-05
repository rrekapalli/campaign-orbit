# CampaignOrbit

> The working specification is the numbered set in this folder, starting at [README.md](README.md). This document is the original product idea. The working spec keeps the same promise and narrows the first version to a single-company app.

## Product Description & Feature Specification

**Document type:** Product definition and functional specification\
**Product category:** Marketing execution, campaign management and
attribution platform\
**Working product name:** CampaignOrbit\
**Version:** 1.0\
**Status:** Initial product specification\
**Primary positioning:** Marketing Execution & Intelligence Platform

------------------------------------------------------------------------

## 1. Product Overview

CampaignOrbit is a platform for planning, coordinating, executing and
measuring marketing campaigns across digital channels, field teams,
partners and referral networks.

It connects the complete marketing lifecycle---from defining a business
objective and allocating a budget to coordinating execution,
distributing trackable promotions, capturing leads, attributing
conversions and measuring commercial outcomes.

Unlike tools focused mainly on advertising automation, social media
publishing or customer relationship management, CampaignOrbit is
designed to provide an operational view of marketing execution. It helps
organisations understand not only what campaigns were launched, but also
who executed them, where and how they were distributed, which customer
interactions resulted, and what business outcomes followed.

### Product promise

**Plan. Coordinate. Execute. Measure.**

CampaignOrbit aims to make every campaign, activity, promotion, referral
and resulting conversion traceable to an accountable source.

### Intended customers

-   Small and medium-sized businesses running coordinated marketing
    campaigns.
-   Enterprises with central marketing teams and distributed regional or
    field-sales teams.
-   Franchises, dealers, distributors and partner-led businesses.
-   Agencies managing campaigns and execution for multiple clients.
-   Organisations operating referral, affiliate or ambassador
    programmes.

### Primary users

-   Business owner / administrator
-   Marketing director or head of marketing
-   Campaign manager
-   Regional or territory manager
-   Field-sales or marketing manager
-   Sales representative / field agent
-   Partner, dealer, distributor or affiliate
-   Marketing analyst
-   Finance or incentive approver

------------------------------------------------------------------------

## 2. Product Vision and Objectives

### Vision

Become the operational system of record for marketing campaign execution
and attribution, connecting strategy, people, channels, customer
interactions and business outcomes.

### Product objectives

1.  Centralise campaign planning, approval and execution.
2.  Make campaign ownership and execution responsibilities explicit.
3.  Coordinate centrally managed and locally executed marketing
    activities.
4.  Provide traceable identifiers for promotions, referrals, QR codes
    and campaign links.
5.  Capture leads and customer interactions with their source context.
6.  Attribute conversions to campaigns, activities, channels and
    responsible parties.
7.  Track budgets, expenses, acquisition costs and campaign returns.
8.  Provide timely performance reporting at campaign, channel,
    territory, team and individual levels.
9.  Integrate with existing CRM, sales, commerce and communication
    systems rather than requiring CampaignOrbit to replace them.

### Product principles

-   **Traceability by design:** Important activities and customer
    outcomes should have a recorded source.
-   **Stable identity:** Internal IDs and tracking identifiers must not
    depend on editable names or titles.
-   **Clear accountability:** Every campaign and assigned activity has
    an owner.
-   **Flexible attribution:** Preserve raw touchpoints separately from
    attribution calculations.
-   **Configurable hierarchy:** Organisations can model their own teams,
    territories and partner structures.
-   **Integration-friendly:** Support APIs, webhooks and external
    identifiers.
-   **Privacy-conscious:** Collect only necessary personal data and
    apply role-based access and retention controls.

------------------------------------------------------------------------

## 3. Product Scope

### In scope

-   Organisation and user management
-   Role-based access control
-   Marketing initiatives and campaign management
-   Campaign planning, budgeting and approval workflows
-   Campaign activities and task assignments
-   Marketing channel and audience management
-   Promotional offers and incentive definitions
-   Tracking-code, referral-link and QR-code management
-   Lead capture and source tracking
-   Customer and conversion records or integrations
-   Touchpoint collection and attribution
-   Campaign expenses and performance analytics
-   Notifications, audit history and reporting
-   API and integration framework

### Out of scope for the initial release

-   Full advertising-platform buying and bidding
-   Building a complete CRM or sales-force automation suite
-   Replacing email marketing platforms or social media publishing tools
-   Payment processing and order fulfilment
-   Advanced probabilistic identity resolution
-   Autonomous AI campaign optimisation
-   Payroll processing or automatic commission disbursement

These capabilities may be considered for later releases or provided
through integrations.

------------------------------------------------------------------------

## 4. Core Domain Model and Terminology

CampaignOrbit should use a clear hierarchy. The entities below are
related but should not be collapsed into one generic campaign record.

  -----------------------------------------------------------------------
  Concept                             Definition
  ----------------------------------- -----------------------------------
  Organisation                        A company or business workspace
                                      using CampaignOrbit

  Initiative                          A high-level business or marketing
                                      objective

  Campaign                            A time-bound, measurable marketing
                                      effort

  Campaign activity                   A specific execution unit within a
                                      campaign

  Channel                             The medium through which an
                                      audience is reached

  Audience                            The intended customer or prospect
                                      segment

  Promotion                           An offer, benefit, incentive or
                                      promotional mechanic

  Tracking code                       A unique identifier used to
                                      recognise a source, assignment or
                                      promotion

  Tracking link                       A shareable URL containing or
                                      resolving a tracking identifier

  Touchpoint                          A recorded interaction between a
                                      person and a marketing source

  Lead                                A prospective customer or sales
                                      opportunity

  Customer                            A person or organisation recognised
                                      as a customer

  Conversion                          A desired business outcome, such as
                                      a purchase, signup or booking

  Attribution                         A rule-based allocation of credit
                                      for a conversion

  Expense                             A cost incurred in planning or
                                      executing marketing

  Incentive                           A reward or commission associated
                                      with defined performance
  -----------------------------------------------------------------------

### Recommended hierarchy

``` text
Organisation
└── Initiative
    └── Campaign
        ├── Audience
        ├── Budget
        ├── Campaign Activities
        │   ├── Channel
        │   ├── Owner / Assignees
        │   ├── Territory
        │   └── Deliverables
        ├── Promotions
        │   └── Tracking Codes / Links / QR Codes
        ├── Touchpoints
        ├── Leads
        ├── Conversions
        ├── Expenses
        └── Performance & Attribution
```

A campaign can have multiple activities and channels. A tracking code
can be associated with a campaign, activity, channel, partner or
individual assignment. The system must retain the exact relationship and
its effective dates.

------------------------------------------------------------------------

## 5. Functional Feature Specification

## 5.1 Organisation and Workspace Management

**Purpose:** Provide a secure workspace for each organisation and
support its internal structure.

### Features

-   Create and configure an organisation.
-   Configure organisation name, logo, address, time zone, currency and
    fiscal calendar.
-   Invite users by email or supported identity provider.
-   Create teams, departments, regions, territories and business units.
-   Define reporting relationships and delegated responsibilities.
-   Create partner or external-user accounts with restricted access.
-   Support multiple brands or business units within an organisation
    where enabled.
-   Configure default campaign approval and access policies.

### Requirements

-   Every business record must be scoped to an organisation.
-   Users may belong to one or more teams, subject to permissions.
-   External partners must not see unrelated organisation data.
-   Organisation administrators can deactivate users and revoke
    sessions.
-   Organisation configuration changes must be audited.

## 5.2 User Roles and Access Control

**Purpose:** Ensure users can perform only the actions permitted by
their role and organisational scope.

### Suggested roles

  -----------------------------------------------------------------------
  Role                                Typical permissions
  ----------------------------------- -----------------------------------
  Organisation administrator          Workspace, users, security and
                                      configuration

  Marketing director                  Portfolio visibility, budgets,
                                      approvals and reporting

  Campaign manager                    Create and manage assigned
                                      campaigns

  Regional manager                    Manage campaigns and activities in
                                      assigned territories

  Team manager                        Assign and monitor team activities

  Field representative                View assignments, distribute
                                      promotions and capture leads

  Partner / affiliate                 Access assigned promotions and
                                      referral performance

  Analyst                             Read permitted reporting and export
                                      data

  Finance approver                    Review budgets, expenses and
                                      incentive calculations
  -----------------------------------------------------------------------

### Requirements

-   Implement role-based access control (RBAC).
-   Support data-scope restrictions by organisation, business unit,
    territory, team and campaign.
-   Separate permission to view, create, edit, approve, export and
    delete.
-   Support temporary access and revocation for external participants.
-   Log sensitive access and administrative actions.
-   Avoid relying on frontend-only permission checks; enforce
    authorisation on the server.

## 5.3 Initiative and Campaign Management

**Purpose:** Define the marketing objective and manage the campaign
lifecycle.

### Campaign fields

  -----------------------------------------------------------------------
  Field                               Description
  ----------------------------------- -----------------------------------
  Campaign ID                         Immutable internal identifier

  Campaign code                       Human-readable unique code

  Campaign title                      Display name

  Description                         Purpose and campaign context

  Initiative                          Parent business objective

  Campaign type                       Acquisition, retention, promotion,
                                      event, referral, awareness, etc.

  Objective                           Intended business outcome

  Primary KPI                         Main success measure

  Secondary KPIs                      Supporting measures

  Audience                            Target segment

  Geography                           Country, region, territory or
                                      location

  Start and end dates                 Planned campaign duration

  Planned budget                      Approved or proposed amount

  Owner                               Accountable campaign manager

  Approval status                     Workflow state

  Execution status                    Current operating state

  Tags                                Search and classification labels
  -----------------------------------------------------------------------

### Campaign lifecycle

Recommended states:

1.  Draft
2.  Planning
3.  Pending approval
4.  Approved
5.  Scheduled
6.  Active
7.  Paused
8.  Completed
9.  Under analysis
10. Archived
11. Cancelled

The system should distinguish approval state from execution state. For
example, a campaign may be approved but scheduled to start later.

### Features

-   Create campaigns from scratch or templates.
-   Duplicate campaigns while generating new identifiers.
-   Associate campaigns with one or more initiatives.
-   Define objectives, audiences, KPIs and targets.
-   Set planned dates, budgets and owners.
-   Add supporting documents and creative assets.
-   Configure approval workflows.
-   View campaigns in list, calendar and portfolio views.
-   Record changes to important campaign fields.
-   Prevent accidental edits to closed campaign records; use controlled
    amendments instead.

## 5.4 Campaign Planning and Budget Management

**Purpose:** Plan the work, expected outcomes and financial allocation
before launch.

### Features

-   Define campaign-level budget.
-   Allocate budgets by channel, activity, territory or team.
-   Record planned, committed and actual expenditure.
-   Support multiple currencies where required.
-   Configure approval thresholds.
-   Record expense category, supplier, date, amount and supporting
    reference.
-   Compare budget against actual spend.
-   Track budget utilisation and forecast remaining spend.

### Example budget structure

``` text
Campaign: Hyderabad Acquisition Q1
  Total approved budget: ₹5,00,000
  Digital advertising:   ₹2,00,000
  Field marketing:       ₹1,50,000
  Events:                  ₹1,00,000
  Referral incentives:      ₹50,000
```

CampaignOrbit should distinguish expenditure entered manually from
expenditure imported through advertising, finance or expense
integrations.

## 5.5 Campaign Activity and Work Management

**Purpose:** Break a campaign into executable tasks and assign
responsibility.

### Activity fields

-   Activity ID
-   Activity title and description
-   Parent campaign
-   Activity type
-   Channel
-   Owner and assignees
-   Team and territory
-   Start date and due date
-   Planned cost
-   Target quantity or outcome
-   Status and priority
-   Deliverables and attachments
-   Completion evidence
-   Actual expenditure

### Features

-   Create activities under a campaign.
-   Assign activities to teams, individuals or partners.
-   Support recurring and location-based activities where appropriate.
-   Track task status, due dates and blockers.
-   Capture completion notes and supporting evidence.
-   Record actual outcomes against activity targets.
-   Notify owners about assignments and deadlines.
-   View workloads and execution progress.

### Example

Campaign: Hyderabad Customer Acquisition

-   Activity 1: Conduct a business expo.
-   Activity 2: Distribute referral links through field representatives.
-   Activity 3: Run a WhatsApp outreach programme.
-   Activity 4: Conduct partner onboarding sessions.

## 5.6 Channel and Audience Management

**Purpose:** Standardise the channels and audiences used across
campaigns.

### Suggested channel categories

-   Search advertising
-   Social media advertising
-   Organic social media
-   Email
-   SMS
-   WhatsApp or messaging platforms
-   Website and landing pages
-   Events and exhibitions
-   Field sales
-   Retail and point of sale
-   Dealer and distributor networks
-   Affiliates and partners
-   Customer referrals
-   Print, outdoor and broadcast media

### Features

-   Maintain an organisation-specific channel catalogue.
-   Capture channel-specific configuration and identifiers.
-   Define audience segments and eligibility criteria.
-   Associate audiences with campaigns and activities.
-   Record planned reach and actual reach when data is available.
-   Import audience definitions from approved integrations.

Audience lists should be permission-controlled and subject to applicable
consent, privacy and communication rules.

## 5.7 Promotion and Offer Management

**Purpose:** Define the promotional mechanism used to encourage a
response or conversion.

### Promotion types

-   Percentage discount
-   Fixed-value discount
-   Free trial
-   Cashback or reward
-   Referral benefit
-   Bundle offer
-   Event registration incentive
-   Partner-specific offer
-   Non-financial incentive

### Promotion fields

-   Promotion ID
-   Name and description
-   Parent campaign
-   Offer type and value
-   Eligibility rules
-   Validity period
-   Redemption limit
-   Per-customer limit
-   Applicable products or services
-   Terms and conditions
-   Approval status

### Features

-   Create and approve promotions.
-   Associate a promotion with one or more campaign activities.
-   Configure validity and redemption rules.
-   Generate unique codes or code batches.
-   Allocate codes to representatives, partners, locations or channels.
-   Track issuance, activation, redemption, expiry and revocation.
-   Prevent unauthorised reuse where single-use redemption is required.

A promotion and a tracking code are different entities. One promotion
may have thousands of tracking codes.

## 5.8 Tracking Code, Referral Link and QR Management

**Purpose:** Identify where a customer interaction originated and
preserve the relevant campaign and assignment context.

This is a foundational CampaignOrbit capability.

### Tracking code requirements

Each code should:

-   Have an immutable internal ID.
-   Be unique within the appropriate namespace.
-   Resolve to an organisation and relevant campaign or activity.
-   Optionally identify a channel, partner, representative or
    distribution assignment.
-   Have a status and validity period.
-   Support revocation.
-   Be difficult to guess when it is used as a public referral token.
-   Avoid embedding personal or confidential data.

### Code types

-   Campaign tracking code
-   Activity tracking code
-   Representative referral code
-   Partner or affiliate code
-   Location-specific code
-   Promotion redemption code
-   Event-specific code

### Referral links

-   Generate a short, shareable URL.
-   Resolve the URL to its tracking context.
-   Support configurable landing-page destinations.
-   Capture permitted attribution parameters.
-   Support link expiry or revocation.
-   Record redirects and landing events where lawful and technically
    possible.

### QR codes

-   Generate QR codes for a tracking link or code.
-   Download as common image formats.
-   Support printable campaign assets.
-   Associate QR scans with the corresponding tracking context.
-   Distinguish scans from unique visitors and conversions.

### Important attribution design

Do not use a single promotional code as the entire attribution system.

Store separately:

1.  The tracking identifier.
2.  The campaign/activity/assignment relationship.
3.  The observed interaction.
4.  The resulting lead or customer.
5.  The attribution decision and model.

This enables attribution rules to evolve without changing previously
distributed codes.

## 5.9 Lead Capture and Management

**Purpose:** Record prospective customers and preserve their marketing
source.

### Lead fields

-   Lead ID
-   Organisation or person name, as applicable
-   Contact details, subject to consent and purpose
-   Lead creation date
-   Lead status
-   Lead owner
-   Campaign and activity references
-   Tracking code or referral source
-   Channel and partner references
-   External CRM ID
-   Qualification information
-   Consent and communication preferences

### Lead sources

-   Website forms
-   Referral links
-   QR scans followed by registration
-   Field representative entry
-   Event registration
-   Partner submissions
-   CRM imports
-   API integrations

### Features

-   Create leads through UI, API and approved integrations.
-   Capture tracking context automatically where available.
-   Detect potential duplicate leads.
-   Assign leads to owners or teams.
-   Track lead status and qualification.
-   Record follow-up activities or synchronise with a CRM.
-   Preserve source history when ownership changes.
-   Export leads only for authorised users.

CampaignOrbit should not become a full sales CRM in the first release.
It should maintain enough lead information to support marketing
attribution and integrate with the organisation's CRM.

## 5.10 Customer, Conversion and Revenue Tracking

**Purpose:** Connect marketing activity to actual business outcomes.

### Conversion examples

-   Account registration
-   Trial activation
-   Subscription purchase
-   Product purchase
-   Appointment booking
-   Event attendance
-   Contract signing
-   Renewal
-   Referral completion

### Conversion fields

-   Conversion ID
-   Organisation ID
-   External transaction or order ID
-   Customer reference
-   Conversion type
-   Conversion timestamp
-   Gross revenue
-   Discounts
-   Net revenue
-   Currency
-   Campaign and source context, where known
-   Attribution status

### Features

-   Record conversions through UI, API, webhook or import.
-   Deduplicate using organisation and external transaction identifiers.
-   Associate conversions with customers and leads.
-   Track revenue and conversion value.
-   Support cancellations, refunds and reversals.
-   Maintain an immutable event history with corrections represented as
    new events or adjustments.
-   Integrate with commerce, billing or CRM systems.

## 5.11 Touchpoint and Attribution Engine

**Purpose:** Record marketing interactions and calculate how credit for
conversions should be assigned.

### Touchpoint examples

-   Advertisement click
-   Landing-page visit
-   QR scan
-   Referral-link visit
-   Promotion redemption
-   Event attendance
-   Lead submission
-   Sales representative interaction
-   Email or messaging response

### Touchpoint fields

-   Touchpoint ID
-   Timestamp
-   Organisation
-   Anonymous or known visitor reference
-   Customer or lead reference, if available
-   Campaign, activity and channel references
-   Tracking code or referral token
-   Interaction type
-   Source system
-   Consent and collection context
-   Deduplication key, where applicable

### Attribution models

Initial release:

-   First touch
-   Last touch
-   Referral-source attribution
-   Direct campaign attribution

Later releases:

-   Linear multi-touch
-   Position-based attribution
-   Time-decay attribution
-   Custom weighted attribution

### Essential rules

-   Preserve raw touchpoints independently of calculated attribution.
-   Record which attribution model and version produced each result.
-   Support configurable attribution windows.
-   Distinguish sourced revenue from influenced revenue.
-   Avoid assigning credit when the evidence is insufficient.
-   Handle direct traffic and unknown sources explicitly.
-   Provide an audit trail for attribution changes.
-   Make attribution rules configurable by organisation.

### Suggested attribution outputs

-   Original acquisition source
-   Most recent source before conversion
-   Credited campaign
-   Credited activity
-   Credited channel
-   Referring partner or representative
-   Attribution model
-   Attribution confidence or evidence status

Attribution is a measurement model, not proof of causation. Reports
should make the selected model visible.

## 5.12 Partner, Affiliate and Field-Team Management

**Purpose:** Support distributed marketing execution across internal and
external participants.

### Features

-   Maintain partner and representative profiles.
-   Assign people to teams, regions and territories.
-   Allocate campaigns and activities.
-   Issue unique referral codes and links.
-   Track assigned, distributed and redeemed codes.
-   View leads and conversions generated by each participant.
-   Configure partner-specific targets.
-   Support external partner portals with restricted access.
-   Record onboarding and participation status.

### Incentive management

-   Define eligible performance events.
-   Configure reward rules and calculation periods.
-   Calculate indicative commissions or incentives.
-   Support approval and dispute workflows.
-   Record adjustments and reversals.
-   Export approved calculations to payroll or finance systems.

The initial release should calculate and report incentives rather than
execute payroll or financial payouts.

## 5.13 Analytics and Reporting

**Purpose:** Provide a consolidated view of marketing performance and
business outcomes.

### Standard dashboards

**Executive dashboard** - Active campaigns - Total approved budget -
Actual expenditure - Leads and qualified leads - Customers acquired -
Revenue attributed - Acquisition cost - Campaign return metrics

**Campaign dashboard** - Target versus actual - Reach and impressions,
if available - Leads and conversions - Channel performance - Activity
completion - Budget utilisation - Attribution breakdown

**Team dashboard** - Assigned activities - Completion rates - Leads
generated - Conversions - Revenue attributed - Performance by territory

**Partner and representative dashboard** - Codes and links issued - Link
visits and QR scans - Leads generated - Qualified leads - Conversions -
Revenue - Eligible incentives

### Core metrics and definitions

  -----------------------------------------------------------------------
  Metric                              Suggested calculation
  ----------------------------------- -----------------------------------
  Reach                               Distinct people reached, as
                                      reported by a source

  Impressions                         Total reported ad displays

  Click-through rate                  Clicks / impressions

  Lead conversion rate                Converted leads / eligible leads

  Cost per lead                       Campaign spend / leads

  Customer acquisition cost           Acquisition spend / acquired
                                      customers

  Average order value                 Revenue / orders

  Revenue-to-spend ratio              Attributed revenue / marketing
                                      spend

  Marketing ROI                       (Incremental profit attributable to
                                      marketing - marketing spend) /
                                      marketing spend
  -----------------------------------------------------------------------

Metrics must include a clear denominator, reporting period and
attribution model. Reach and impressions may be unavailable for offline
channels or some integrations.

### Reporting features

-   Filter by date, initiative, campaign, channel, territory, team and
    owner.
-   Compare campaigns and time periods.
-   Drill down from campaign to activity, code, lead and conversion.
-   Export permitted reports to CSV or spreadsheet formats.
-   Schedule report delivery in later releases.
-   Display data freshness and integration status.
-   Support saved report configurations.

## 5.14 Notifications and Workflow

### Notifications

-   Campaign assigned
-   Approval requested
-   Campaign approved or rejected
-   Activity assigned or overdue
-   Budget threshold reached
-   Promotion nearing expiry
-   Tracking code batch generated
-   Lead assigned
-   Conversion recorded
-   Integration failure
-   Campaign target reached

### Workflow requirements

-   Configurable approval stages.
-   Role-based approvers.
-   Comments and rejection reasons.
-   Delegation and escalation rules.
-   Notification preferences.
-   In-app notification centre.
-   Email or messaging notifications through integrations.

## 5.15 Audit, Privacy and Security

### Security requirements

-   Strong authentication and session management.
-   RBAC and organisation-level data isolation.
-   Server-side authorisation for every protected operation.
-   Encryption in transit and at rest.
-   Secure secret and API-key management.
-   Rate limiting and abuse protection for public tracking endpoints.
-   Audit logging for administrative, financial and attribution changes.
-   Backup and recovery procedures.
-   Configurable retention and deletion policies.
-   Monitoring and alerting for suspicious activity.

### Privacy requirements

-   Collect only data necessary for the stated purpose.
-   Record consent or other applicable legal basis where required.
-   Respect communication preferences and opt-outs.
-   Avoid exposing personal information in public URLs or QR codes.
-   Restrict access to customer and lead details.
-   Support applicable data-subject rights and deletion workflows.
-   Define retention policies for anonymous tracking data.
-   Assess applicable Indian DPDP requirements and other relevant
    jurisdictional laws before launch.

------------------------------------------------------------------------

## 6. User Journeys

## 6.1 Marketing Manager: Create and Launch a Campaign

1.  Sign in and open the campaign workspace.
2.  Create an initiative or select an existing one.
3.  Create a campaign and define its objective.
4.  Select target audience, geography and channels.
5.  Define KPIs, targets, dates and budget.
6.  Create campaign activities.
7.  Assign activities to teams, representatives or partners.
8.  Define promotions and generate tracking codes or links.
9.  Submit the campaign for approval.
10. On approval, schedule or activate the campaign.
11. Monitor execution and performance.
12. Complete the campaign and review results.

## 6.2 Regional Manager: Coordinate Execution

1.  View campaigns assigned to the region.
2.  Review assigned targets and budget.
3.  Allocate activities to local teams.
4.  Distribute tracking links, codes and QR assets.
5.  Monitor activity progress.
6.  Review leads and conversions.
7.  Resolve execution issues.
8.  Submit regional performance results.

## 6.3 Field Representative: Promote and Capture Leads

1.  Sign in to the mobile-friendly interface.
2.  View assigned campaigns and activities.
3.  Open assigned promotional material.
4.  Share a personal referral link or QR code.
5.  Register a lead when appropriate.
6.  Capture consent and relevant lead information.
7.  Review activity status and permitted performance metrics.
8.  Submit completion evidence or notes.

## 6.4 Customer: Respond to a Promotion

1.  Receive a link, QR code or promotional code.
2.  Open the campaign landing page.
3.  The system resolves the tracking identifier.
4.  A permitted interaction is recorded.
5.  The customer submits a form, registers or purchases.
6.  The conversion is received by CampaignOrbit or an integrated system.
7.  The attribution engine evaluates the available source history.
8.  Campaign and participant dashboards update.

## 6.5 Analyst: Evaluate Campaign Results

1.  Select a reporting period and campaign.
2.  Review budget and actual spend.
3.  Compare channels and activities.
4.  Examine lead and conversion funnels.
5.  Drill into campaign attribution.
6.  Compare first-touch and last-touch results.
7.  Review revenue and acquisition costs.
8.  Export the analysis.

------------------------------------------------------------------------

## 7. Proposed Application Navigation

A suggested desktop navigation structure:

``` text
CampaignOrbit
│
├── Overview
│   ├── Executive Dashboard
│   ├── My Tasks
│   └── Notifications
│
├── Planning
│   ├── Initiatives
│   ├── Campaigns
│   ├── Campaign Calendar
│   ├── Audiences
│   └── Budgets
│
├── Execution
│   ├── Activities
│   ├── Teams
│   ├── Territories
│   ├── Partners
│   └── Field Operations
│
├── Promotions
│   ├── Offers
│   ├── Tracking Codes
│   ├── Referral Links
│   ├── QR Codes
│   └── Redemption
│
├── Customers
│   ├── Leads
│   ├── Customers
│   ├── Touchpoints
│   └── Conversions
│
├── Intelligence
│   ├── Campaign Analytics
│   ├── Channel Analytics
│   ├── Attribution
│   ├── Team Performance
│   ├── Partner Performance
│   └── ROI Reports
│
└── Administration
    ├── Organisation
    ├── Users and Roles
    ├── Workflow Configuration
    ├── Integrations
    ├── Audit Logs
    └── Settings
```

Mobile navigation should prioritise assigned activities, campaign
assets, referral sharing, lead capture and personal performance.

------------------------------------------------------------------------

## 8. Suggested Technical Architecture

The platform should be designed as a modular, API-first SaaS
application.

### Logical components

``` mermaid
flowchart TB
    U[Web Application] --> API[API Gateway / Backend]
    M[Mobile Web / PWA] --> API
    EXT[External Systems] --> INT[Integration Layer]
    INT --> API

    API --> IAM[Identity and Access]
    API --> CAMP[Campaign Management]
    API --> EXEC[Execution Management]
    API --> PROMO[Promotion and Tracking]
    API --> LEAD[Lead and Customer]
    API --> ATTR[Attribution Engine]
    API --> ANA[Analytics and Reporting]
    API --> NOTIF[Notification Service]

    CAMP --> DB[(Operational Database)]
    EXEC --> DB
    PROMO --> DB
    LEAD --> DB
    ATTR --> DB
    IAM --> DB

    API --> BUS[Event Bus]
    BUS --> ATTR
    BUS --> ANA
    BUS --> NOTIF

    ANA --> DWH[(Analytics Store)]
    INT <--> CRM[CRM / Sales / Commerce]
    INT <--> ADS[Advertising Platforms]
    INT <--> MSG[Email / SMS / Messaging]
```

### Architectural recommendations

-   Keep the initial application modular rather than splitting every
    domain into microservices.
-   Separate public tracking endpoints from authenticated administrative
    APIs.
-   Use an event-driven design for conversion ingestion, attribution
    recalculation and analytics updates.
-   Make event processing idempotent.
-   Maintain an operational data store and introduce a separate
    analytical store when scale warrants it.
-   Use a transactional outbox pattern when publishing domain events
    from database transactions.
-   Version external APIs and event schemas.
-   Support asynchronous imports and exports.
-   Store raw source events with provenance and processing status.

### Suggested technology choices

These are illustrative choices, not mandatory dependencies:

  Layer                  Suggested technology
  ---------------------- ---------------------------------------------------------
  Web frontend           Angular
  Mobile experience      Responsive PWA initially
  Backend                Java and Spring Boot
  Operational database   PostgreSQL
  Event streaming        Kafka, when justified by volume
  Analytics              PostgreSQL initially; dedicated analytical engine later
  Cache                  Redis, where needed
  Authentication         OIDC-compatible identity provider
  Object storage         S3-compatible or cloud object storage
  Observability          OpenTelemetry-compatible stack
  Deployment             Containers on a managed platform or Kubernetes

The initial product should optimise for correctness, auditability and a
maintainable deployment footprint rather than premature infrastructure
complexity.

------------------------------------------------------------------------

## 9. Conceptual Data Model

The following is a domain-level starting point, not a final physical
database schema.

``` mermaid
erDiagram
    ORGANISATION ||--o{ USER : contains
    ORGANISATION ||--o{ INITIATIVE : owns
    INITIATIVE ||--o{ CAMPAIGN : contains
    CAMPAIGN ||--o{ CAMPAIGN_ACTIVITY : contains
    CAMPAIGN ||--o{ PROMOTION : offers
    CAMPAIGN_ACTIVITY ||--o{ TRACKING_CODE : uses
    PROMOTION ||--o{ TRACKING_CODE : identifies
    USER ||--o{ CAMPAIGN_ASSIGNMENT : receives
    CAMPAIGN_ACTIVITY ||--o{ CAMPAIGN_ASSIGNMENT : assigns
    TRACKING_CODE ||--o{ TOUCHPOINT : generates
    CAMPAIGN ||--o{ LEAD : sources
    LEAD ||--o{ CONVERSION : converts
    CUSTOMER ||--o{ CONVERSION : makes
    TOUCHPOINT ||--o{ ATTRIBUTION : contributes
    CONVERSION ||--o{ ATTRIBUTION : receives
    CAMPAIGN ||--o{ CAMPAIGN_EXPENSE : incurs

    ORGANISATION {
      uuid id PK
      string name
      string default_currency
    }
    USER {
      uuid id PK
      uuid organisation_id FK
      string status
    }
    INITIATIVE {
      uuid id PK
      uuid organisation_id FK
      string title
    }
    CAMPAIGN {
      uuid id PK
      uuid initiative_id FK
      string campaign_code
      string title
      string status
    }
    CAMPAIGN_ACTIVITY {
      uuid id PK
      uuid campaign_id FK
      string title
      string status
    }
    PROMOTION {
      uuid id PK
      uuid campaign_id FK
      string promotion_type
    }
    TRACKING_CODE {
      uuid id PK
      uuid campaign_activity_id FK
      string token
      string status
    }
    CAMPAIGN_ASSIGNMENT {
      uuid id PK
      uuid campaign_activity_id FK
      uuid user_id FK
    }
    TOUCHPOINT {
      uuid id PK
      uuid tracking_code_id FK
      datetime occurred_at
      string event_type
    }
    LEAD {
      uuid id PK
      uuid campaign_id FK
      string status
    }
    CUSTOMER {
      uuid id PK
      uuid organisation_id FK
    }
    CONVERSION {
      uuid id PK
      uuid customer_id FK
      uuid lead_id FK
      decimal revenue
    }
    ATTRIBUTION {
      uuid id PK
      uuid conversion_id FK
      uuid touchpoint_id FK
      string model
      decimal credit
    }
    CAMPAIGN_EXPENSE {
      uuid id PK
      uuid campaign_id FK
      decimal amount
      string currency
    }
```

### Data design considerations

-   Use UUIDs or another robust immutable identifier for internal
    records.
-   Use separate human-readable campaign codes for convenience.
-   Enforce organisation scoping on all relevant entities.
-   Define unique constraints for external event and transaction IDs
    within their source context.
-   Store timestamps in UTC and render in the organisation or user's
    configured time zone.
-   Use decimal types for money, never floating-point types.
-   Keep financial and attribution adjustments auditable.
-   Avoid hard deletion of records needed for financial or audit
    history; use retention-aware archival and deletion workflows.
-   Model code assignment history so reassignment does not rewrite past
    attribution.

------------------------------------------------------------------------

## 10. Non-Functional Requirements

Initial targets should be validated against expected tenant count, event
volume and hosting budget.

  -----------------------------------------------------------------------
  Area                                Initial target or requirement
  ----------------------------------- -----------------------------------
  Availability                        Target 99.5% monthly for initial
                                      production service

  API response                        Target p95 below 500 ms for
                                      ordinary non-analytical API
                                      requests

  Tracking endpoint                   Low-latency response with
                                      asynchronous event processing

  Scalability                         Horizontal scaling of stateless
                                      application components

  Data isolation                      Strict organisation-level isolation

  Security                            Encryption in transit and at rest,
                                      RBAC, audit logs

  Reliability                         Idempotent ingestion and retryable
                                      background processing

  Backup                              Automated backups and tested
                                      restoration

  Observability                       Structured logs, metrics, traces
                                      and alerting

  Accessibility                       Responsive and accessible core
                                      workflows

  Internationalisation                Time zones, currencies and
                                      locale-aware formatting

  Data export                         Controlled export of authorised
                                      organisation data
  -----------------------------------------------------------------------

These are proposed service objectives, not existing performance
guarantees.

------------------------------------------------------------------------

## 11. MVP Scope and Release Roadmap

The first release should validate the central proposition: organisations
can define campaigns, assign execution, distribute traceable
identifiers, capture leads and measure conversions.

### MVP --- Foundation

1.  Organisation, users and roles.
2.  Campaign and initiative management.
3.  Campaign activities and assignments.
4.  Channel catalogue.
5.  Promotion definitions.
6.  Tracking-code and referral-link generation.
7.  Basic QR-code generation.
8.  Lead capture with source context.
9.  Conversion ingestion through API and manual entry.
10. First-touch and last-touch attribution.
11. Basic campaign and team dashboards.
12. Audit history and CSV export.

### Release 2 --- Operational depth

-   Approval workflows.
-   Partner and affiliate portal.
-   Territory and field-team management.
-   Expense and budget tracking.
-   Promotion redemption controls.
-   Incentive calculation.
-   CRM and commerce integrations.
-   Email and messaging notifications.
-   Advanced campaign comparisons.

### Release 3 --- Intelligence

-   Multi-touch attribution.
-   Advanced funnel analysis.
-   Campaign forecasting.
-   Channel recommendations.
-   Anomaly detection.
-   Automated performance summaries.
-   AI-assisted campaign planning.
-   Cross-campaign customer journey analytics.

### MVP acceptance criteria

The MVP should not be considered complete until:

-   An administrator can create an organisation and invite users.
-   An authorised campaign manager can create and submit a campaign.
-   An approver can approve or reject it.
-   A manager can create activities and assign users.
-   A user can receive a unique tracking link or code.
-   A public interaction can be recorded against the correct tracking
    context.
-   A lead can be created with its available source information.
-   A conversion can be ingested without duplication.
-   The selected attribution model produces reproducible results.
-   Campaign and team dashboards reflect recorded outcomes.
-   Users cannot access records outside their permitted scope.
-   Important changes and attribution decisions are auditable.

------------------------------------------------------------------------

## 12. Key Risks and Design Decisions

  -----------------------------------------------------------------------
  Risk or question                    Recommended approach
  ----------------------------------- -----------------------------------
  Duplicate or shared referral links  Preserve the code's owner and
                                      assignment history; distinguish
                                      sharing from original issuance

  Customers use multiple devices      Support consent-aware identity
                                      resolution; do not assume anonymous
                                      visitors can always be matched

  Attribution disputes                Retain raw touchpoints, model
                                      version and calculation evidence

  Duplicate conversions               Use idempotency keys and external
                                      transaction identifiers

  QR scans mistaken for customers     Report scans, visitors, leads and
                                      conversions as separate metrics

  Offline campaigns have limited      Support manual source capture,
  tracking                            event codes and
                                      representative-assisted
                                      registration

  Promotions abused or leaked         Use expiry, redemption limits,
                                      revocation and server-side
                                      validation

  Revenue overstated                  Account for refunds, cancellations,
                                      taxes and currency

  Complex organisation structures     Use configurable teams, territories
                                      and scopes

  Scope expansion into CRM            Integrate with CRM platforms rather
                                      than rebuilding all sales workflows
  -----------------------------------------------------------------------

### Decisions to settle before detailed implementation

1.  Whether CampaignOrbit targets SMBs, enterprises or both at launch.
2.  Whether the first release is single-brand or multi-brand.
3.  Whether partners receive a dedicated portal in the MVP.
4.  Which CRM and commerce integrations are essential.
5.  Which conversion types are supported initially.
6.  Whether incentives are informational or approval-ready in the MVP.
7.  Required hosting regions, privacy jurisdictions and retention
    periods.
8.  Initial campaign and touchpoint volume assumptions.

------------------------------------------------------------------------

## 13. Success Metrics for CampaignOrbit Itself

CampaignOrbit should measure its own product adoption and value.

### Product adoption

-   Number of active organisations.
-   Number of active campaign managers.
-   Campaigns created per organisation.
-   Percentage of campaigns with defined targets.
-   Percentage of campaigns with assigned activities.
-   Monthly active users by role.

### Execution effectiveness

-   Percentage of activities completed on time.
-   Percentage of issued tracking codes used.
-   Lead capture completion rate.
-   Conversion ingestion success rate.
-   Percentage of conversions with usable source attribution.

### Customer value

-   Reduction in manual campaign reporting effort.
-   Improvement in source visibility.
-   Time taken to identify underperforming activities.
-   Percentage of customers using team or partner performance reporting.
-   Customer retention and expansion.

------------------------------------------------------------------------

## 14. Final Product Positioning

### Product name

**CampaignOrbit**

### Category

Marketing Execution & Intelligence Platform

### Short description

CampaignOrbit helps businesses plan, coordinate, execute and measure
marketing campaigns across digital channels, field teams, partners and
referral networks. It connects campaign activities and promotional
distribution to leads, customer conversions and revenue through
traceable tracking and attribution.

### Extended description

CampaignOrbit provides a unified workspace for marketing teams to manage
the complete campaign lifecycle. Organisations can define initiatives,
create campaigns, allocate budgets, assign activities, coordinate
internal teams and external partners, and distribute unique tracking
links, codes and QR assets.

As prospects interact with campaigns, CampaignOrbit captures available
touchpoints, connects leads and conversions to their sources, and
calculates attribution using configurable models. Managers can analyse
campaign performance by channel, activity, territory, team,
representative and partner, with visibility into expenditure,
acquisition costs and revenue outcomes.

The platform is designed for organisations that need to connect
marketing strategy with real-world execution and measurable business
results.

### Tagline

**Plan. Coordinate. Execute. Measure.**

### Core differentiator

**CampaignOrbit connects every campaign to the people executing it, the
channels distributing it, the customers responding to it and the
business outcomes it generates.**

------------------------------------------------------------------------

*End of specification. This document is a product-planning baseline;
detailed user stories, API contracts, wireframes, security threat
modelling and a physical database schema should be produced during
solution design.*
