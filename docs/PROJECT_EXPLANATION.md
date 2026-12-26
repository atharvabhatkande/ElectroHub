# Project Explanation

A beginner-friendly guide to how the backend works.
File paths are relative to `src/main/java/com/atharva/electricityservicemanagement/`.

| You want | Read |
|---|---|
| The ideas | This file |
| One class after the other | [BACKEND_CODE_WALKTHROUGH.md](BACKEND_CODE_WALKTHROUGH.md) |
| The React frontend | [FRONTEND_EXPLANATION.md](FRONTEND_EXPLANATION.md) |
| Endpoints and types | [FRONTEND_API_CONTRACT.md](FRONTEND_API_CONTRACT.md) |

**Sections:** 1 Problem, 2 Architecture, 3 Database, 4 Multi-tenancy, 5 Login and rights, 6 One request, 7 Master administration, 8 Onboarding,
9 Workflows, 10 Customers, complaints, workforce, 11 Meters and billing, 12 Important classes, 13 Errors and debugging,
14 Automated tests

## 1. What problem does it solve?

Electricity providers need to install meters, take readings, produce bills and handle complaints. This
system lets one **service company** do that work for many **providers**.

- **Platform**: the service company, with its own sales, regional and field staff.
- **Tenant**: one electricity provider, with its own rates, areas, staff and customers.
- **Customer**: a person or business that needs an electricity connection.

One application serves every provider, but each provider's data must stay separate. That is
**multi-tenancy**.

## 2. Overall architecture

```text
React frontend in the browser (or Swagger)
      |
      v
JwtFilter            Who are you? Which tenant?
      |
      v
SecurityConfig       Does your role allow this URL?
      |
      v
Controller           Reads and validates the request
      |
      v
Service              Applies business rules
      |
      v
Repository           Reads and writes data
      |
      v
Hibernate            Picks the correct schema
      |
      v
PostgreSQL           public | tenant_mseb | tenant_tata | ...
```

It is one application (a *monolith*), split into packages:

| Package | Responsibility |
|---|---|
| `common` | Login filter, security rules, tenant switching, error handling |
| `platform` | Service company: staff, locations, tenants, portfolios, field work |
| `tenant` | Provider: staff, customers, meter types, meters, readings, bills, complaints |
| `helper` | Lets platform staff use tenant features after the schema is switched |

## 3. Database design

There is one PostgreSQL database with several **schemas**. A schema is like a folder of tables.

**`public` (the master schema)** holds what the service company owns: `platform_users`, `tenant`,
`portfolio`, `state → district → city → area`, `service_area` and `invitation`.

**`tenant_<name>`** holds one provider's data. Every tenant schema has the same tables:

```text
customer -> customer_address
    |
    +-> customer_meter_connection   "I want a Household meter at this address"
             |
             +-> customer_meter      the installed meter
                      |
                      +-> meter_reading    one per month
                               |
                               +-> meter_reading_photo
                               +-> bill
```

Two tables connect the sides:

- `master_customer` records which platform customer belongs to which tenant.
- `customer_meter_connection_request` gives a tenant's connection to a platform technician.

These links store a tenant ID and a row ID, not a foreign key, because one foreign key cannot point into
many tenant schemas, so the code has to check them. IDs repeat: every tenant has a row with `id = 1`.
`TechnicianService.installMeter` therefore compares the tenant of the request before using the row ID.

### From a table to a Java object

An **entity** is a class for one table, an object is one row. From `tenant/entity/MeterReading.java`, shortened:

```java
@Entity
@Table(name = "meter_reading")
public class MeterReading {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)   // PostgreSQL chooses the number
    private Long id;

    @ManyToOne                                            // many readings belong to one meter
    @JoinColumn(name = "customer_meter_id")               // the column with the ID of the meter
    private CustomerMeter customerMeter;

    private Long currentReading;
}
```

- **Hibernate** turns objects into SQL and rows into objects. **JPA** is the standard with the annotations. **Spring Data JPA** writes the repositories.
- **Relationships.** The project uses `@ManyToOne` nearly everywhere: the row with the foreign key knows its parent. Lists in the other direction (`@OneToMany`) are left out on purpose. A
  page of readings is loaded with its own query, not with `meter.getReadings()`, which would load all of them.
- `@ManyToOne` loads the parent too, if nothing else is said. For lists, look at the printed SQL: many small queries for one page are the "N+1 problem".
- **A repository** is only an interface. Spring reads the method name: `findByMeterNo` becomes `WHERE meter_no = ?`. For everything else there is `@Query`.
- Hibernate never creates or changes tables here (`ddl-auto: none`). Only Flyway does.
- **DTOs** are the classes for JSON, for example `CustomerMeterBillResponse`. A mapper copies the fields by hand. An entity never leaves the application.

## 4. Multi-tenancy

### How is the tenant identified?

`common/filter/JwtFilter.java` runs on every request:

1. **With a token**, the tenant is the `tenant_id` inside it. The header is ignored, so a user cannot switch
   tenants by changing a header.
2. **Without a token**, on `/tenant/...` URLs, it reads the `X-TENANT-NAME` header, which contains the tenant
   **ID**. Tenant login and registration need this, because nobody has a token yet.
3. `TenantSchemaResolver` finds the tenant and returns its stored `schema_name`. An unknown or inactive tenant
   is refused with 401. It never falls back to `public`.
4. The schema name is saved in `TenantContext`.

### What is TenantContext?

`common/config/TenantContext.java` uses a `ThreadLocal`: a variable where each thread has its own value.
One thread handles one request at a time, so each request can remember its own tenant without passing it
through every method.

