# ElectroHub — Multi-Tenant Electricity Service Management System

A full-stack application for a service company that does the field work of several electricity providers: customers, meter installation, readings, bills and complaints.
Every provider is a tenant with **its own PostgreSQL schema**, created while the application is running.

**Java 21 · Spring Boot 4 · Spring Security · Hibernate · Flyway · PostgreSQL · React 19 · TypeScript**

ElectroHub is a portfolio project. It runs locally with sample data and is not deployed.

![Provider dashboard](docs/screenshots/provider-dashboard.jpg)

**Contents:** [Problem](#problem-statement) · [Features](#key-features) · [Screenshots](#screenshots) · [Technology](#technology-stack) · [Architecture](#system-architecture) · [Multi-tenancy](#multi-tenant-architecture) ·
[Database](#database-design) · [Security](#authentication-and-authorization) · [Workflows](#application-workflows) · [Frontend](#frontend-architecture) · [Setup](#getting-started) · [Tests](#tests) ·
[Limits](#known-limits) · [Attribution](#attribution)

## Problem statement

Electricity providers need people who install meters, read them every month, create bills and answer complaints. A service company does this for several providers at once. This leads to three problems:

1. All providers use one application, but none may ever see the customers, bills or complaints of another one.
2. A new provider must be able to start without a new installation or manual database work.
3. The company is organised by states, districts, cities and areas. Everybody should see only the own part.

## Key features

| Area | What is implemented |
|---|---|
| Electricity providers | Onboarding with an own schema, rename, activate and deactivate, sales portfolios, invoices to providers |
| Geographical hierarchy | State → district → city → area, each with a head. The company and every provider have their own locations |
| Staff | Registration by invitation with a code that works once, staff lists, disabling accounts |
| Customer management | A CRM agent invites and registers customers, compares the rates of providers and requests meters |
| Workforce | Technicians and billers belong to service areas. Only people of the right area can be chosen for a job |
| Meter installation | Request, assignment, change of the technician, installation with an initial reading |
| Meter reading | One reading per meter and month, private photos, optional location, correction until the bill exists |
| Billing | Exact calculation with `BigDecimal`, one bill per reading, bill by email |
| Complaints | Call centres with assigned areas, three levels, technician visits, history |
| Frontend | 25 business pages, dashboards for 15 roles, phone layout, light and dark theme |

## Screenshots

All pictures come from the running application with the demo data.

| Dashboard of a customer | Electricity bill |
|---|---|
| ![Dashboard of a customer](docs/screenshots/customer-dashboard.jpg) | ![Electricity bill](docs/screenshots/bill-details.jpg) |

| Sending a technician | Meter reading with photo |
|---|---|
| ![Sending a technician](docs/screenshots/assign-technician.jpg) | ![Meter reading with photo](docs/screenshots/photo-upload.jpg) |

| Complaints of a provider | Comparing providers |
|---|---|
| ![Complaints of a provider](docs/screenshots/provider-complaints.jpg) | ![Comparing providers](docs/screenshots/compare-providers.jpg) |

| Dark theme | Phone |
|---|---|
| <img src="docs/screenshots/dark-theme.jpg" alt="Dark theme" width="640"> | <img src="docs/screenshots/mobile-layout.jpg" alt="Phone" width="190"> |

More pictures with explanations: [USER_MANUAL.md](docs/USER_MANUAL.md).

## Technology stack

| Part | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4.0 (Web MVC, Validation, Mail), Spring Security with JWT, Spring Data JPA, Hibernate, Flyway, Maven |
| Database | PostgreSQL, one schema per tenant |
| Frontend | React 19, TypeScript, Vite, Tailwind CSS, shadcn/ui, React Router, Axios, TanStack Query, React Hook Form, Zod |
| API documentation | springdoc-openapi, Swagger UI |
| Tests | JUnit 5, MockMvc and a temporary PostgreSQL; Vitest and React Testing Library |

## System architecture

```mermaid
flowchart LR
  UI["React application"] -->|"REST, JSON, JWT"| JF
  subgraph APP["Spring Boot application"]
    JF["JwtFilter<br/>user and tenant"] --> SC["SecurityConfig<br/>role rules"]
    SC --> CT["Controllers<br/>validation"]
    CT --> SV["Services<br/>business rules, ownership"]
    SV --> RP["Repositories<br/>Spring Data JPA"]
    RP --> CP["Tenant connection provider<br/>search_path"]
  end
  CP --> PUB[("public")]
  CP --> TA[("tenant_sunrise_power")]
  CP --> TB[("tenant_coastal_grid")]
  SV --> PH["Private photo folder"]
  SV --> ML["Email (SMTP, or the log)"]
```

It is one application with clear packages: `platform` for the service company, `tenant` for the providers, `helper` for steps that need both, and `common` for security, configuration and errors.

## Multi-tenant architecture

ElectroHub uses **one database with one schema per tenant**. The same entity and the same query read another table, depending on the tenant of the request.

### How a request finds its schema

```mermaid
sequenceDiagram
  participant B as Browser
  participant F as JwtFilter
  participant R as TenantSchemaResolver
  participant C as TenantContext
  participant S as Service and repository
  participant H as Connection provider
  participant D as PostgreSQL
  B->>F: Request with a signed token (contains tenant_id)
  F->>R: getTenantSchema(tenant_id)
  R-->>F: Schema name, only if the tenant exists and is active
  F->>C: Remember the schema for this thread
  F->>S: Continue
  S->>H: Hibernate asks for a connection
  H->>D: SET search_path TO tenant_a, public
  S->>D: SELECT ... FROM customer
  D-->>B: Only rows of this tenant
  F->>C: Clear in finally
```

| Class | Task |
|---|---|
| [`TenantContext`](src/main/java/com/atharva/electricityservicemanagement/common/config/TenantContext.java) | Keeps the schema of the current thread (`ThreadLocal`) |
| [`TenantSchemaResolver`](src/main/java/com/atharva/electricityservicemanagement/common/config/TenantSchemaResolver.java) | Finds the stored schema name. Refuses unknown and inactive tenants and never falls back to `public` |
| [`CustomCurrentTenantIdentifierResolver`](src/main/java/com/atharva/electricityservicemanagement/common/config/CustomCurrentTenantIdentifierResolver.java) | Tells Hibernate the current schema |
| [`CustomMultiTenantConnectionProvider`](src/main/java/com/atharva/electricityservicemanagement/common/config/CustomMultiTenantConnectionProvider.java) | Sets the `search_path` of every connection, and resets it afterwards |
| [`TenantMigrationService`](src/main/java/com/atharva/electricityservicemanagement/platform/service/TenantMigrationService.java) | Runs the tenant migrations |

### Tenant isolation

- After the login the tenant comes **only from the signed token**. The header `X-TENANT-NAME` is used only before the login, and a logged-in user cannot change the tenant with it.
- The context is cleared after every request, and every connection gets its path again. So neither a thread nor a pooled connection can keep an old tenant.
- A schema name becomes part of SQL, so it may contain only lower case letters, digits and `_`. This is checked before each use.
- Platform users such as billers work for several providers. Services check that they may act for this tenant, and then switch the schema **before** the transaction starts.
- [`TenantIsolationTest`](src/test/java/com/atharva/electricityservicemanagement/TenantIsolationTest.java) covers two tenants, a manipulated header, inactive tenants and parallel requests of two tenants.

### Dynamic tenant onboarding

```mermaid
flowchart TD
  A["Sales or management enters<br/>provider name and contact email"] --> B{"Name free<br/>and valid?"}
  B -- no --> X["Refused, nothing is created"]
  B -- yes --> C["CREATE SCHEMA tenant_name"]
  C --> D["Flyway creates all tables<br/>in the new schema"]
  D --> E["Save the tenant in public"]
  E --> F["Send the invitation<br/>to the contact person (POC)"]
  F --> G["Provider can log in and set up<br/>staff, locations and rates"]
  D -. error .-> U["Undo: delete the tenant row,<br/>drop the new schema"]
  E -. error .-> U
  F -. error .-> U
```

No restart and no manual SQL is needed. Creating a schema is not part of a JPA transaction, so the service undoes the steps itself.

### Migrations with Flyway

| Folder | Runs in | Files |
|---|---|---|
| [`db/migration/platform`](src/main/resources/db/migration/platform) | `public` | V1 to V11 |
| [`db/migration/tenant`](src/main/resources/db/migration/tenant) | Every `tenant_...` schema, each with its own Flyway history | V1 to V13 |

When the application starts, it updates `public` and then **all** tenant schemas, before the web server accepts requests. If one tenant fails, the start stops and names it. Hibernate never changes tables.

## Database design

```mermaid
flowchart TB
  subgraph DB["One PostgreSQL database"]
    subgraph M["public: service company"]
      M1["platform_users, roles, invitations"]
      M2["tenant, portfolio, tenant_billing"]
      M3["state, district, city, area, service_area"]
      M4["master_customer, connection requests"]
    end
    subgraph T1["tenant_sunrise_power"]
      A1["staff, locations, call centres"]
      A2["customers, meters, readings, bills"]
      A3["complaints and history"]
    end
    subgraph T2["tenant_coastal_grid"]
      B1["the same tables, other data"]
    end
  end
  M2 -->|schema_name| T1
  M2 -->|schema_name| T2
```

**Service company (`public`), most important tables**

```mermaid
erDiagram
  PLATFORM_USERS ||--o{ TENANT : "onboards"
  PLATFORM_USERS ||--o{ PORTFOLIO : "sales person"
  TENANT ||--o{ PORTFOLIO : "looked after in"
  TENANT ||--o{ TENANT_BILLING : "receives invoices"
  PLATFORM_USERS ||--o{ STATE : "heads"
  STATE ||--o{ DISTRICT : "has"
  DISTRICT ||--o{ CITY : "has"
  CITY ||--o{ AREA : "has"
  AREA ||--o{ SERVICE_AREA : "served by"
  PLATFORM_USERS ||--o{ SERVICE_AREA : "works in"
  TENANT ||--o{ MASTER_CUSTOMER : "has"
  PLATFORM_USERS ||--o{ MASTER_CUSTOMER : "is customer"
```

**One provider (`tenant_...`), most important tables**

```mermaid
erDiagram
  CUSTOMER ||--o{ CUSTOMER_ADDRESS : "lives at"
  CUSTOMER ||--o{ CUSTOMER_METER_CONNECTION : "requests"
  METER_TYPE ||--o{ CUSTOMER_METER_CONNECTION : "rate and photo rules"
  CUSTOMER_METER_CONNECTION ||--o| CUSTOMER_METER : "becomes"
  CUSTOMER_METER ||--o{ METER_READING : "one per month"
  METER_READING ||--o{ METER_READING_PHOTO : "proved by"
  METER_READING ||--o| BILL : "billed once"
  CUSTOMER_METER ||--o{ COMPLAINT : "about"
  COMPLAINT ||--o{ COMPLAINT_ASSIGNMENT : "technician visits"
  BPO ||--o{ BPO_AREA : "covers"
  TENANT_USERS ||--o{ BPO_AREA : "responsible for"
```

Important rules are in the database too: unique indexes allow one reading per meter and month and one bill per reading.

## Authentication and authorization

- **JWT:** the access token is valid for 15 minutes, the refresh token for 7 days. Only a SHA-256 hash of the refresh token is stored, and a logout removes it.
- **Users are checked on every request.** A disabled user or an inactive provider is refused at once, also with a valid token.
- **Role-based access control:** every address has a role rule in `SecurityConfig`. An address without a rule is closed.
- **Ownership:** the role is not enough. Services also check the record: the head of one city cannot open another city, and a biller reads only meters of the own areas.
- **Login limit:** after 5 wrong passwords the login is blocked for 15 minutes.

| Level | Roles |
|---|---|
| Service company (platform) | Super admin, management, sales, state head, district head, city head, CRM agent, technician, biller |
| Customer (platform login) | Customer |
| Provider (tenant login) | Point of contact (POC), operational head, higher manager, manager, personnel |

Nobody can give somebody a role above the own one. What each role may do is in [PROJECT_STATUS.md](docs/PROJECT_STATUS.md), section 5.

## Application workflows

### Customer, meter and bill

```mermaid
flowchart LR
  A["CRM agent<br/>invites, registers"] --> B["CRM agent<br/>requests a meter"]
  B --> C["City head<br/>sends a technician"]
  C --> D["Technician<br/>installs, initial reading"]
  D --> E["Biller<br/>monthly reading"]
  E --> F["Biller<br/>photos"]
  F --> G["System<br/>one exact bill"]
  G --> H["Customer<br/>email and web page"]
```

- **Assignment:** only technicians with a service area at the address are offered. Area, city, district and state must all match.
- **Reading:** never lower than the previous one. The meter row is locked, so two requests at the same moment cannot create two readings or two bills.
- **Bill:** `units × rate + tax on this amount + fixed charge`, rounded to two decimals. The bill keeps a copy of the rate, so a new price never changes old bills.
- **Email:** sent after the bill is saved. A mail problem cannot remove a bill.

### Complaint

```mermaid
stateDiagram-v2
  [*] --> PENDING: customer reports
  PENDING --> ASSIGNED: call centre sends a technician
  ASSIGNED --> ASSIGNED: other technician
  ASSIGNED --> IN_PROGRESS: technician starts
  ASSIGNED --> FIXED: technician reports
  IN_PROGRESS --> FIXED: technician reports
  FIXED --> RESOLVED: call centre confirms
  FIXED --> ESCALATED: not solved
  FIXED --> ASSIGNED: not solved, sent again
  PENDING --> ESCALATED: next level needed
  ESCALATED --> ASSIGNED: next level sends a technician
  RESOLVED --> [*]
```

The levels are personnel, manager and higher manager. Call centre staff see only complaints of their assigned areas.

## Frontend architecture

One React application serves all roles. [`navigation.ts`](frontend/src/routes/navigation.ts) is the only list of pages: menu, routes and access checks are made from it.

- **Session:** the access token is only in memory. Axios adds it, and after a 401 it refreshes once and repeats the request.
- **Data:** TanStack Query loads and caches. User and tenant are part of every cache key, so data of two providers never mixes.
- **Forms:** React Hook Form with Zod for quick messages. The backend checks everything again.
- **Private photos** are loaded with the token, never by a public address.

## Project structure

```text
src/main/java/com/atharva/electricityservicemanagement/
  common/      security, JWT, tenant context, errors, configuration
  platform/    service company: controller, service, repository, entity, dto
  tenant/      provider: the same layers
  helper/      steps that use platform and tenant data
src/main/resources/db/migration/   platform/ and tenant/ migrations
src/test/                          integration tests
frontend/src/
  api/ auth/ hooks/                requests, session, data loading
  routes/ layouts/ pages/          navigation and pages
  features/ components/            parts of one topic, shared parts
scripts/                           local demo on Windows
docs/                              documentation and screenshots
```

## Getting started

### Prerequisites

JDK 21, PostgreSQL, and Node.js 22.22.2 or newer. The scripts are for Windows PowerShell.

### Quick demo on Windows

The demo uses its own database server and does not touch existing databases.

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\setup.ps1
```

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\start.ps1 -OpenBrowser
```

Once, while the application is running:

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\seed-demo.ps1
```

```powershell
powershell -ExecutionPolicy Bypass -File .\scripts\stop.ps1
```

Accounts for all roles are in [DEMO_ACCOUNTS.md](docs/DEMO_ACCOUNTS.md). Details and troubleshooting: [QUICK_START.md](docs/QUICK_START.md).

### Own database

1. Create an empty database: `CREATE DATABASE electricity;`
2. Copy `.env.example` to `.env` and fill in the values:

| Variable | Meaning |
|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | PostgreSQL connection |
| `JWT_SECRET` | Random text with at least 32 characters |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | First administrator, created only if there are no users |
| `PHOTO_DIRECTORY` | Private folder for meter photos |
| `MAIL_USERNAME`, `MAIL_PASSWORD` | Only for real emails |

3. Start the backend. The tables are created automatically, and emails are printed in the log:

```powershell
.\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=local"
```

4. Start the frontend in the folder `frontend`:

```powershell
npm ci
```

```powershell
npm run dev
```

| | Address |
|---|---|
| Company and customers | `http://localhost:5173/login` |
| Providers | `http://localhost:5173/tenant/login` |
| API | `http://localhost:8080/electrohub/v1` |
| Swagger UI | `http://localhost:8080/electrohub/v1/swagger-ui/index.html` |

## API documentation

139 REST endpoints. Swagger UI shows them while the backend runs. [FRONTEND_API_CONTRACT.md](docs/FRONTEND_API_CONTRACT.md) describes all endpoints, types and errors.

## Tests

```powershell
.\mvnw.cmd clean verify
```

175 integration tests run against a temporary PostgreSQL: access rules, tenant isolation, onboarding with failures, billing and parallel requests. In `frontend`, `npm test` runs 189 tests with a simulated backend.

## Known limits

- No payments, password reset, correction of bills, replacement of meters or price levels.
- The refresh token is in `localStorage`, where injected JavaScript could read it.
- Login limit and photos are local to one running copy of the application.
- Locations of the company and of a provider are matched by name.
- Real email delivery by Gmail and heavy load were not tested.

## Future enhancements

- Refresh token in an `HttpOnly` cookie with CSRF protection
- Link both location trees by ID instead of by name
- Email queue with automatic retries, shared storage for photos
- End-to-end tests in a real browser, continuous integration
- Online payments and price levels

## Attribution

Project by [Atharva Bhatkande](https://github.com/atharvabhatkande). The backend was started in May 2026; the commit history shows its development. The later security and billing work, the React frontend, the tests and the
documentation were developed with the help of an AI coding assistant.

The components in `frontend/src/components/ui` come from [shadcn/ui](https://ui.shadcn.com). All other libraries are listed in `pom.xml` and `frontend/package.json` and have their own licences.
The accounts, companies, addresses and rates in the demo are sample data.
