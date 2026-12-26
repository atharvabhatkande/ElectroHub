# Project Status

What works, who may do what, known limits, all endpoints, test results, and how to update an existing database.

## 1. Summary

| | |
|---|---|
| Business pages | 25, plus dashboards, profile, login and registration pages |
| Roles | 15, each with its own menu, dashboard and rights |
| Endpoints | 139 |
| Backend tests | 175 of 175 passed (26 December 2026, JDK 21) |
| Frontend tests | 189 of 189 passed, with a simulated backend. Type check, ESLint and production build passed |
| Known open bugs | None |

Not part of the project: payments, technician time slots (tables without a feature), password reset, correction of bills, replacement of meters.
Not tested: real Gmail delivery, heavy load, several running copies, other browsers than Chromium, screen readers.

## 2. Technology

| Item | Version |
|---|---|
| Java | 21 (`pom.xml`); built and tested with JDK 21.0.11 |
| Spring Boot | 4.0.6 (Web MVC, Data JPA, Security, Validation, Mail, Flyway) |
| Database | PostgreSQL, schema per tenant |
| JWT | jjwt 0.11.5 |
| API docs | springdoc 2.8.6; Swagger UI and `/v3/api-docs` both respond |
| Tests | JUnit 5, MockMvc, `io.zonky.test:embedded-postgres` 2.2.3 (test scope only) |
| External integrations | Gmail SMTP only. The `local` profile prints emails in the console instead |
| Frontend | React 19.3, TypeScript 6.0, Vite 8.4, Tailwind CSS 4.3. All versions in section 10 |

## 3. Module status

| Module | Status | Notes |
|---|---|---|
| Platform login and registration | Complete | Login, refresh, logout, registration by invitation |
| Master administration | Complete | The first `SUPER_ADMIN` comes from `ADMIN_EMAIL` and `ADMIN_PASSWORD`. It has the same endpoints as `MANAGEMENT` |
| Current user | Complete | `/platform/me` and `/tenant/me`. New users give their name when they register; older users can add it with `PATCH` |
| Tenant onboarding | Complete | Safe names, and a failed onboarding is undone |
| Invitations | Complete | Codes work once; who may invite whom is enforced; open invitations can be listed |
| Platform geography | Complete | State, district, city, area: create, read, assign head. Invited heads are linked when they register. No rename or delete |
| Staff management | Complete | Invite, list, filter, view, disable and enable (Management). Roles cannot be changed |
| Tenant staff | Complete | Invite, list, filter, view, disable and enable (operational head and POC) |
| Portfolio management | Complete | Active assignments decide which tenants Sales can see |
| Service areas | Mostly complete | Ownership and role are checked, duplicates refused. No update or delete |
| Tenant billing (invoicing providers) | Complete | Separate from customer bills. Management only. The amount must be positive and the due date in the future |
| Tenant login and registration | Complete | Needs the `X-TENANT-NAME` header before login |
| Tenant geography | Mostly complete | Operational head writes, all tenant staff read |
| Meter types and rates | Complete | One rate per unit, a fixed charge and photo rules. No slabs or price history; bills keep their own copy |
| CRM / customers | Mostly complete | Register, list, search, view, update name and mobile number. One address per customer. The active flag is shown but cannot be changed |
| Meter connection and installation | Complete | Request, assign, reassign, install with initial reading, list of assigned work. No history of reassignments. Meters cannot be replaced or reset, and their status cannot be changed |
| Meter reading | Complete | One per meter and calendar month, history, correction of the latest unbilled reading, photos in a local folder, optional location of the biller |
| Customer billing | Complete | Bill, details, history, filters by meter, month and status. Emailed to the customer after creation, can be sent again. A bill cannot be corrected or cancelled |
| Customer services | Mostly complete | Own profile, meters, bills and complaints |
| Complaints | Complete | Register, assign, reassign, fix, escalate, resolve, with history. Needs an installed meter. Call centre roles work only in their assigned areas. No categories, they are not in the database |
| BPO / call centres | Complete (minimum) | One per state; the operational head assigns areas to each staff member. No telephony, queues or time limits |
| Workforce slots | Missing | Tables `time_slot`, `available_slots`, `slot_booking`; no entities or endpoints |
| Payments | Outside the scope | Only a `PAID` status and a `paid_at` column exist; nothing sets them. |

## 4. Database

**`public` schema**: 17 tables plus Flyway history, from 11 migrations.
`platform_users`, `platform_users_roles`, `refresh_token`, `invitation`, `tenant`, `tenant_billing`,
`portfolio`, `state`, `district`, `city`, `area`, `service_area`, `master_customer`,
`customer_meter_connection_request`, `time_slot`, `available_slots`, `slot_booking`.