Servers reuse threads. If the value stayed, the next request could see the previous tenant. `JwtFilter`
clears it in a `finally` block, which runs even when the request fails.

### How does Hibernate choose the schema?

| Class in `common/config/` | Job |
|---|---|
| `CustomCurrentTenantIdentifierResolver` | Tells Hibernate the current schema, from `TenantContext` |
| `CustomMultiTenantConnectionProvider` | Runs `SET search_path TO tenant_mseb, public` on the connection |

`search_path` tells PostgreSQL where to look for tables. `SELECT * FROM customer` then means
`tenant_mseb.customer`. The path is set every time a connection is taken and reset to `public` when it is
returned, because connections are reused too.

`public` stays second in the path so that tenant code can still find shared tables such as `tenant`.

### How do platform staff work with tenant data?

A biller logs in to the platform, but meters are in a tenant schema. `platform/service/BillerService.java`
checks the tenant, switches `TenantContext`, then calls `helper/BillerHelper.java`.

This works because these methods have no `@Transactional`, so each repository call opens a new session,
which reads the new schema. **If you added `@Transactional` to such a method, the switch would have no
effect**, because the session would already be open on `public`.

### What does Flyway do?

Flyway runs numbered SQL files once each and records them in `flyway_schema_history`.

| Folder in `src/main/resources/db/migration/` | When it runs |
|---|---|
| `platform/` | At application startup, on `public` |
| `tenant/` | At application startup, on every tenant schema, and when a tenant is onboarded |

### What happens when the application starts?

```text
1. Spring Boot   -> Flyway updates "public"
2. TenantMigrationService -> Flyway updates tenant_mseb, tenant_tata_power, ...
3. The web server opens the port
```

`platform/service/TenantMigrationService.java` does step 2. Spring calls it when all objects exist, but before step 3. So no request can meet a schema with old tables.

**What if one tenant fails?** For example, a new rule says "names must be unique", but MSEB has two equal names. Flyway undoes that file, so MSEB keeps its data. The other tenants are still
tried. Then the start stops with a message that names `tenant_mseb`. Correct the rows and start again. Before this, somebody had to call an endpoint by hand, and until then
no tenant user could log in.

### How is isolation enforced?

Separate schemas protect data only if the code chooses the right schema for the right person. Four checks do that:

| Check | Where |
|---|---|
| A tenant user's tenant comes from the signed token | `JwtFilter` |
| The tenant must exist and be active, and its stored schema name is used | `TenantSchemaResolver` |
| Platform users may act only for tenants they are connected to: a customer through `master_customer`, Sales through their portfolio | `MasterCustomerService`, `TenantService` |
| A row ID is used only after checking which tenant it belongs to | `TechnicianService`, `CustomerMeterConnectionRequestService` |

Inside a provider there are no more limits by schema, so services check the person: a customer sees only their own bills, a biller only their areas, call centre staff only complaints of
their areas.

`TenantIsolationTest` proves it with two tenants that both have a state with `id = 1`, including 200 requests
sent in parallel.

## 5. Authentication and authorization

**Authentication** is "who are you?". **Authorization** is "what may you do?".

### Joining by invitation

Nobody can sign up freely:

1. An existing user sends an invitation with an email and role. You can only invite roles below your own. A CRM
   agent may invite only customers. A POC controls a whole tenant, so only Sales and above may invite one, and
   Sales only for a tenant they manage.
2. `InvitationService` saves a random code with an expiry time and emails it.
3. The person registers with that email and code.
4. The password is hashed with BCrypt, and the role from the invitation is assigned. The user never chooses a role.
5. The invitation is deleted, so the code works only once.

The very first user cannot be invited by anyone. `common/config/FirstAdminSetup.java` creates that administrator
from environment variables, only when there are no users.

Platform and tenant users are separate: different tables, invitations and login URLs.

### Login and JWT

`AuthService` checks the password, then `common/util/JwtUtil.java` creates a signed token containing the
username, roles, token type and tenant ID. The client sends it with every request:

```text
Authorization: Bearer <token>
```

The signature means it cannot be changed without the secret key. Its contents are **not encrypted**, so
never put secrets in it.

There are two tokens:

| Token | Lasts | Used for |
|---|---|---|
| Access | 15 minutes | Every request. Not stored on the server |
| Refresh | 7 days | Only `/auth/refresh`, to get a new access token. Its hash is stored in the database |

Why two? An access token cannot be cancelled, so it must be short. The refresh token can be cancelled: logout
removes its hash from the database. Each token contains its type, so one cannot be used as the other.

On every request the user is loaded again, so disabling an account works immediately.

**Why only a hash of the refresh token?** A hash is a fingerprint: easy to calculate from the token, impossible to turn back. `TokenHasher` makes it with SHA-256.

```text
Login    token abc...  -> database stores 9f2c...  (the fingerprint)
Refresh  client sends abc... -> hash it again -> 9f2c... is equal -> new access token
Theft    somebody copies the database, sends 9f2c... -> not a token -> 401
```

Passwords use BCrypt, which is slow on purpose, because people choose short passwords. A token is long and random, so nobody can guess it and a fast hash is enough.

There is one row per user. A new login replaces it, so the older session cannot refresh any more.

### The login limit

`common/security/LoginAttemptService.java` counts attempts for each user name and client address. After 5 the login returns 429 for 15 minutes. A correct login resets the number.

- It counts **before** the password check. Otherwise 100 requests at the same moment could all pass.
- Unknown user names get the same answers. So nobody can find out who has an account.
- The numbers are in memory, with at most 10,000 entries. This is simple and enough for one server. A restart forgets them, and two servers would not share them.
- It uses the real address of the connection. Headers such as `X-Forwarded-For` are ignored, because everybody can write anything into them.

