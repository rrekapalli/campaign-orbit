# Architecture

One deployable service for the API and the desk app, plus a second Angular PWA for the field that calls the same API.

## Stack

| Part | Choice |
| --- | --- |
| Language | Java 25 |
| Service | Spring Boot 4.0 on Spring Framework 7 |
| HTTP | Spring Web MVC (`spring-boot-starter-webmvc`), embedded Tomcat 11, Servlet 6.1 |
| Security | Spring Security, bearer tokens |
| Persistence | Spring Data JPA, PostgreSQL, Flyway |
| Money and time | `BigDecimal` for amounts. Timestamps in UTC (`timestamptz`). Display in the company time zone. |
| Web and tablet | Angular 22 desk PWA, embedded in the jar |
| Phone and tablet | Angular field PWA, its own static host |
| Packaging | The Angular build is copied into the Spring Boot jar and served as static files |

Java 25 is the runtime we compile for. Spring Boot 4 also runs on older LTS releases; this project still sets the compiler release to 25 so the service matches the chosen baseline.

The desk PWA is for admins, managers, viewers, and contributors at a desk. The field PWA is for contributors on a phone or a tablet browser. Campaign editing stays in the desk app.

## Repository layout

```text
campaign-orbit/
├── server/                 Spring Boot service
│   └── src/main/resources/static/    Angular build output, produced by the build
├── web/                    Angular workspace: campaign-orbit and campaign-orbit-mobile
├── deployment/             Proxmox and artifact scripts
└── docs/
```

The service is one Maven module. Domain packages keep the code navigable. They are not separate deployables.

Suggested packages under `com.campaignorbit`:

| Package | Holds |
| --- | --- |
| `org` | Company profile |
| `identity` | Users, teams, passwords, tokens, security |
| `campaign` | Campaigns, activities, assignments, channels |
| `tracking` | Links, visits, public form |
| `lead` | Leads and won amounts |
| `spend` | Expenses |
| `insight` | Dashboard queries |
| `notify` | In-app notifications |
| `audit` | Audit log |

## How the Angular app is embedded

The web build uses `baseHref` `/` and the Angular service worker. Production output is the `browser` folder from the application builder.

On `mvn package` the server build:

1. Runs the web production build (or trusts a CI step that already did).
2. Copies that output to `target/classes/static/`.
3. Produces one jar.

`java -jar` serves both:

| Path | Handler |
| --- | --- |
| `/api/**` | JSON controllers |
| `/t/**`, `/p/**` | Public tracking redirect and lead form |
| `/assets/**`, `/*.js`, `/*.css`, manifest, service worker | Static files |
| Any other GET that accepts HTML | `index.html`, so Angular routes reload |

The forward-to-`index.html` rule must ignore `/api`, `/t`, `/p`, and files that exist on disk. API routes always win over the shell.

Local development can run `ng serve` on its own port and proxy `/api`, `/t`, and `/p` to the service. Production never depends on that proxy. There is one origin, which is what makes the PWA and the API easy to deploy together.

## PWA

The Angular app is installable:

- Web app manifest with name, icons, and `standalone` display.
- Service worker that precaches the shell and the static assets.
- API calls are network-first and are not served from a stale cache as if they were fresh.
- A failed API call shows an offline message. The app does not queue lead writes while offline in this version.

Tablets use the same build. Layout breakpoints are part of the web app, described in the clients document. A tablet does not get a second Angular project.

## Field PWA

The field app is a second Angular project in the same workspace, deployed as static files on its own host. nginx on that host proxies `/api`, `/t`, and `/p` to the API host.

- Phone: top bar, bottom navigation (Today, Share, Lead, Results), one column.
- Width from 800px: navigation rail, with Share and Lead side by side.

It talks only to `/api`. If the network is missing, the screen shows the error and asks the user to retry. The access token stays in `sessionStorage`.

## Request flow

```text
Desk PWA    ─┐
             ├─ HTTPS ─►  nginx ─►  Spring Boot  ─►  PostgreSQL
Field PWA   ─┘              │
                            ├─ static files (the desk PWA, inside the jar)
                            └─ /t/{token}  visit + redirect
```

Public tracking stays inside this process. A visit insert is a single row write and must stay quick. Dashboard totals are SQL queries against the operational tables. A second database, a queue, or a warehouse is not part of this version. If a dashboard query gets slow, the first fix is an index or a summary table in the same database.

## Authentication

Everyday sign-in is Gmail or Outlook through Campaign Orbit's own identity service on the same host, at `/v1`. It does not call the Recfile identity host. The browser stores the apps-auth refresh token in `sessionStorage` and sends the access token as `Authorization: Bearer`. Campaign Orbit checks that token by calling `AUTH_BASE/v1/me` and requiring `app` to be `campaignorbit`, then loads the invited user by email.

The seeded admin can also sign in with email and password. That returns an opaque bearer stored hashed in `access_token`. Invited users do not get a password.

| Client | Where the token lives |
| --- | --- |
| Desk PWA | `sessionStorage` on the desk origin. |
| Field PWA | `sessionStorage` on the field origin. |

CORS allows the desk origin, the field origin, and the local `ng serve` ports. Access for the password token lasts 12 hours of inactivity, sliding while the token is used, and stops at 7 days even if active.

Passwords, when present, use bcrypt.

## Authorisation

Every API method that reads or writes a company record checks the caller's role and, for contributors, that the record is theirs or assigned to them. Checks live in the service layer so a new controller cannot forget them. Identifiers in the URL are not trusted as proof of access.

Public form posts are unauthenticated and may only create a lead for a live token. They cannot read leads.

## Persistence

PostgreSQL is the system of record. Flyway owns schema changes. JPA maps the entities in the domain model.

Conventions:

- Primary keys are UUIDs generated by the application.
- Money columns are `numeric(14,2)`.
- Statuses are stored as strings matching the specification, not as ordinals.
- Personal data columns (name, phone, email, note) are ordinary columns. There is no second store.
- Lists that can grow (visits, leads, audit) are indexed by time and by the foreign key used to filter them.

The logo file can live on the local disk in this version, outside the database, with the path in configuration. Moving it to object storage later does not change the API, which returns the logo as a URL on the same host.

## Configuration

Environment-specific values, not committed secrets:

- Database URL and credentials
- Public base URL, used when rendering links and QR codes
- File location for the logo
- Mail settings, optional, for password reset

Profiles: `dev` and `prod`. Terminate TLS at a reverse proxy or the platform load balancer. The jar listens on one HTTP port behind that proxy.

## Runtime shape

A single instance is enough for the intended size. The service is stateless apart from the database, so a second instance is possible later without sticky sessions. The token table is the session store.

Health: Spring Boot Actuator liveness and readiness. Readiness checks the database. Public tracking and the API share that health signal.

Logs are structured one-line events with a request id. They must not include passwords, tokens, or full phone numbers.

## Boundaries we are keeping

- No message broker. Notifications are rows inserted in the same transaction as the assignment or the lead.
- No microservice split between tracking and campaigns.
- No GraphQL. JSON over HTTP is enough for two clients.
- No server-side rendering of the Angular app. The public lead form can be a small server-rendered page so it works with JavaScript disabled and does not depend on the service worker.