**Each `tenant_<name>` schema**: 20 tables plus Flyway history, from 13 migrations.
`tenant_users`, `tenant_users_roles`, `tenant_refresh_token`, `tenant_invitation`, `tenant_state`,
`tenant_district`, `tenant_city`, `tenant_area`, `customer`, `customer_address`, `meter_type`,
`customer_meter_connection`, `customer_meter`, `meter_reading`, `meter_reading_photo`, `bill`, `bpo`,
`bpo_area`, `complaint`, `complaint_assignment`.

Weak points (from code):

- The rules for readings and bills (tenant V10) apply to new rows. Older invalid rows are kept and cannot be billed.
- Money is `NUMERIC` since V10. Old bills keep all their decimals; new ones have two.
- Geography exists twice (platform and tenant) and is matched by **name**: area, city, district and state must
  all be equal. A different spelling in the tenant hides its customers from the city head and the biller.
- `bill_status` and `complaint_status` are stored as numbers, so new enum values must be added at the end.

## 5. Roles and rights

Platform (`platform/enums/RoleType.java`): `SUPER_ADMIN`, `MANAGEMENT`, `SALES`, `STATE_HEAD`,
`DISTRICT_HEAD`, `CITY_HEAD`, `CRM_AGENT`, `TECHNICIAN`, `BILLER`, `CUSTOMER`, `POC`.

Tenant (`tenant/enums/RoleType.java`): `POC`, `OPERATIONAL_HEAD`, `HIGHER_MANAGER`, `MANAGER`, `PERSONNEL`.

A senior role also receives the roles below it at registration. `MANAGEMENT` gets everything down to
`CUSTOMER`, so "requires CITY_HEAD" really means "CITY_HEAD or above". `CRM_AGENT`, `TECHNICIAN`, `BILLER`
and `CUSTOMER` get only themselves. The code that limits locations uses the **highest** role of the user.

**What each role can do.** ✓ yes, *own* only own places, providers, customers or work, *read* cannot change, - no. Checked with requests for all 15 roles and in the browser.

| Service company | Super admin, Management | Sales | State, District head | City head | CRM agent | Technician | Biller | Customer |
|---|---|---|---|---|---|---|---|---|
| Staff list | ✓ | - | own | own | - | - | - | - |
| Disable accounts | ✓ (lower roles) | - | - | - | - | - | - | - |
| Invite | lower roles, POC | lower roles, POC | lower roles | lower roles | customers | - | - | - |
| Locations | ✓, adds states | - (page) | own, add the next level | own, adds areas | - | - | - | - |
| Service areas | ✓ | - (page) | own | own | - | - | - | - |
| Providers | ✓ | own | - | - | - | - | - | - |
| Portfolios | ✓ | read | - | - | - | - | - | - |
| Provider invoices | ✓ | - | - | - | - | - | - | - |
| Customers | ✓ | own | own | own | own | - | - | - |
| Compare providers | - (page) | - (page) | - (page) | - (page) | ✓ | - | - | - |
| Send technicians to installations | - (only own city) | - | - | own | - | - | - | - |
| Install meters, fix complaints | - | - | - | - | - | own | - | - |
| Readings, photos, bills | - | - | - | - | - | - | own | read own bills |
| Report complaints | - | - | - | - | - | - | - | own |

"- (page)": the menu does not offer it, because it is not their work. The address of the backend accepts senior roles, but limited to their own places or providers. Field work endpoints accept
senior roles too and return empty lists or 404, because they have no own work, areas or meters.

| Provider | POC, Operational head | Higher manager, Manager, Personnel |
|---|---|---|
| Staff, invitations, locations, meter types, call centres | ✓ (only the POC invites an operational head) | - |
| Customers, bills | read | read |
| Complaints | All | Only assigned areas, and only at their level or below |

## 6. Security

| Topic | How it is solved |
|---|---|
| Passwords, refresh tokens, invitation codes | BCrypt; only a SHA-256 hash of the refresh token is stored; codes work once |
| Tokens | Access token 15 minutes, refresh token 7 days. Expired, revoked and foreign tokens are refused |
| Disabled users, inactive providers | Refused on every request, also with a valid token |
| Roles | Every address has a rule in `SecurityConfig`. An address without a rule is closed |
| Ownership | Services compare the record with the user: location, provider, customer, technician, biller |
| Tenant isolation | The provider comes from the signed token. The header `X-TENANT-NAME` counts only before the login |
| SQL injection through schema names | Only lower case letters, digits and `_`, checked again before each use |
| Login | 429 after 5 failed attempts for one user name from one address, for 15 minutes |
| Photos | No public address, type read from the content, 5 MB limit, other areas get 403 or 404 |
| CORS | Only `FRONTEND_URL` |
| Errors and logs | No SQL or Java details for the client. No tokens or passwords in the log. With the profile `local` the log contains the printed emails with invitation codes, so never use this profile on a server |
| Demo | Listens only on this computer, own database server, random database password and JWT secret |