### Which website may call the API?

A browser lets a website call another address only if the server agrees (**CORS**). `SecurityConfig` agrees only for `app.frontend-url`. This protects browsers. It does not replace the login.

### Two levels of authorization

1. **Role**: `common/security/SecurityConfig.java` links URLs to roles, such as `POST /platform/area` to
   `CITY_HEAD`. Rules are checked top to bottom and the first match wins. The last rule is `denyAll()`, so a URL
   somebody forgot is closed, not open.
2. **Ownership**: services check the record. `AreaService.addArea` checks that this is the head of *that* city.

Both are needed. Every city head passes the role check, but only one of them may change Pune.

Who the user is always comes from the token (`@AuthenticationPrincipal`), never from a request parameter. The
customer endpoints once trusted a `username` parameter, so anyone could read anyone's bills.

### Roles

```text
Platform: SUPER_ADMIN > MANAGEMENT > SALES > STATE_HEAD > DISTRICT_HEAD > CITY_HEAD
          > CRM_AGENT > TECHNICIAN > BILLER > CUSTOMER > POC

Tenant:   POC > OPERATIONAL_HEAD > HIGHER_MANAGER > MANAGER > PERSONNEL
```

This order decides who can invite whom. Roles from `MANAGEMENT` to `CITY_HEAD` also receive every role from
themselves down to `CUSTOMER`. The requirements need this: a state head can also act as a district head.

## 6. Following one request

Adding an area: `POST /electrohub/v1/platform/area`

1. `JwtFilter` validates the token, sets the schema to `public` and loads the user.
2. `SecurityConfig` requires `CITY_HEAD`.
3. `AreaController.addArea` validates `AreaRequest` and calls the service.
4. `AreaService.addArea` checks that the city exists, the user is its head and the name is new in that city.
5. `AreaRepository.save` writes the row. Spring Data JPA provides this method.
6. The controller returns `201` with an `ApplicationResponse`.
7. If a rule fails, the service throws an exception and `GlobalExceptionHandler` builds the error response.
8. `JwtFilter` clears `TenantContext`.

Why use layers? Each has one job, so you can change a business rule without touching HTTP or database code.

Why use DTOs instead of entities? They control exactly what goes in and out, so a password hash is never
returned by accident.

### A tenant request, step by step

Atharva is the operational head of MSEB. Tenant ID `a1`, schema `tenant_mseb`.

**Login**

```http
POST /electrohub/v1/tenant/auth/login
X-TENANT-NAME: a1

{"username": "atharvabhatkande@electrohub.com", "password": "..."}
```

`JwtFilter` finds tenant `a1` and selects `tenant_mseb`. `TenantAuthService` checks the password against
`tenant_mseb.tenant_users`. The returned token contains `tenant_id = a1`.

**Reading a state**

```http
GET /electrohub/v1/tenant/state/1
Authorization: Bearer <token>
```

| Step | Class | What happens |
|---|---|---|
| 1 | `JwtFilter` | Checks the signature, expiry and type of the token. Reads `tenant_id = a1` |
| 2 | `TenantSchemaResolver` | `a1` exists and is active, so it returns `tenant_mseb` |
| 3 | `TenantContext` | Remembers `tenant_mseb` for this thread |
| 4 | `CustomUserDetailsService` | Loads Atharva from `tenant_mseb`. The account must be enabled |
| 5 | `SecurityConfig` | `/tenant/state/**` needs `OPERATIONAL_HEAD`. Atharva has it |
| 6 | Controller, service, repository | Ask for the state with ID 1 |
| 7 | `CustomMultiTenantConnectionProvider` | Runs `SET search_path TO tenant_mseb, public` |
| 8 | PostgreSQL | Returns row 1 of `tenant_mseb.tenant_state` |
| 9 | `JwtFilter` | Clears `TenantContext` in `finally` |

**What if...**

| Attempt | Result |
|---|---|
| Adding `X-TENANT-NAME: b2` to the request | Ignored. The token wins, and the answer still comes from MSEB |
| Changing `tenant_id` inside the token | The signature no longer matches: 401 |
| Opening `/platform/tenant/page/0` | No platform role: 403 |
| Using the token after MSEB is deactivated | 401 |

## 7. Master administration

Master administration is everything the service company sets up before any customer exists: its regions, its
people and the providers it works for. All of it is stored in the `public` schema.

```text
SUPER_ADMIN / MANAGEMENT -> states, sales staff, portfolios, invoices
SALES                    -> tenants (providers)
STATE_HEAD               -> districts of their state
DISTRICT_HEAD            -> cities of their district
CITY_HEAD                -> areas of their city, technicians and billers
```

### Locations and their heads

`State -> District -> City -> Area`. Each row stores the ID of its parent (`district.state_id`), and each state,
district and city stores one head (`state.state_head_id`). One person may head several locations.

**Creating a district** (`DistrictService.addDistrict`):

1. The state must exist (404) and the user must be its head (403).
2. The name must be new **inside this state** (409). Two states may both have an "Aurangabad".
3. If the chosen head already has an account, they are assigned at once. They need the role `DISTRICT_HEAD` and must
   not be disabled.
4. Otherwise the creator holds the district for now, and the person gets an invitation that remembers the district
   (`invitation.district_id`).
5. When that person registers, `AuthService.linkHeadToLocation` makes them the head. If somebody else was assigned
   in the meantime, that choice stays.

`StateService` and `CityService` do the same one level up and down. `AreaService` has no head to assign.

**Why check for duplicates in the service *and* in the database?** The service gives a clear message. But two equal
requests can both pass that check before either one saves. The unique index in
`V7__unique_master_data.sql` stops the second one, and `GlobalExceptionHandler` turns that into a 409.

### Staff and who may see them

`StaffService` and `StaffController`. Staff are platform users who are not only customers.

| Staff | Linked to a location by |
|---|---|
| State, district and city heads | The head column of the location |
| Technicians and billers | A row in `service_area`: employee + area + type |

| Who asks | Sees |
|---|---|
| Management | All staff, with filters for role, state, district and city |
| A head | People who work in their own locations, and people they invited |
| Sales, CRM agent, technician, biller, customer | Nobody (403) |

Why "people they invited"? A new technician has no area yet, and the city head must find them to assign one.
`platform_users.invited_by` stores this.

One detail: a state head also *contains* the role `CITY_HEAD`. The filter `role=CITY_HEAD` therefore looks for people
whose **highest** role is city head. The query is `PlatformUserRepository.findStaff`.

### Who am I?

After login the frontend needs to know who the user is. `GET /platform/me` returns the ID, email, role, status and
assigned locations. `GET /tenant/me` returns the ID, email, role and provider. The user comes from the token, so
nobody can ask for somebody else. There are two endpoints because platform and tenant users are in different
tables. The name is empty for people who registered before names were stored; they can add it with `PATCH`.

### Invitations

`GET /platform/invite` lists open invitations: Management sees all, others see the ones they sent. The status is
calculated from the expiry time, `PENDING` or `EXPIRED`. An accepted invitation is deleted, so it disappears from the
list and the person appears in the staff list. The code is never returned. For an expired one, send a new invitation;
for a head, then assign them with the `assign` endpoint.

### Platform and tenant locations

A provider has its own location tables, with other IDs. When a city head asks for a provider's customers, the code
must know whether "Shivaji Nagar" of the provider is the one of this head. The name alone is not enough: Pune and
Mumbai both have one. `helper/LocationHelper.java` compares area, city, district **and** state. This also means the
names must be spelled the same on both sides.

### Portfolios and invoices

- A **portfolio** row says which sales person looks after which tenant. It decides which tenants Sales can open.
- **Tenant billing** is the invoice from the service company to a provider. It is not the electricity bill of a
  customer.

### Tables to remember

```text
platform_users --< state.state_head_id, district.district_head_id, city.city_head_id
platform_users --< service_area >-- area
platform_users --< portfolio >-- tenant --< tenant_billing
invitation --> state | district | city   (new head)   or   tenant_id (POC)
```

## 8. Tenant onboarding

Deep works in Sales and adds the provider "Tata Power":

```http
POST /electrohub/v1/platform/tenant/onboard
Authorization: Bearer <token>

{"providerName": "Tata Power", "tenantPocEmail": "poc@electrohub.com"}
```

| Step | File | What happens |
|---|---|---|
| 1 | `common/filter/JwtFilter.java` | Reads the token, selects `public`, loads Deep |
| 2 | `common/security/SecurityConfig.java` | `/platform/tenant/**` needs `SALES` |
| 3 | `platform/controller/TenantController.java` | `onBoardTenant` validates `TenantOnBoardRequest`: letters, digits and spaces only, and a valid email |
| 4 | `platform/service/TenantService.java` | Makes the schema name `tenant_tata_power`. Refuses with 409 if the provider or schema exists |
| 5 | `TenantService.createSchema` | Runs `CREATE SCHEMA tenant_tata_power` |
| 6 | `TenantService.migrateSchema` | Flyway runs every file in `db/migration/tenant/`, which creates the 20 tables |
| 7 | `platform/repository/TenantRepository.java` | `save` writes the row in `public.tenant`, with the schema name and Deep as `onboarded_by` |
| 8 | `platform/service/InvitationService.java` | Saves a POC invitation with the tenant ID and emails the code |
| 9 | `TenantController` | Returns 201 |

Then the POC registers at `/tenant/auth/register/poc` with the code, and sends the tenant ID in the header. The POC
invites an operational head, who sets up locations and meter types.

**Why are only letters, digits and spaces allowed?** The name becomes part of a SQL command, and a schema name cannot
be passed as a safe parameter.

**What if step 6, 7 or 8 fails?** These steps cannot share one database transaction, because Flyway and email are
outside it. The method catches the error, deletes the row and drops the schema **it created itself**, then
reports the error. The same provider can be onboarded again.

Renaming a provider changes only the display name. The schema name never changes.

## 9. Key business workflows

### New connection

| Step | Who | Code |
|---|---|---|
| Compare meter types and rates | CRM agent | `CrmService.getMeterDetails` |
| Add the customer to a provider | CRM agent | `CrmService.addCustomer` → `CustomerService` |
| Request a connection (`PENDING`) | CRM agent | `MeterConnectionService.createMeterConnection` |
| View pending connections | City head | `CityHeadService` |
| Assign a technician, or another one | City head | `CustomerMeterConnectionRequestService` |
| Install the meter (`INSTALLED`) | Technician | `TechnicianService` → `CustomerMeterService` |

### Reading and bill

The biller enters a reading, adds photos if the meter type needs them, and creates the bill. See section 11.

### Complaints

Customer raises it → personnel sends a technician → technician fixes it → personnel confirms, or escalates. See
section 10.

## 10. Tenant operations

### Staff of a provider

```text
POC -> OPERATIONAL_HEAD -> HIGHER_MANAGER -> MANAGER -> PERSONNEL
```

The POC is the contact person of the provider and invites the operational head. The operational head sets up locations and
meter types and manages the staff. The other three levels handle complaints. A person can invite only roles below their
own. `TenantStaffService` lists the staff, and only of the provider in the token.