The application is **not** ready for production. For real use it needs at least an `HttpOnly` cookie for the refresh token, a shared login limit, shared photo storage with a virus scan, HTTPS and an external security test.

Known limits that remain:

- One refresh token per user. Logging in on a second device ends the first session's refresh.
- An access token stays valid until it expires, up to 15 minutes after logout. Disabling the user works immediately.
- The login limit is kept in memory: it is lost at a restart and not shared between several running copies. It counts per user name **and** address, so it does not stop somebody who tries one password with many accounts. Behind a proxy, all users would have the same address.
- Meter photos are normal files. If the photo folder is inside a synchronised folder such as OneDrive, they are uploaded there too.
  Set `PHOTO_DIRECTORY` to a folder outside it.
- CRM agents can register customers with every active tenant and read its rates and locations, which they need for comparing providers. They see only customers they added or invited.
- Every staff member of a provider sees all its customers and bills. Only complaints are limited to areas. This is intended.
- Nobody can disable a POC, because no tenant role is above it. People of equal rank cannot disable each other, so the last administrator always stays.
- A head who looks at a staff member sees all locations of that person, also those outside the head's own area.

## 7. Known functional limits

- One rate per meter type: no price levels and no price history. Old bills keep their own copy of the rate.
- A bill cannot be corrected or cancelled, and a meter cannot be replaced.
- One address per customer. Locations cannot be renamed or deleted.
- Changes of technicians are kept for complaints, but not for installations.
- The tables `time_slot`, `available_slots` and `slot_booking` exist without a feature.

## 8. API inventory

139 endpoints, all under `/electrohub/v1`. "Role" is what is **actually enforced**, and includes senior
roles that inherit it. A URL without a rule is refused (`denyAll`). Fields, types and examples are in [FRONTEND_API_CONTRACT.md](FRONTEND_API_CONTRACT.md).

### Platform (88)