**Disabling an account** (`TenantStaffService`, and `StaffService.changeAccountStatus` for the platform):

- Only somebody of a higher rank can do it. So nobody can disable themselves, an equal or a senior, and the highest
  administrator always stays.
- The refresh token is deleted. `JwtFilter` loads the user on every request, so even a valid access token stops at once.
- A disabled technician cannot be chosen for new work.

### Customers: who may see whom?

A customer has two records: a login in `public.platform_users`, and the contract data in the `customer` table of the
provider. `master_customer` links them. One person can be a customer of several providers.

| Who | Sees |
|---|---|
| Customer | Only themselves. The email comes from the token |
| CRM agent | Customers they added or invited |
| City, district, state head | Customers with an address in their locations, and those they added |
| Sales | Customers of the providers they manage |
| Management | All |
| Staff of the provider | All customers of their own provider. Complaints are limited, see "Call centres" |

`CrmService.getCustomerFilter` decides whether a limit is needed. The limit itself is one condition in
`CustomerRepository` (`IS_VISIBLE_TO_USER`). The list and the single record use the same condition, so they cannot
disagree, and knowing an ID does not help.

A **CRM agent** invites a customer, compares providers, registers the customer with one of them, keeps the name and
mobile number up to date and requests the connection. The agent does not send technicians; the city head does.

### Example 1: registering a customer

`POST /platform/crm/customer/on-board`

| Step | Class | What happens |
|---|---|---|
| 1 | `CrmController.onBoardCustomerToTenant` | Validates `CustomerOnBoardRequest`, takes the agent from the token |
| 2 | `CrmService.addCustomer` | In `public`: the provider exists, the person has a login and the role `CUSTOMER` |
| 3 | `CrmService.switchToTenant` | `TenantContext` now points to the provider, for example `tenant_mseb` |
| 4 | `CustomerService.addCustomer` | **The transaction starts here**, after the switch |
| 5 | `CustomerService.findArea` | City, district and state of the request must belong to the area (400) |
| 6 | `CustomerRepository`, `CustomerAddressRepository` | Save into `tenant_mseb` |
| 7 | `MasterCustomerRepository` | Saves the link into `public` |
| 8 | End of the method | Commit. The response has the new ID |

**Why does one transaction work for two schemas?** Both are in the same database and use the same connection. The path is
`tenant_mseb, public`, so PostgreSQL finds `customer` in the first and `master_customer` in the second. If step 7 fails,
step 6 is undone too. `CustomerTest.aFailedRegistrationLeavesNothingBehind` proves it.

**Why is the annotation on `CustomerService` and not on `CrmService`?** A transaction keeps the connection it started
with. If it started before the switch, everything would go to `public`.

### Call centres

A call centre is called BPO in the code. The requirements ask for one per state, whose staff handle the complaints of their areas.

```text
bpo (Pune centre, state Maharashtra)
  +-- bpo_area: Siddhi -> Kothrud
  +-- bpo_area: Siddhi -> Baner
  +-- bpo_area: Prajwal -> Hadapsar
```

`BpoService` lets the operational head create the call centre and choose the areas of each person. `ComplaintService` uses these rows:

| Role | Sees and changes |
|---|---|
| `POC`, `OPERATIONAL_HEAD` | All complaints of the provider |
| `HIGHER_MANAGER`, `MANAGER`, `PERSONNEL` | Only complaints of their areas. Others give 403 |

Somebody without areas sees an empty list. The rule applies to the list (`ComplaintRepository.findComplaints`) and to every single complaint (`ComplaintService.verifyArea`).
There are no phone calls, queues or time limits; a person decides.

### Complaints

```text
PENDING -> ASSIGNED -> IN_PROGRESS -> FIXED -> RESOLVED
   |                                    |
   +-----------> ESCALATED <------------+     then the next level assigns again
```

| Step | Who | Rule |
|---|---|---|
| Register | Customer | Only for an own, installed meter |
| Assign or reassign | Staff of the area | Any time before `RESOLVED`. The technician must work in the area |
| Start, finish | The assigned technician | Only the current one. `IN_PROGRESS` may be skipped |
| Escalate | Staff | From `PENDING` or `FIXED`. `PERSONNEL` to `MANAGER` to `HIGHER_MANAGER`, not further |
| Resolve | Staff | Only from `FIXED`, with a note. After that nothing can change |

Two columns describe the state: `complaint_status` says what happens now, and `handler_role` says which level is
responsible. After an escalation, personnel can read the complaint but no longer change it. A wrong step returns 409.
There is no workflow engine: each step is a method in `ComplaintService` with a few `if` checks.

Every technician who was sent gets a row in `complaint_assignment`, so the history stays when somebody is replaced.

**What if two people assign at the same moment?** `ComplaintRepository.findForUpdate` locks the row. The second request
waits, then sees the new status and gets 409.

### Choosing a technician

`WorkforceHelper.getTechnicians` returns people who are enabled, have a service area of type `TECHNICIAN`, and whose area is
the same as the customer's by area, city, district and state name. Complaints and installations both use it, so there is
one rule for both. There is no automatic planning; a person decides.

### Example 2: creating and assigning a complaint

The customer: `POST /platform/customer/complaints?tenantId=a1`

1. `MasterCustomerController.createComplaint` takes the customer from the token.
2. `MasterCustomerService.switchToCustomerTenant` checks in `master_customer` that they belong to provider `a1` (403), then
   switches the schema.
3. `ComplaintService.createComplaint` checks that the meter is theirs (404) and saves `PENDING` with
   `ComplaintRepository` into `tenant_mseb.complaint`.

The staff: `POST /tenant/complaint/7/assign`

1. `JwtFilter` selects the schema from the token. There is no `tenantId` to send.
2. `ComplaintController.assignTechnician` calls `ComplaintService.assignTechnician`.
3. `findForHandling` locks the complaint, checks the area and the level (403) and that it is not resolved (409).
4. `WorkforceHelper.getTechnician` checks the technician (403).
5. The status becomes `ASSIGNED`, and `ComplaintAssignmentRepository` saves a history row. Both are one transaction.

### Example 3: a technician completes the work

`PATCH /platform/technician/complaints/7?tenantId=a1` with `{"status": "FIXED", "note": "Changed the fuse"}`

1. `SecurityConfig` requires `TECHNICIAN`. `TechnicianController.updateComplaint` takes the technician from the token.
2. `TechnicianService.updateComplaint` switches to provider `a1` and calls `TechnicianHelper`.
3. `ComplaintService.updateWork` locks complaint 7 **of this provider** and compares its technician with the user (403).
   Provider `b2` also has a complaint 7, but it is assigned to somebody else or nobody.
4. Only open work can change (409). The status becomes `FIXED`; the history row gets the time and the note.
5. Staff ask the customer, then resolve or escalate.

An installation is similar: `CustomerMeterService.installCustomerMeter` saves the meter, sets the connection to `INSTALLED` and
completes the request in one transaction.

### Files to study first

1. `platform/service/CrmService.java`, then `tenant/service/CustomerService.java`
2. `tenant/repository/CustomerRepository.java`: the visibility query
3. `tenant/service/ComplaintService.java`
4. `helper/WorkforceHelper.java` and its query in `platform/repository/ServiceAreaRepository.java`
5. `tenant/service/TenantStaffService.java`
6. The tests `CustomerTest` and `ComplaintTest`: they read like a description of the daily work

## 11. Meters and billing

This section is about the bill a **customer** pays to their provider. The invoice a **provider** pays to the service company is
something else (`TenantBillingService`).

### Meter types and prices

A meter type (`tenant/entity/MeterType.java`) is a product of one provider, for example "Household". The operational head sets:

| Field | Meaning |
|---|---|
| `ratePerUnit` | Price of one unit. Required, more than 0 |
| `fixedCharge` | Added to every bill. Required, may be 0 |
| `photosRequired` | Photos a reading needs before it can be billed |
| `photosInterval` | Seconds between two photos, so nobody uploads the same moment five times |

The rates are examples. They are not real government tariffs.

### Meter connection request and installation

1. A CRM agent requests a connection: `customer_meter_connection`, status `PENDING`.
2. The city head sends a technician: `customer_meter_connection_request`, status `ASSIGNED`.
3. The technician installs the meter and enters the number it shows, the **initial reading**. A used meter may show 100 on its
   first day. The customer must not pay for those 100 units.

A connection can have only one meter, and only a `PENDING` connection gets one (409).

### Readings

`MeterReadingService.generateMeterReadings` applies these rules:

- The meter exists (404) and is `ACTIVE` (409).
- One reading per meter and calendar month (409). The date is always today; the client cannot choose it.
- The value is present, not negative, and not lower than the previous reading (400).
- The previous reading is the last valid one, or the initial reading. If both are unknown, the request is refused (409).
- Latitude and longitude of the biller are optional, but only both together. They are stored as information; nothing is calculated from them.

A typing mistake can be corrected with `updateMeterReading`, but only for the latest reading and only before the bill.

### Photos

`common/util/PhotoStorage.java` saves files in a local folder (`PHOTO_DIRECTORY`). The database stores only the file name.

- **Type:** the first bytes must be those of a JPEG or PNG. The name and type sent by the client can be false.
- **Name:** the server generates it, for example `tenant_mseb/3f2a….jpg`. So `../../secret` in an upload has no effect.
- **Access:** the folder is not public. `BillerController.getPhotoFile` first checks the area of the biller.
- **Failure:** the database row is written first and the file last, in one transaction. If the file cannot be saved, the exception
  also undoes the row.

### Units and bill

`BillingService` has one short method for each step:

```text
units  = current reading - previous reading      calculateUnitsConsumed
amount = units x rate per unit                   createBill
tax    = 18% of amount                           createBill
total  = amount + tax + fixed charge             createBill
```

**Worked example.** Initial reading 100, current reading 223, rate 8.55, fixed charge 50:

```text
units  = 223 - 100            =  123
amount = 123 x 8.55           = 1051.65
tax    = 1051.65 x 18 / 100   =  189.297, rounded 189.30
total  = 1051.65 + 189.30 + 50 = 1290.95
```

Next month the meter shows 223 again: 0 units, amount 0, tax 0, total 50. That is a valid bill. A bill without a rate is not: it is
refused (409). 

The tax is not charged on the fixed charge. This was the rule of the existing code. The 18% is a setting
(`app.billing.tax-percent`).

### Why BigDecimal?

A `double` cannot store 0.1 or 1.005 exactly. One unit at 1.005 would become 1.00 instead of 1.01. `BigDecimal` and the
PostgreSQL type `NUMERIC` store decimal numbers exactly. Amount and tax are rounded to two decimals, half up (`roundMoney`).

### How are duplicate bills prevented?

Two safety nets:

1. `CustomerMeterRepository.findForUpdate` locks the meter row. A second request for the same meter waits, then finds the
   existing bill and gets 409.
2. The database has unique rules: one reading per meter and month, one bill per reading.

### Why do old bills stay the same?

The bill has its own copy of the rate, fixed charge and tax percentage. `MeterTypeService.updateMeterType` changes only the meter
type. The reading of a bill cannot be changed either.