| Method and path | Role |
|---|---|
| POST `/platform/auth/register`, `/login`, `/logout`, `/refresh` | Public |
| GET, PATCH `/platform/me` (PATCH changes the name) | Every platform user |
| GET `/platform/providers` | Every platform user. Customers see only their own providers |
| PATCH `/platform/staff/{id}/status` | MANAGEMENT, only for people below them |
| GET `/platform/staff` (filters `role`, `stateId`, `districtId`, `cityId`), `/platform/staff/{id}` | CITY_HEAD, except SALES. Heads see only their own staff |
| POST `/platform/invite` | CRM_AGENT |
| GET `/platform/invite` | CRM_AGENT. Management sees all, others their own |
| POST `/platform/tenant/onboard` | SALES |
| GET `/platform/tenant/page/{pageNo}`, `/platform/tenant/{tenantId}` | SALES |
| PATCH `/platform/tenant/{tenantId}` | SALES |
| POST `/platform/portfolio`; PATCH `/platform/portfolio/{id}` | MANAGEMENT |
| GET `/platform/portfolio`, `/platform/portfolio/{id}` | SALES |
| POST `/platform/tenant-billing` | MANAGEMENT |
| GET `/platform/tenant-billing/tenant/{tenantId}/page/{pageNo}`, `/platform/tenant-billing/page/{pageNo}` | MANAGEMENT |
| PATCH `/platform/tenant-billing/status/{billingId}` | MANAGEMENT |
| POST `/platform/state`; PATCH `/platform/state/{id}/assign/state-head` | MANAGEMENT |
| GET `/platform/state` | STATE_HEAD |
| GET `/platform/state/{id}` | STATE_HEAD |
| POST `/platform/district`; PATCH `/platform/district/{id}/assign/district-head` | STATE_HEAD |
| GET `/platform/district/state/{stateId}` | STATE_HEAD |
| GET `/platform/district`, `/platform/district/{id}` | DISTRICT_HEAD |
| POST `/platform/city`; PATCH `/platform/city/{id}/assign/city-head` | DISTRICT_HEAD |
| GET `/platform/city/state/{stateId}/page/{pageNo}` | STATE_HEAD |
| GET `/platform/city`, `/platform/city/{id}` | CITY_HEAD |
| GET `/platform/city/district/{districtId}/page/{pageNo}` | DISTRICT_HEAD |
| POST `/platform/area` | CITY_HEAD |
| GET `/platform/area/city/{cityId}/page/{pageNo}` | CITY_HEAD |
| GET `/platform/area/district/{districtId}/page/{pageNo}` | DISTRICT_HEAD |
| GET `/platform/area/state/{stateId}/page/{pageNo}` | STATE_HEAD |
| GET `/platform/area`, `/platform/area/{id}` | CITY_HEAD |
| POST `/platform/service-area`; GET `/platform/service-area`, `/{id}`, `/city/{cityId}/page/{pageNo}`, `/employee/{serviceType}/area/{areaId}` | CITY_HEAD |
| GET `/platform/service-area/district/{districtId}/page/{pageNo}` | DISTRICT_HEAD |
| GET `/platform/service-area/state/{stateId}/page/{pageNo}` | STATE_HEAD |
| GET `/platform/city-head`, `/all`, `/area`, `/assigned`; POST, PATCH `/platform/city-head/assign/technician` (PATCH sends another one) | CITY_HEAD |
| POST `/platform/crm/customer/on-board`, `/platform/crm/meter-connection`; GET `/platform/crm/tenant/meter-details`, `/platform/crm/tenant/locations` | CRM_AGENT |
| GET `/platform/crm/customer` (filters `search`, `cityId`, `areaId`); GET, PATCH `/platform/crm/customer/{id}` | CRM_AGENT. Only permitted customers |
| GET `/platform/technician/complaints`; PATCH `/platform/technician/complaints/{id}` | TECHNICIAN. Only own work |
| GET `/platform/technician/{technicianId}`; POST `/platform/technician/install-meter/connection/{requestId}` | TECHNICIAN |
| GET `/platform/biller`, `/platform/biller/meter/meter-readings/biller/{billerId}` | BILLER |
| POST `/platform/biller/meter/generate-reading`, `/platform/biller/meter/generate-bill` | BILLER. Only meters in own areas |
| GET `/platform/biller/meter/{meterNo}/readings`; PATCH `/platform/biller/meter/readings/{readingId}` | BILLER. Only meters in own areas |
| GET, POST `/platform/biller/meter/readings/{readingId}/photos`; GET `/platform/biller/meter/photos/{photoId}` | BILLER. Only meters in own areas |
| GET `/platform/biller/bills` (filters `meterNo`, `status`, `month`), `/platform/biller/bills/{billId}`; POST `/platform/biller/bills/{billId}/email` | BILLER. Only bills in own areas |
| GET `/platform/customer/profile`, `/meters`, `/bills` (filters `meterNo`, `status`, `month`), `/bills/{billId}`; GET, POST `/platform/customer/complaints`; GET `/platform/customer/complaints/{id}` | CUSTOMER. Only own data |

### Tenant (51)

| Method and path | Role |
|---|---|
| POST `/tenant/auth/register/poc`, `/register`, `/login`, `/logout`, `/refresh` | Public, needs `X-TENANT-NAME` |
| GET, PATCH `/tenant/me` | Every tenant user |
| GET, POST `/tenant/invite` | OPERATIONAL_HEAD |
| GET `/tenant/staff` (filters `role`, `enabled`, `search`), `/tenant/staff/{id}`; PATCH `/tenant/staff/{id}/status` | OPERATIONAL_HEAD |
| GET `/tenant/customer`, `/tenant/customer/{id}` | PERSONNEL |
| GET `/tenant/bill` (filters `customerId`, `meterNo`, `status`, `month`), `/tenant/bill/{id}` | PERSONNEL |
| GET `/tenant/complaint` (filters `status`, `handlerRole`, `customerId`), `/{id}`, `/{id}/technicians` | PERSONNEL. Call centre roles only in their areas |
| GET, POST `/tenant/bpo`; PATCH `/tenant/bpo/{id}`; GET `/tenant/bpo/{id}/staff`; PUT `/tenant/bpo/{id}/staff/{staffId}` | OPERATIONAL_HEAD |
| POST `/tenant/complaint/{id}/assign`; PATCH `/{id}/escalate`, `/{id}/resolve` | The level that handles the complaint, or above |
| POST, PATCH `/tenant/meter-type`; GET `/tenant/meter-type/{id}`, `/page/{pageNo}` | OPERATIONAL_HEAD |
| POST `/tenant/state`; GET `/tenant/state/{id}`, `/page/{pageNo}` | OPERATIONAL_HEAD |
| POST `/tenant/district`; GET `/{id}`, `/state/{stateId}/page/{pageNo}`, `/page/{pageNo}` | POST: OPERATIONAL_HEAD; GET: PERSONNEL |
| POST `/tenant/city`; GET `/{id}`, `/district/{districtId}/page/{pageNo}`, `/state/{stateId}/page/{pageNo}`, `/page/{pageNo}` | POST: OPERATIONAL_HEAD; GET: PERSONNEL |
| POST `/tenant/area`; GET `/{id}`, `/city/{cityId}/page/{pageNo}`, `/district/{districtId}/page/{pageNo}`, `/state/{stateId}/page/{pageNo}`, `/page/{pageNo}` | POST: OPERATIONAL_HEAD; GET: PERSONNEL |
| GET `/tenant/meter-connection/{id}`, `/customer/{customerId}/page/{pageNo}` | PERSONNEL |