A bill uses the rate of the day it is **created**, not of the day of the reading. Example: reading on 30 June, new rate on 1 July, bill created on 2 July: the new rate counts. This is a
decision, not an accident. The provider sees one clear rule, and no history of prices is needed. To avoid surprises, create the open bills before changing a rate.

### The bill email

```text
BillerHelper.generateMeterBill
   |-- BillingService.generateMeterBill   transaction starts ... bill saved ... transaction ends
   |-- BillEmailService.sendBill          only now the email
```

The email contains the customer name, bill number, meter, month, both readings, units, total and due date.

**Why after the transaction?** The mail server is another computer. It can be slow or broken. Inside the transaction it would keep the meter locked, and an error would delete a correct bill. If the
email fails now, the bill stays, the biller gets a message, and `POST /platform/biller/bills/{billId}/email` sends it again.

In the `local` profile the email is printed in the console. Sending with a real Gmail account was not tested.

### Who may do what?

| Who | Sees | Check |
|---|---|---|
| Biller | Meters, readings, photos and bills in their service areas | `BillerHelper.verifyBiller` for one record, `BillerService.switchToAssignedArea` for lists |
| Customer | Their own bills | `BillingService.getBillOfCustomer` searches with the customer's ID |
| Staff of the provider | All bills of their provider, read only | The token decides the schema |

Two tenants can both have a bill 1. The schema is chosen before the search, and the area or customer is checked in that schema.

### Example 1: a technician installs a meter

`POST /platform/technician/install-meter/connection/5?tenantId=a1` with `{"initialReading": 100}`

1. `SecurityConfig` requires `TECHNICIAN`. `TechnicianController.installMeter` checks that the reading is present.
2. `TechnicianService.installMeter` checks that request 5 is assigned to this technician and belongs to provider `a1` (403), then
   switches the schema.
3. `TechnicianHelper` calls `CustomerMeterService.installCustomerMeter`, which starts one transaction.
4. `CustomerMeterRepository` inserts into `tenant_mseb.customer_meter`. The connection becomes `INSTALLED` and
   `public.customer_meter_connection_request` becomes `COMPLETED`. PostgreSQL saves all three or nothing.

### Example 2: a biller enters a reading

`POST /platform/biller/meter/generate-reading?tenantId=a1` with `{"meterNo": "7C4D9123A9", "currentReading": 223}`

1. `BillerController.generateMeterReadings` validates the body and takes the biller from the token.
2. `BillerService` switches to provider `a1`. `BillerHelper.verifyBiller` compares the area of the meter with the biller's areas (404).
3. `MeterReadingService.generateMeterReadings` locks the meter, checks the rules and finds the previous reading, 100.
4. `MeterReadingRepository` inserts 100 and 223 into `tenant_mseb.meter_reading`.

### Example 3: a biller creates a bill

`POST /platform/biller/meter/generate-bill?tenantId=a1` with `{"meterNo": "7C4D9123A9", "meterReadingId": 12}`

1. Controller, service and helper work as in example 2.
2. `BillingService.generateMeterBill` locks the meter and checks: reading 12 belongs to it (404), there is no bill yet, the type has
   a rate, the reading is valid and has enough photos (409).
3. `createBill` calculates 1290.95.
4. `BillingRepository` inserts the bill with status `PENDING` into `tenant_mseb.bill`. It is due in one month.
5. The transaction ends. `BillEmailService` sends the email.

### Example 4: a customer opens a bill

`GET /platform/customer/bills/31?tenantId=a1`

1. `MasterCustomerController.getBill` takes the customer from the token.
2. `MasterCustomerService.switchToCustomerTenant` checks in `master_customer` that they belong to provider `a1` (403), then switches
   the schema.
3. `BillingService.getBillOfCustomer` asks `BillingRepository` for bill 31 **of this customer**. The bill of a neighbour gives 404.
4. `BillingMapper` turns the entity into a `CustomerMeterBillResponse`.

### What is not supported?

Payments, replacing or resetting a meter, changing the meter status, correcting a bill, price levels (slabs) and bills as PDF. The status `PAID` exists in the code, but nothing sets it.

### Files to study first

1. `tenant/service/BillingService.java`: start with `createBill`
2. `tenant/service/MeterReadingService.java`
3. `helper/BillerHelper.java`: the access check
4. `tenant/service/MeterReadingPhotoService.java` and `common/util/PhotoStorage.java`
5. `db/migration/tenant/V10__tariffs_readings_and_bills.sql` in `src/main/resources`
6. The tests `BillingTest` and `MeterTest`

## 12. Important classes