`X-TENANT-NAME` must contain the tenant **ID**, despite its name. It is used only on `/tenant/**` requests
without a token.

Rules for lists: `size` is 1 to 100, `page` starts at 0. In the lists that are grouped by city, district or state,
the page size counts the innermost records.

## 9. Tests, startup and upgrade

### Results of 26 December 2026

| Check | Result |
|---|---|
| Backend: `.\mvnw.cmd clean verify`, JDK 21.0.11 | 175 run, 0 failed, 0 skipped |
| Frontend: `npm test`, Node.js 26.15.0 | 189 of 189 in 21 files |
| Type check, ESLint, `npm run build` | Passed. Vite warns that the common part is 733 kB (233 kB compressed) |
| Browser (Chromium) with the real backend | All 15 roles, their pages and the main workflows; widths from 390 to 1440 pixels, light and dark |
| Upgrade of a database with old data | Stops with a clear message if old rows break a rule, changes nothing, and works after the correction |

The Java base package was renamed after these runs. Since then the code was only compiled.

| Test class | Tests | Covers |
|---|---|---|
| `AuthenticationTest` | 13 | Login, hashed refresh tokens, bad and expired tokens, disabled user, refresh, logout, error codes |
| `AuthorizationTest` | 26 | Role rules, who may invite whom, single-use codes, portfolio limits |
| `GeographyTest` | 11 | Hierarchy, invalid parents, duplicates, heads, empty lists, page size |
| `StaffTest` | 7 | Current user, staff list, filters, who sees whom |
| `TenantAdministrationTest` | 8 | Tenants, POC, invitation list, portfolio, invoices, V7 with duplicates |
| `TenantIsolationTest` | 9 | Two tenants, header against token, inactive tenant, context cleanup, 200 parallel requests |
| `TenantOnboardingTest` | 12 | Schema creation, undo after failure, duplicates, unsafe names, migrations, updating old tenants |
| `TenantStaffTest` | 7 | Names, staff list, disable and enable, two tenants with equal IDs |
| `TenantGeographyTest` | 3 | Empty lists, names inside a parent, paging |
| `CustomerTest` | 8 | Registration, undo after failure, search, who sees whom, installation from assignment to completion |
| `ComplaintTest` | 9 | All status changes, escalation, reassignment, technician choice, two tenants, parallel requests |
| `MeterTest` | 22 | Rates, installation, readings, location, corrections, photos, other areas and tenants |
| `BillingTest` | 17 | Calculation, email, sending again, rounding, missing rate, parallel requests, old bills, filters, access, two tenants, old data |
| `OwnershipTest` | 12 | Location heads, customers, technicians, billers, equal area names |
| `LoginAttemptTest` | 6 | Limit, expiry, both logins, unknown users, parallel requests, maximum size |
| `BpoTest` | 3 | Call centres, areas, two providers |
| `StartupTest` | 1 | Real start with a new, an outdated and a broken database |
| Application start | 1 | The context loads |


### What happens at startup

1. Flyway updates the `public` schema. A failure stops the start.
2. `TenantMigrationService` updates every tenant schema, also of inactive tenants. All are tried. If one fails, the start stops and names them.
3. Only then does the web server accept requests.

**Recovery:** Flyway undoes the failed file, and no data is changed. Read the error above the message, correct the rows, start again. Tenants that were already updated are skipped.
If you cannot correct the data now, start the previous version with the backup; the old version may not work with a database that was already updated.

### Before starting against an existing database

Platform V5 to V11 run at startup. V7 and V9 add unique and `NOT NULL` rules and **change no data**. If existing rows break a
rule, the application does not start and the message names the rule.

1. Make a backup.
2. Run these queries and correct any row they return. Decide yourself which duplicate to keep: other tables may
   point to it.

```sql
-- every query should return no rows
SELECT username, count(*) FROM platform_users GROUP BY username HAVING count(*) > 1;
SELECT lower(provider_name), count(*) FROM tenant GROUP BY 1 HAVING count(*) > 1;
SELECT schema_name, count(*) FROM tenant GROUP BY 1 HAVING count(*) > 1;
SELECT lower(state_name), count(*) FROM state GROUP BY 1 HAVING count(*) > 1;
SELECT state_id, lower(district_name), count(*) FROM district GROUP BY 1, 2 HAVING count(*) > 1;
SELECT district_id, lower(city_name), count(*) FROM city GROUP BY 1, 2 HAVING count(*) > 1;
SELECT city_id, lower(area_name), count(*) FROM area GROUP BY 1, 2 HAVING count(*) > 1;
SELECT employee_id, area_id, count(*) FROM service_area GROUP BY 1, 2 HAVING count(*) > 1;
SELECT tenant_id, sales_user_id, count(*) FROM portfolio GROUP BY 1, 2 HAVING count(*) > 1;
-- for V9
SELECT customer_id, tenant_id, count(*) FROM master_customer GROUP BY 1, 2 HAVING count(*) > 1;
SELECT tenant_id, customer_meter_connection_id, count(*) FROM customer_meter_connection_request GROUP BY 1, 2 HAVING count(*) > 1;
SELECT 'master_customer' AS table_name, id FROM master_customer WHERE customer_id IS NULL OR tenant_id IS NULL
UNION ALL SELECT 'customer_meter_connection_request', id FROM customer_meter_connection_request
 WHERE customer_user_id IS NULL OR technician_id IS NULL OR tenant_id IS NULL
    OR customer_meter_connection_id IS NULL OR request_status IS NULL;

-- required values for V7
SELECT 'platform_users' AS table_name, id::text FROM platform_users WHERE username IS NULL
UNION ALL SELECT 'tenant', id FROM tenant WHERE provider_name IS NULL OR schema_name IS NULL
UNION ALL SELECT 'state', id::text FROM state WHERE state_name IS NULL
UNION ALL SELECT 'district', id::text FROM district WHERE district_name IS NULL OR state_id IS NULL
UNION ALL SELECT 'city', id::text FROM city WHERE city_name IS NULL OR district_id IS NULL
UNION ALL SELECT 'area', id::text FROM area WHERE area_name IS NULL OR city_id IS NULL
UNION ALL SELECT 'service_area', id::text FROM service_area WHERE employee_id IS NULL OR area_id IS NULL
UNION ALL SELECT 'portfolio', id::text FROM portfolio WHERE tenant_id IS NULL OR sales_user_id IS NULL;
```

3. Run these queries for **every tenant schema** (`SELECT schema_name FROM tenant`). They should return no rows either.

```sql
SET search_path TO tenant_mseb, public;  -- put the schema name here

SELECT username, count(*) FROM tenant_users GROUP BY 1 HAVING count(*) > 1;
SELECT username, count(*) FROM customer GROUP BY 1 HAVING count(*) > 1;
SELECT lower(state_name), count(*) FROM tenant_state GROUP BY 1 HAVING count(*) > 1;
SELECT state_id, lower(district_name), count(*) FROM tenant_district GROUP BY 1, 2 HAVING count(*) > 1;
SELECT district_id, lower(city_name), count(*) FROM tenant_city GROUP BY 1, 2 HAVING count(*) > 1;
SELECT city_id, lower(area_name), count(*) FROM tenant_area GROUP BY 1, 2 HAVING count(*) > 1;
SELECT lower(meter_name), count(*) FROM meter_type GROUP BY 1 HAVING count(*) > 1;
SELECT customer_address, count(*) FROM customer_meter_connection GROUP BY 1 HAVING count(*) > 1;
SELECT customer_meter_connection_id, count(*) FROM customer_meter GROUP BY 1 HAVING count(*) > 1;
SELECT 'tenant_users' AS table_name, id FROM tenant_users WHERE username IS NULL
UNION ALL SELECT 'tenant_state', id FROM tenant_state WHERE state_name IS NULL
UNION ALL SELECT 'tenant_district', id FROM tenant_district WHERE district_name IS NULL OR state_id IS NULL
UNION ALL SELECT 'tenant_city', id FROM tenant_city WHERE city_name IS NULL OR district_id IS NULL
UNION ALL SELECT 'tenant_area', id FROM tenant_area WHERE area_name IS NULL OR city_id IS NULL
UNION ALL SELECT 'meter_type', id FROM meter_type WHERE meter_name IS NULL
UNION ALL SELECT 'customer', id FROM customer WHERE username IS NULL
UNION ALL SELECT 'customer_address', id FROM customer_address
 WHERE customer_id IS NULL OR state_id IS NULL OR district_id IS NULL OR city_id IS NULL OR area_id IS NULL
UNION ALL SELECT 'customer_meter_connection', id FROM customer_meter_connection
 WHERE customer_id IS NULL OR customer_address IS NULL OR meter_type_id IS NULL OR connection_status IS NULL
UNION ALL SELECT 'complaint', id FROM complaint
 WHERE customer_id IS NULL OR customer_meter_id IS NULL OR description IS NULL OR complaint_status IS NULL
    OR created_at IS NULL OR length(description) > 1000
    OR technician_id NOT IN (SELECT id FROM public.platform_users);
-- for V10
SELECT bill_number, count(*) FROM bill WHERE bill_number IS NOT NULL GROUP BY 1 HAVING count(*) > 1;
SELECT 'customer_meter' AS table_name, id FROM customer_meter
 WHERE customer_id IS NULL OR customer_meter_connection_id IS NULL OR meter_no IS NULL OR meter_status IS NULL
UNION ALL SELECT 'meter_reading_photo', id FROM meter_reading_photo
 WHERE meter_reading_id IS NULL OR photo_url IS NULL OR captured_at IS NULL;
-- V10 does not stop for these rows: it rounds the rate to 4 and the fixed charge to 2 decimals
SELECT id, rate_per_unit, fixed_charge FROM meter_type
 WHERE rate_per_unit::numeric <> round(rate_per_unit::numeric, 4) OR fixed_charge::numeric <> round(fixed_charge::numeric, 2);
-- for V12: both numbers should be 0, no version of the application used these tables
SELECT (SELECT count(*) FROM bpo) AS bpo, (SELECT count(*) FROM bpo_area) AS bpo_area;
```