| Class | Remember it as |
|---|---|
| `common/filter/JwtFilter` | Identifies the user and tenant for each request |
| `common/config/TenantContext` | Stores the current tenant for this thread |
| `common/config/TenantSchemaResolver` | Turns the ID of an active tenant into its schema name |
| `common/config/CustomMultiTenantConnectionProvider` | Points the connection at a schema |
| `common/security/SecurityConfig` | URL-to-role rules |
| `common/security/CustomUserDetailsService` | Loads a platform or tenant user, based on the schema |
| `common/util/JwtUtil` | Creates and reads tokens |
| `common/exception/GlobalExceptionHandler` | Turns exceptions from controllers into responses |
| `common/util/ErrorResponseWriter` | The same for errors in the security filters, which run before controllers |
| `common/util/EmailService` | Sends emails, or prints them in the `local` profile |
| `common/config/FirstAdminSetup` | Creates the first administrator |
| `platform/service/TenantService` | Creates tenants and their schemas |
| `platform/service/TenantMigrationService` | Updates every tenant schema at startup |
| `common/security/LoginAttemptService` | Blocks a login after too many attempts |
| `common/util/TokenHasher` | Fingerprint of a refresh token |
| `platform/service/StaffService` | Current user, staff list, and the check of a person who is chosen for a job |
| `platform/service/InvitationService`, `AuthService` | Inviting, registering and linking heads |
| `helper/LocationHelper` | Decides whether a platform and a tenant location are the same place |
| `common/util/PageRequests` | Checks page and size, and builds the sorting |
| `platform/service/CrmService` | Work with customers; a clear example of switching schema |
| `tenant/service/CustomerService` | Registration in one transaction, customer list and details |
| `tenant/service/ComplaintService` | All steps of a complaint and their rules |
| `tenant/service/TenantStaffService` | Staff list and accounts of a provider |
| `helper/WorkforceHelper` | Finds the technicians who may work in an area |
| `tenant/service/MeterReadingService` | Rules for readings |
| `tenant/service/BillingService` | Bill calculation, bill lists and details |
| `tenant/service/BillEmailService` | Text of the bill email |
| `tenant/service/BpoService` | Call centres and the areas of their staff |
| `helper/BillerHelper` | Checks that a meter is in an area of the biller |
| `common/util/PhotoStorage` | Saves and loads photos in a private folder |

### What was changed for security, and why

| Class | Before | Now |
|---|---|---|
| `JwtFilter` | Cleared the tenant only if nothing failed; ignored disabled users | `finally`; disabled users and wrong token types are refused |
| `TenantSchemaResolver` | Rebuilt the schema name from the provider's name | Uses the stored name; refuses unknown and inactive tenants |
| `CustomMultiTenantConnectionProvider` | Could lose a connection when switching failed | Always closes it; sets the path every time |
| `SecurityConfig` | Some URLs had no rule and were open to any user | Every URL has a rule; the rest is closed |
| `AuthService`, `TenantAuthService` | Refresh tokens were never saved | Saved at login, checked at refresh, removed at logout |
| `InvitationService` | A CRM agent could invite a tenant's POC | POC only by Sales and above, for their own tenants |
| `TenantService` | Unsafe names, half-finished tenants | Safe names, and failures are undone |
| `MasterCustomerService` | Trusted the `username` parameter | Uses the logged-in customer |
| Location services | Lists showed all locations; one location per head | Heads see their own locations, and may have several |
| `GlobalExceptionHandler` | Sent SQL details to the client | Generic message; details in the log |

## 13. Errors and debugging

### How an error becomes a response

A service throws an exception, for example `throw new NotFoundException("...")`. `GlobalExceptionHandler` turns it into JSON:

| Exception | Status | Meaning |
|---|---|---|
| `BadRequestException`, failed `@Valid` | 400 | The input is wrong |
| `AuthenticationException` | 401 | Not logged in |
| `AuthorizationException`, `ForbiddenException` | 403 | Not allowed |
| `NotFoundException` | 404 | Does not exist |
| `AlreadyExistException`, `ConflictException` | 409 | Already there, or not possible now |
| `TooManyRequestsException` | 429 | Too many logins |
| `MailException` | 503 | The email could not be sent |
| Everything else | 500 | A bug. Details are in the log, not in the response |

401 and 403 from the security filters come from `ErrorResponseWriter`, because filters run before the controllers.

### Common problems

| You see | Look at |
|---|---|
| `Could not resolve placeholder 'DB_URL'` | `.env` is missing, or the profile `local` is not active |
| The start stops with "these tenant schemas could not be updated" | The error above it, then section 9 of `PROJECT_STATUS.md` |
| 401 with a token | Older than 15 minutes, user disabled, provider inactive, or a refresh token was sent |
| 401 at refresh | An `Authorization` header was sent too, a newer login exists, or the user logged out |
| 403 although the role is right | The record is in another area, or belongs to another person |
| 403 for a new endpoint | No rule in `SecurityConfig` |
| 409 when creating a bill | Already billed, no rate, photos missing, or an old reading with a wrong start. The message says which |
| A biller sees no meters | No service area, or area, city, district and state are spelled differently on both sides |
| Call centre staff see no complaints | No area assigned, or the call centre is inactive |
| 429 at login | Wait 15 minutes, or restart the local application |
| `relation "customer" does not exist` | The schema was not switched, or it was switched inside a transaction |

### How to look for a mistake

1. Read the status and message. 400 to 409 are usually a rule that worked.
2. For 500, search the console for `Unexpected error` and read the last `Caused by`.
3. Set a breakpoint in the service method, not in the controller.
4. If data is missing, look at the value of `TenantContext.getCurrentSchema()`. It is often the reason.

Step-by-step examples are at the end of [BACKEND_CODE_WALKTHROUGH.md](BACKEND_CODE_WALKTHROUGH.md).

## 14. Automated tests

175 tests in 18 classes. Start them with `.\mvnw.cmd clean verify`. They need no settings, no installed database and send no email.

```text
IntegrationTest   starts one temporary PostgreSQL and the application, replaces EmailService
   |
   +-- WorkflowTest   helpers: create a provider, a customer, a meter, a reading
         |
         +-- BillingTest, MeterTest, ComplaintTest, CustomerTest, ...
```

- The tests send requests with `MockMvc` through the real filter, the real rules, services and SQL. Only the network and the email are missing.
- A real PostgreSQL is needed, because schemas, row locks and unique indexes are exactly what must be proven.
- **Refused cases matter most:** the wrong role, the wrong area, the other provider, the second bill.
- Some tests send many requests at the same moment: `parallelRequestsCreateOneReadingAndOneBill` and `parallelRequestsOfTwoTenantsNeverMix`.
- Tests about emails check that `EmailService` was called with the right text. They do not prove that Gmail delivers it.