4. Start the application. It updates all tenant schemas by itself. If it stops, follow "Recovery" above. Very old versions may have left an empty, mixed-case copy of a schema; look at it before removing anything.
5. Set a rate and a fixed charge for every meter type (`PATCH /tenant/meter-type`). Types without a rate cannot be billed.
6. Meters installed before V10 have no initial reading. If such a meter has no reading either, its first reading is refused, because
   the starting value is unknown. Find these meters in each tenant schema and enter the real number yourself:

```sql
SELECT id, meter_no FROM customer_meter m
 WHERE initial_reading IS NULL AND NOT EXISTS (SELECT 1 FROM meter_reading r WHERE r.customer_meter_id = m.id AND r.current_reading IS NOT NULL);
-- the first reading of these meters does not start at the number of the installation, so it cannot be billed
SELECT m.id, m.meter_no, m.initial_reading, r.id AS reading_id, r.previous_reading FROM customer_meter m
 JOIN meter_reading r ON r.id = (SELECT min(id) FROM meter_reading WHERE customer_meter_id = m.id)
 WHERE r.previous_reading IS DISTINCT FROM m.initial_reading AND NOT EXISTS (SELECT 1 FROM bill b WHERE b.meter_reading_id = r.id);
-- UPDATE customer_meter SET initial_reading = <number on the meter> WHERE id = <id>;
```

7. Check that states, districts, cities and areas have the same names on the platform and in each tenant.
8. All users must log in once again, because V11 deletes the old refresh tokens.
9. Each provider needs a call centre: the operational head creates one per state and assigns areas (`/tenant/bpo`). Until then call centre staff see no complaints.

Existing users have no name until they set one with `PATCH /platform/me` or `/tenant/me`. Customers registered before V8 have
no `added_by`: a CRM agent sees them only if they invited them, Management and the location heads always do.

Users who registered before V6 have no `invited_by`. A city head sees such a technician only after assigning them
to a service area.

### Email

With the profile `local` all emails are printed in the log. Text, recipients and failures are tested. **Delivery by Gmail was never tried.** To try it with your own account,
create a Gmail app password and add this to `.env`. The profile `local` switches email off, so all lines are needed:

```properties
MAIL_USERNAME=<your address>
MAIL_PASSWORD=<app password>
spring.mail.username=${MAIL_USERNAME}
spring.mail.password=${MAIL_PASSWORD}
app.mail.enabled=true
```

Start without the scripts ([QUICK_START.md](QUICK_START.md), section 12). Do not use the demo data, because its addresses do not exist.

## 10. Frontend

Explained in [FRONTEND_EXPLANATION.md](FRONTEND_EXPLANATION.md). Frontend `http://localhost:5173`, backend `http://localhost:8080/electrohub/v1`.

| Part | Status |
|---|---|
| Platform login, provider login, logout, session after a reload, token refresh | Complete |
| Registration: platform, provider staff, first contact person (POC) | Complete |
| Menu and access check for all 15 roles | Complete |
| Dashboards | Complete: numbers, charts and latest work for every role, all from the lists of the backend |
| Profile, change of name | Complete |
| Shared components | Complete |
| Staff, both sides | Complete: filters, details, disable and enable. No editing or deleting, because the backend has none |
| Invitations, both sides | Complete: list, pending or expired, invite. The backend cannot cancel an invitation |
| Locations, service areas | Complete: lists, filters, add, change the head. The backend cannot rename or delete a location, or end a service area |
| Providers | Complete: add, rename, activate, deactivate, invite the contact person |
| Portfolios | Complete: assign, change, deactivate. Sales can only read |
| Provider invoices | Complete: create, change the status, filter by provider |
| Provider locations | Complete: states, districts, cities, areas; filters and add. POC and operational head |
| Meter types | Complete: list, add, change rate, fixed charge and photo rules. POC and operational head |
| Call centres | Complete: add, rename, deactivate, staff with their areas, choose areas. POC and operational head |
| Customers, service company | Complete: choose a provider, search, filters, invite, register, details, change name and mobile, request a meter. Administration and CRM agent |
| Customers, provider | Complete, read only: list, search, filters, details. All five provider roles |
| Compare providers | Complete: rates, fixed charges and areas of up to three providers. CRM agent |
| Installations, city head | Complete: requests of the own cities, send and change the technician, all given jobs |
| Installations, technician | Complete: own jobs, install with an initial reading, finished jobs |
| Meters and readings, biller (`/meters`) | Complete: meters of an own area, search, history, new reading, correction, optional location, photos, create the bill |
| Bills, biller (`/bills`) | Complete: filters, details, print, send the email again |
| Meters and bills, customer (`/customer/meters`, `/customer/bills`) | Complete: own meters, contract data, bills with filters, details, print. No payment |
| Bills, provider (`/provider/bills`) | Complete, read only. All five provider roles |
| Complaints, customer (`/customer/complaints`) | Complete: report, status, technician, closing note |
| Complaints, provider (`/provider/complaints`) | Complete: filters, details, history, send and change the technician, escalate, resolve. Buttons depend on role, level and status |
| Complaints, technician (`/my-complaints`) | Complete: start and report as fixed. Cannot close |
| Placeholder pages | None |

**Installed:** React 19.3.1, React Router 8.5.5, Axios 1.23.0, TanStack Query 5.108.10, React Hook Form 7.94.0, `@hookform/resolvers` 7.0.29, Zod 4.6.7, Lucide React 1.96.0,
Radix UI 1.10.0, `cn` 0.5.2, `class-variance-authority` 0.7.1 and Sonner 2.0.8 (used by shadcn/ui). For development: TypeScript 6.0.3, Vite 8.4.6, Tailwind CSS 4.3.5, `tw-animate-css` 1.5.0, Vitest 5.1.2,
React Testing Library 16.3.3, ESLint 10.17.0. TypeScript 7 exists, but `typescript-eslint` does not support it yet.

**Known limits**

- The refresh token is in `localStorage`, because the backend returns it as JSON. Injected JavaScript could read it.
- One session per user: a login on a second device ends the first one after at most 15 minutes.
- The backend answers the same for a wrong password and a disabled account, and for a wrong, expired and used code. The messages name all reasons.
- Pages load only when somebody opens them. The common part with all libraries is 733 kB (233 kB compressed), and Vite shows a warning. Fine locally.
- The dashboards send several small requests, because the backend has no statistics endpoint.
- The backend cannot search in locations, providers, portfolios, invitations and meters. The browser loads these lists completely and searches there. Good for some thousand records.
- The staff list of the service company has no text search and no status filter, because the endpoint has none.
- Only the head of a state can add districts to it, and only the head of a district cities. Once a place has its own head,
  Management cannot do it any more. The pages explain who can.
- Platform and provider locations are matched by name. The pages explain it. City heads also see a warning when an area or city of the provider
  is missing in their list; the other roles may not read both lists. With a different spelling of the city, district or state the city head does not see the request.
- Not possible because the backend has no endpoint: cancel or change a meter request, add a second address, rename or delete a location or meter type.
- The list of meter requests does not contain the technician. The page joins it with the jobs that this city head has given. A technician sent by an earlier city head is noticed only when somebody
  sends a new one; then the page asks again before it replaces the person.
- The technician page does not show the mobile number or the new meter number, because the backend does not send them.
- A head who is invited on the staff page has no location until somebody chooses this person with "Change head".
- Bills: the filter needs the complete meter number, and the month filter covers 24 months. The status is always "Pending", because the project has no payments.
- Complaints: the backend has no text search and no area filter. The customer does not see who was sent before. Changes of other people appear when the page is opened again.
- New areas of a biller or of call centre staff appear after a reload, because they come with the login.
