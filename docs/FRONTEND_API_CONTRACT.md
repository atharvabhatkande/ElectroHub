# Frontend API Contract

Everything the React frontend needs to know about the backend. The tables and types were generated on 26 December 2026
from the running application and from the rules in `SecurityConfig`. All 139 endpoints are listed.
The backend has not changed since then.
The pages that use them are in [FRONTEND_PAGES.md](FRONTEND_PAGES.md).

**Contents:** 1 Basics, 2 Sessions, 3 Roles, 4 Response formats, 5 Lists, 6 Photos, 7 Status values, 8 Endpoints,
9 Request types, 10 Response types, 11 Workflows with examples, 12 Not for the frontend, 13 Things to watch out for

## 1. Basics

| Item | Value |
|---|---|
| Base URL | `http://localhost:8080/electrohub/v1` |
| Format | JSON in both directions, except photos |
| Frontend address | `http://localhost:5173` may call the API directly (CORS). For another address set `FRONTEND_URL` |
| Cookies | None. No CSRF token is needed |
| Interactive documentation | `http://localhost:8080/electrohub/v1/swagger-ui/index.html` |
| Currency | Indian rupees (Rs.), as plain numbers such as `1290.95` |
| Date and time | `2026-12-26T12:08:52.439025`, server time without a zone. `expireAt` of an invitation is UTC and ends with `Z` |
| Month | `2026-12` |

**Headers**

| Header | When |
|---|---|
| `Authorization: Bearer <access token>` | Every request except login, registration and refresh |
| `Content-Type: application/json` | Every request with a JSON body. For photos let the browser set it |
| `X-TENANT-NAME: <tenant ID>` | Only `/tenant/auth/login`, `/register`, `/register/poc` and `/refresh` |

**There are two separate logins.** Platform users (the service company and the customers) use `/platform/auth`. Staff of an
electricity provider use `/tenant/auth`. The accounts and tokens cannot be exchanged.

**How is the tenant chosen?**

| Who | How |
|---|---|
| Provider staff, before login | Header `X-TENANT-NAME`. It contains the tenant **ID** (a UUID), despite its name. The ID is in the invitation email |
| Provider staff, after login | The token. Never send the header or a tenant ID |
| Platform users who work with a provider | The query parameter or body field `tenantId`. Get it from `GET /platform/providers` |

## 2. Sessions

**Log in**

```http
POST /platform/auth/login
{"username": "atharvabhatkande@electrohub.com", "password": "..."}
```

```json
{"data": {"accessToken": "eyJ...", "refreshToken": "eyJ..."}, "errorResponseList": null}
```

`username` is always the email. For provider staff the request is `POST /tenant/auth/login` with the header `X-TENANT-NAME`.

**After login** call `GET /platform/me` or `GET /tenant/me`. Use `role` of the answer to choose the navigation. Do not read roles from
the token.

```json
{"data": {"id": 9, "fullName": "Deep Patil", "email": "deeppatil@electrohub.com", "role": "BILLER", "enabled": true,
          "tenantId": null, "providerName": null, "locations": [{"type": "AREA", "id": 1, "name": "Kothrud"}]},
 "errorResponseList": null}
```

`fullName` can be `null` for old accounts. `locations` is empty for people without a location.

| Token | Lasts | Use |
|---|---|---|
| Access | 15 minutes | Every request |
| Refresh | 7 days | Only for `/refresh` |

**Refresh.** When a request returns 401:

1. Send `POST /platform/auth/refresh` with `{"refreshToken": "..."}`. For provider staff `POST /tenant/auth/refresh` with the header
   `X-TENANT-NAME`.
2. **Do not send an `Authorization` header with it.** An expired access token would be refused with 401 first.
3. The answer is `{"data": {"accessToken": "eyJ..."}}`. The refresh token stays the same.
4. Repeat the original request once. If the refresh also returns 401, delete the tokens and show the login page.
5. If several requests fail together, refresh only once and let the others wait.

**Logout.** `POST /platform/auth/logout` or `/tenant/auth/logout` with the access token and no body. Then delete both tokens. An
access token that was copied before works until it expires.

**One session per user.** The database keeps one refresh token per user. A login on a second device ends the first session after at
most 15 minutes.

**Too many attempts.** After 5 failed logins for the same email from the same address, the login returns **429** for 15 minutes. Show the message.

**Registration.** Everybody needs an invitation. The email contains the code and a link to these frontend pages:

| Page that the frontend must have | Calls | Extra |
|---|---|---|
| `/register` | `POST /platform/auth/register` | |
| `/tenant/register` | `POST /tenant/auth/register` | Tenant ID from the email in `X-TENANT-NAME` |
| `/tenant/register/poc` | `POST /tenant/auth/register/poc` | The same |

The link does not contain the code or tenant ID, so the user copies them from the email. The email must be the invited one. A code works once and
for 50 minutes. After a registration, send the user to the login.

## 3. Roles

`role` in `/me` is the highest role of the user.

| Platform role | Also has the permissions of | Limited to |
|---|---|---|
| `SUPER_ADMIN`, `MANAGEMENT` | Everything below, down to `CUSTOMER` | Nothing |
| `SALES` | The heads, down to `CUSTOMER`. Not the staff list | Own providers |
| `STATE_HEAD` | `DISTRICT_HEAD`, `CITY_HEAD`, down to `CUSTOMER` | Own states |
| `DISTRICT_HEAD` | `CITY_HEAD`, down to `CUSTOMER` | Own districts |
| `CITY_HEAD` | `CRM_AGENT`, `TECHNICIAN`, `BILLER`, `CUSTOMER` | Own cities |
| `CRM_AGENT` | - | Customers they added or invited |
| `TECHNICIAN` | - | Own work |
| `BILLER` | - | Own service areas |
| `CUSTOMER` | - | Own data |

`POC` is in the platform list only because Sales invites the POC. Nobody logs in to the platform as POC.

| Tenant role | May do |
|---|---|
| `POC`, `OPERATIONAL_HEAD` | Everything of the provider: staff, locations, meter types, call centres, all complaints |
| `HIGHER_MANAGER`, `MANAGER`, `PERSONNEL` | Read customers, bills, connections and locations. Complaints **only of their assigned areas** |

The column **Role** in section 8 is the lowest role that the URL accepts. Every role above it is accepted too. The backend checks the
record as well, so a city head still gets 403 for another city. Hiding a button is for convenience only.

## 4. Response formats

**Success**: always this wrapper. `data` is described for each endpoint.

```json
{"data": {"message": "Area created", "id": 12}, "errorResponseList": null}
```

**Error**

```json
{"data": null, "errorResponseList": [
  {"message": "Access Denied", "localDateTime": null, "statusCode": 403}
]}
```

**Validation error**: one entry per problem, with the name of the field.

```json
{"data": null, "errorResponseList": [
  {"field": "description", "message": "Cannot be empty", "localDateTime": "2026-12-26T12:10:36.33", "statusCode": 400},
  {"field": "customerMeterId", "message": "Cannot be null", "localDateTime": "2026-12-26T12:10:36.33", "statusCode": 400}
]}
```

| Status | Meaning | What the frontend does |
|---|---|---|
| 200, 201 | Done; 201 after creating something | Show the result |
| 400 | Invalid input | Show the messages next to the fields, or above the form if `field` is missing |
| 401 | Not logged in, expired, disabled, or wrong password | Refresh once, then the login page. On the login page show the message |
| 403 | Not allowed. Also for an unknown URL | "You are not allowed to do this" |
| 404 | Not found | Show the message |
| 409 | Already exists, or not possible in the current status | Show the message and load the record again |
| 429 | Too many logins | Show the message |
| 500 | Server error | General message |
| 503 | An email could not be sent, so an invitation was not created | "Please try again later" |

Two exceptions: a wrong HTTP method (405) and a wrong content type (415) return Spring's own format
`{"timestamp", "status", "error", "path"}`. They mean a mistake in the frontend code.

## 5. Lists

In section 8, **+P** means paging and **+S** means sorting.

| Parameter | Meaning | Default |
|---|---|---|
| `page` | Starts at 0. In some URLs it is the path part `{pageNo}`, and in two it is the query parameter `pageNo` | 0 |
| `size` | 1 to 100, otherwise 400 | 5 |
| `name` | The sort field, **not** a search text. An unknown field returns 400 | `id` |
| `sortDirection` | `asc` or `desc` | `desc` |

`id` always works as a sort field. Others are listed at the endpoint. Lists with **+P** only are sorted by `id`, oldest first.

**Normal list**: `Page<T>`

```json
{"data": {"data": [{"billId": 1}], "page": 0, "size": 5, "totalElements": 1, "totalPages": 1, "last": true}, "errorResponseList": null}
```

**Grouped lists.** Location lists are trees: state, districts, cities, areas. `size` counts the innermost records, so 5 areas of one city are one
tree with 5 leaves. The same city can appear again on the next page.

**Lists without totals.** Some tenant lists return the array or tree directly. The type in section 8 is then not `Page<...>`. There is no
total count: load `size=100` for select boxes. For paging, the last page is reached when fewer than `size` innermost records arrive.

An empty list is 200 with an empty array.

## 6. Photos

**Upload**: one file per request.

```js
const form = new FormData();
form.append("photo", file);
await api.post(`/platform/biller/meter/readings/${readingId}/photos`, form, { params: { tenantId } });
```

- JPEG or PNG, at most 5 MB. Otherwise 400.
- The meter type says how many photos are needed (`photosRequired`) and how many seconds must be between two (`photosInterval`). Too early returns 409.
- After the bill is created, no photo can be added (409).

**Show**: a photo needs the token, so `<img src="...">` with the API address does not work.

```js
const { data } = await api.get(`/platform/biller/meter/photos/${photoId}`, { params: { tenantId }, responseType: "blob" });
image.src = URL.createObjectURL(data);   // later: URL.revokeObjectURL(image.src)
```

Only the biller of the area and the platform roles above can open photos, not the customer or the provider.

## 7. Status values

```ts
type ComplaintStatus = "PENDING" | "RESOLVED" | "ESCALATED" | "ASSIGNED" | "IN_PROGRESS" | "FIXED"
type TenantRole = "POC" | "OPERATIONAL_HEAD" | "HIGHER_MANAGER" | "MANAGER" | "PERSONNEL"
type PlatformRole = "SUPER_ADMIN" | "MANAGEMENT" | "SALES" | "STATE_HEAD" | "DISTRICT_HEAD" | "CITY_HEAD" | "CRM_AGENT" | "TECHNICIAN" | "BILLER" | "CUSTOMER" | "POC"
type ConnectionRequestStatus = "PENDING" | "COMPLETED" | "ASSIGNED"
type MeterConnectionStatus = "PENDING" | "INSTALLED" | "CANCELLED" | "DISABLED"
type BillingStatus = "PAID" | "DUE" | "PENDING"
type CustomerMeterStatus = "ACTIVE" | "FAULTY" | "CLOSED"
type ServiceType = "TECHNICIAN" | "BILLER"
type InvitationStatus = "PENDING" | "EXPIRED"
type LocationType = "STATE" | "DISTRICT" | "CITY" | "AREA"
```

| Value | Meaning |
|---|---|
| `ComplaintStatus` | `PENDING` new, `ASSIGNED` technician sent, `IN_PROGRESS` work started, `FIXED` technician is done, `RESOLVED` closed, `ESCALATED` with the next level |
| `MeterConnectionStatus` | `PENDING` no meter yet, `INSTALLED`. Nothing sets the other two today |
| `ConnectionRequestStatus` | The technician's job: `ASSIGNED`, `COMPLETED`. Nothing sets `PENDING` today |
| `CustomerMeterStatus` | `ACTIVE`. Nothing sets the other two today |
| `BillingStatus` | Customer bill: always `PENDING`, payments are not part of the project. Provider invoice: Management sets the value |

```text
PENDING -> ASSIGNED -> IN_PROGRESS -> FIXED -> RESOLVED
   |                                    |
   +-----------> ESCALATED <------------+     then the next level assigns again
```

`handlerRole` of a complaint is the level that must act: `PERSONNEL`, `MANAGER` or `HIGHER_MANAGER`. Lower levels can read it but no longer
change it. `POC` and `OPERATIONAL_HEAD` can always act.

## 8. Endpoints

`*` after a query parameter means required. Body and result types are in sections 9 and 10.

### Authentication

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| POST `/platform/auth/login` | public |  | `LoginRequest` | `LoginResponseTokens` | Log in. See section 2 |
| POST `/platform/auth/refresh` | public |  | `RefreshTokenRequest` | `AccessTokenResponse` | New access token |
| POST `/platform/auth/logout` | public |  |  | `LogoutResponse` | Ends the session. Send the access token |
| POST `/platform/auth/register` | public |  | `RegisterRequest` | `RegisterResponse` | Create the account with an invitation code |
| POST `/tenant/auth/login` | public |  | `LoginRequest` | `LoginResponseTokens` | Log in. Header `X-TENANT-NAME` |
| POST `/tenant/auth/refresh` | public |  | `RefreshTokenRequest` | `AccessTokenResponse` | New access token. Header `X-TENANT-NAME` |
| POST `/tenant/auth/logout` | public |  |  | `LogoutResponse` | Ends the session. Send the access token |
| POST `/tenant/auth/register` | public |  | `TenantRegisterRequest` | `TenantRegisterResponse` | Staff registration. Header `X-TENANT-NAME` |
| POST `/tenant/auth/register/poc` | public |  | `TenantRegisterRequest` | `TenantRegisterResponse` | Registration of the POC. Header `X-TENANT-NAME` |

### Current user and providers

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| GET `/platform/me` | every platform user |  |  | `CurrentUserResponse` | Who am I, role, own locations |
| PATCH `/platform/me` | every platform user |  | `NameUpdateRequest` | `CurrentUserResponse` | Change the own name |
| GET `/tenant/me` | every tenant user |  |  | `CurrentUserResponse` | Who am I, role, provider, assigned areas |
| PATCH `/tenant/me` | every tenant user |  | `NameUpdateRequest` | `CurrentUserResponse` | Change the own name |
| GET `/platform/providers` | every platform user | +P |  | `Page<ProviderResponse>` | IDs and names of active providers for a select box. A customer sees only their own providers |

### Platform: staff and invitations

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| GET `/platform/staff` | CITY_HEAD | `role`, `stateId`, `districtId`, `cityId`, +P +S |  | `Page<StaffResponse>` | Staff list. Not for SALES. Heads see only their own staff. Sort: id, username, fullName |
| GET `/platform/staff/{staffId}` | CITY_HEAD |  |  | `StaffDetailsResponse` | Details with locations |
| PATCH `/platform/staff/{staffId}/status` | MANAGEMENT |  | `AccountStatusRequest` | `StaffResponse` | Enable or disable a person of a lower role |
| GET `/platform/invite` | CRM_AGENT | +P +S |  | `Page<InvitationDetailsResponse>` | Open invitations. Management sees all, others their own |
| POST `/platform/invite` | CRM_AGENT |  | `InvitationRequest` | `InvitationResponse` | Invite somebody of a lower role. A CRM agent may invite only `CUSTOMER`. `tenantId` only for role `POC` |

### Platform: locations and service areas

The names of the heads are emails. If the person has no account yet, they are invited, and become the head when they register.
Creating a state, district or city can therefore take a moment, because an email is sent.

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| POST `/platform/state` | MANAGEMENT |  | `StateRequest` | `SingleResponse` | Create, and assign or invite the head |
| GET `/platform/state` | STATE_HEAD | +P +S |  | `Page<StateResponse>` | States, limited to the own ones for a head |
| GET `/platform/state/{stateId}` | STATE_HEAD |  |  | `StateResponse` | One state |
| PATCH `/platform/state/{stateId}/assign/state-head` | MANAGEMENT |  | `StateHeadAssignRequest` | `SingleResponse` | Another registered head |
| POST `/platform/district` | STATE_HEAD |  | `DistrictRequest` | `SingleResponse` | Create in a state that the user heads |
| GET `/platform/district` | DISTRICT_HEAD | +P +S |  | `Page<DistrictResponse>` | Districts the user may see |
| GET `/platform/district/{districtId}` | DISTRICT_HEAD |  |  | `DistrictResponse` | One district |
| GET `/platform/district/state/{stateId}` | STATE_HEAD | +P +S |  | `Page<DistrictResponse>` | Districts of a state |
| PATCH `/platform/district/{districtId}/assign/district-head` | STATE_HEAD |  | `DistrictHeadAssignRequest` | `SingleResponse` | Another registered head |
| POST `/platform/city` | DISTRICT_HEAD |  | `CityRequest` | `SingleResponse` | Create in a district that the user heads |
| GET `/platform/city` | CITY_HEAD | +P +S |  | `Page<StateDistrictCityResponse>` | Cities the user may see, grouped |
| GET `/platform/city/{cityId}` | CITY_HEAD |  |  | `CityResponse` | One city |
| GET `/platform/city/state/{stateId}/page/{pageNo}` | STATE_HEAD | +P |  | `StateDistrictCityResponse` | Cities of a state, grouped |
| GET `/platform/city/district/{districtId}/page/{pageNo}` | DISTRICT_HEAD | +P |  | `DistrictCityResponse` | Cities of a district |
| PATCH `/platform/city/{cityId}/assign/city-head` | DISTRICT_HEAD |  | `CityHeadAssignRequest` | `SingleResponse` | Another registered head |
| POST `/platform/area` | CITY_HEAD |  | `AreaRequest` | `SingleResponse` | Create in a city that the user heads |
| GET `/platform/area` | CITY_HEAD | +P +S |  | `Page<StateDistrictCityAreaResponse>` | Areas the user may see, grouped |
| GET `/platform/area/{areaId}` | CITY_HEAD |  |  | `AreaResponse` | One area |
| GET `/platform/area/state/{stateId}/page/{pageNo}` | STATE_HEAD | +P |  | `StateDistrictCityAreaResponse` | Areas of a state, grouped |
| GET `/platform/area/district/{districtId}/page/{pageNo}` | DISTRICT_HEAD | +P |  | `DistrictCityAreaResponse` | Areas of a district, grouped |
| GET `/platform/area/city/{cityId}/page/{pageNo}` | CITY_HEAD | +P |  | `CityAreaResponse` | Areas of a city |
| POST `/platform/service-area` | CITY_HEAD |  | `ServiceAreaRequest` | `SingleResponse` | Technician or biller for an area of an own city |
| GET `/platform/service-area` | CITY_HEAD | +P +S |  | `Page<StateDistrictCityServiceAreaResponse>` | Service areas the user may see, grouped |
| GET `/platform/service-area/{serviceAreaId}` | CITY_HEAD |  |  | `ServiceAreaResponse` | One service area |
| GET `/platform/service-area/state/{stateId}/page/{pageNo}` | STATE_HEAD | +P |  | `StateDistrictCityServiceAreaResponse` | Of a state, grouped |
| GET `/platform/service-area/district/{districtId}/page/{pageNo}` | DISTRICT_HEAD | +P |  | `DistrictCityServiceAreaResponse` | Of a district, grouped |
| GET `/platform/service-area/city/{cityId}/page/{pageNo}` | CITY_HEAD | +P |  | `CityServiceAreaResponse` | Of a city |
| GET `/platform/service-area/employee/{serviceType}/area/{areaId}` | CITY_HEAD | +P +S |  | `Page<EmployeeServiceAreaResponse>` | People of an area, to choose a technician. `serviceType` is `TECHNICIAN` or `BILLER` |

### Platform: providers, portfolios and invoices

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| POST `/platform/tenant/onboard` | SALES |  | `TenantOnBoardRequest` | `SingleResponse` | New provider: creates its schema and invites the POC. Can take some seconds |
| GET `/platform/tenant/page/{pageNo}` | SALES | +P +S |  | `Page<TenantResponse>` | Providers. Sales sees only their own |
| GET `/platform/tenant/{tenantId}` | SALES |  |  | `TenantResponse` | One provider |
| PATCH `/platform/tenant/{tenantId}` | SALES |  | `TenantUpdateRequest` | `UpdateResponse` | Rename, activate or deactivate |
| GET `/platform/portfolio` | SALES | +P +S |  | `Page<PortfolioResponse>` | Which sales person looks after which provider |
| GET `/platform/portfolio/{portfolioId}` | SALES |  |  | `PortfolioResponse` | One assignment |
| POST `/platform/portfolio` | MANAGEMENT |  | `PortfolioAssignRequest` | `SingleResponse` | Assign a sales person |
| PATCH `/platform/portfolio/{portfolioId}` | MANAGEMENT |  | `PortfolioUpdateRequest` | `SingleResponse` | Change or deactivate |
| POST `/platform/tenant-billing` | MANAGEMENT |  | `GenerateBillRequest` | `SingleResponse` | Invoice for a provider (not a customer bill) |
| GET `/platform/tenant-billing/page/{pageNo}` | MANAGEMENT | +P +S |  | `Page<AllTenantBillingResponse>` | Invoices, grouped by provider |
| GET `/platform/tenant-billing/tenant/{tenantId}/page/{pageNo}` | MANAGEMENT | +P +S |  | `Page<TenantBillingResponse>` | Invoices of one provider |
| PATCH `/platform/tenant-billing/status/{billingId}` | MANAGEMENT |  | `TenantBillingStatusUpdateRequest` | `SingleResponse` | Set `PAID`, `DUE` or `PENDING` |

### CRM

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| GET `/platform/crm/customer` | CRM_AGENT | `tenantId`*, `search`, `cityId`, `areaId`, +P +S |  | `Page<CustomerResponse>` | Customers the user may see. `search`: name, email or mobile. Sort: id, name, username |
| GET `/platform/crm/customer/{customerId}` | CRM_AGENT | `tenantId`* |  | `CustomerDetailsResponse` | Details with addresses and connections |
| PATCH `/platform/crm/customer/{customerId}` | CRM_AGENT | `tenantId`* | `CustomerUpdateRequest` | `SingleResponse` | Change name and mobile number |
| POST `/platform/crm/customer/on-board` | CRM_AGENT |  | `CustomerOnBoardRequest` | `SingleResponse` | Register an invited customer with a provider |
| GET `/platform/crm/tenant/locations` | CRM_AGENT | `tenantId`*, `search`, +P |  | `Page<TenantLocationResponse>` | Areas of the provider with all four IDs, for the registration form |
| GET `/platform/crm/tenant/meter-details` | CRM_AGENT | `tenantId`*, +P +S |  | `Page<CrmMeterDetailsResponse>` | Meter types with rates, for comparing providers |
| POST `/platform/crm/meter-connection` | CRM_AGENT |  | `MeterConnectionRequest` | `SingleResponse` | Request a meter for an address |

### City head: installations

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| GET `/platform/city-head` | CITY_HEAD | `connectionStatus`*, `username`*, `areaId`*, `tenantId`*, +P +S |  | `Page<CustomerMeterConnectionResponse>` | Connections of one customer in an area. `areaId` is a platform area, `username` the customer email |
| GET `/platform/city-head/area` | CITY_HEAD | `connectionStatus`*, `areaName`*, `tenantId`*, `pageNo`*, +P +S |  | `Page<CustomerMeterConnectionResponseForArea>` | Connections of an area. `pageNo` instead of `page` |
| GET `/platform/city-head/all` | CITY_HEAD | `connectionStatus`*, `cityName`*, `tenantId`*, `pageNo`*, +P +S |  | `Page<AllCustomerMeterConnectionResponse>` | Connections of a city, grouped by customer. `pageNo` instead of `page` |
| GET `/platform/city-head/assigned` | CITY_HEAD | `tenantId`*, +P +S |  | `Page<ConnectionRequestResponse>` | Installations the user assigned |
| POST `/platform/city-head/assign/technician` | CITY_HEAD |  | `CustomerMeterConnectionRequestDto` | `SingleResponse` | Send a technician |
| PATCH `/platform/city-head/assign/technician` | CITY_HEAD |  | `CustomerMeterConnectionRequestDto` | `SingleResponse` | Send another technician instead |

### Technician

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| GET `/platform/technician/{technicianId}` | TECHNICIAN | `tenantId`*, +P +S |  | `Page<CustomerDetailsForInstallation>` | Own installations. `technicianId` is the own ID from `/platform/me` |
| POST `/platform/technician/install-meter/connection/{customerMeterConnectionRequestId}` | TECHNICIAN | `tenantId`* | `MeterInstallationRequest` | `SingleResponse` | Install the meter. The path needs `meterConnectionRequestId` of the list above |
| GET `/platform/technician/complaints` | TECHNICIAN | `tenantId`*, `status`, +P +S |  | `Page<ComplaintWorkResponse>` | Own complaint work. Sort: id, createdAt |
| PATCH `/platform/technician/complaints/{complaintId}` | TECHNICIAN | `tenantId`* | `ComplaintWorkRequest` | `SingleResponse` | Only `IN_PROGRESS` or `FIXED` |

### Biller

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| GET `/platform/biller` | BILLER | `tenantId`*, `areaName`*, +P +S |  | `Page<CustomerMeterResponseForBill>` | Meters of an own area, with rate and photo rules |
| POST `/platform/biller/meter/generate-reading` | BILLER | `tenantId`* | `MeterReadingRequest` | `SingleResponse` | Enter the reading of this month |
| PATCH `/platform/biller/meter/readings/{readingId}` | BILLER | `tenantId`* | `MeterReadingUpdateRequest` | `SingleResponse` | Correct the latest reading before it is billed |
| GET `/platform/biller/meter/{meterNo}/readings` | BILLER | `tenantId`*, +P +S |  | `Page<MeterReadingResponseForBiller>` | History of a meter. Sort: id, readingDate, currentReading |
| GET `/platform/biller/meter/meter-readings/biller/{billerId}` | BILLER | `tenantId`*, `areaName`*, +P +S |  | `Page<MeterReadingResponseForBiller>` | Own readings in an area. `billerId` is the own ID. Same sort fields |
| POST `/platform/biller/meter/readings/{readingId}/photos` | BILLER | `tenantId`* | multipart, part `photo` | `SingleResponse` | Upload one photo. See section 6 |
| GET `/platform/biller/meter/readings/{readingId}/photos` | BILLER | `tenantId`* |  | `MeterReadingPhotoResponse[]` | IDs of the photos |
| GET `/platform/biller/meter/photos/{photoId}` | BILLER | `tenantId`* |  | `image file` | The image itself, not JSON |
| POST `/platform/biller/meter/generate-bill` | BILLER | `tenantId`* | `CustomerMeterBillRequest` | `SingleResponse` | Create the bill and email it. `id` is the bill ID |
| GET `/platform/biller/bills` | BILLER | `tenantId`*, `areaName`*, `meterNo`, `status`, `month`, +P +S |  | `Page<CustomerMeterBillResponse>` | Bills of an own area. Sort: id, generatedAt, dueDate, totalAmount |
| GET `/platform/biller/bills/{billId}` | BILLER | `tenantId`* |  | `CustomerMeterBillResponse` | One bill |
| POST `/platform/biller/bills/{billId}/email` | BILLER | `tenantId`* |  | `SingleResponse` | Send the email again |

### Customer

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| GET `/platform/customer/profile` | CUSTOMER | `tenantId`* |  | `CustomerDetailsResponse` | Own contract data, addresses, connections |
| GET `/platform/customer/meters` | CUSTOMER | `tenantId`*, +P +S |  | `Page<CustomerMeterResponse>` | Own meters |
| GET `/platform/customer/bills` | CUSTOMER | `tenantId`*, `meterNo`, `status`, `month`, +P +S |  | `Page<CustomerMeterBillResponse>` | Own bills. Sort: id, generatedAt, dueDate, totalAmount |
| GET `/platform/customer/bills/{billId}` | CUSTOMER | `tenantId`* |  | `CustomerMeterBillResponse` | One own bill |
| GET `/platform/customer/complaints` | CUSTOMER | `tenantId`*, `status`, +P +S |  | `Page<ComplaintResponse>` | Own complaints. Sort: id, createdAt |
| GET `/platform/customer/complaints/{complaintId}` | CUSTOMER | `tenantId`* |  | `ComplaintResponse` | One own complaint |
| POST `/platform/customer/complaints` | CUSTOMER | `tenantId`* | `ComplaintRequest` | `SingleResponse` | New complaint about an installed meter (`customerMeterId`) |

### Tenant: staff and invitations

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| GET `/tenant/staff` | OPERATIONAL_HEAD | `role`, `enabled`, `search`, +P +S |  | `Page<TenantStaffResponse>` | Staff of the provider. Sort: id, username, fullName |
| GET `/tenant/staff/{staffId}` | OPERATIONAL_HEAD |  |  | `TenantStaffResponse` | One person |
| PATCH `/tenant/staff/{staffId}/status` | OPERATIONAL_HEAD |  | `AccountStatusRequest` | `TenantStaffResponse` | Enable or disable a person of a lower role |
| GET `/tenant/invite` | OPERATIONAL_HEAD | +P +S |  | `Page<TenantInvitationDetailsResponse>` | Open invitations |
| POST `/tenant/invite` | OPERATIONAL_HEAD |  | `TenantInvitationRequest` | `InvitationResponse` | Invite somebody of a lower role |

### Tenant: locations

Lists here have no totals, see section 5.

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| POST `/tenant/state` | OPERATIONAL_HEAD |  | `TenantStateRequest` | `SingleResponse` | Create |
| GET `/tenant/state/page/{pageNo}` | OPERATIONAL_HEAD | +P |  | `TenantStateResponse[]` | All states |
| GET `/tenant/state/{stateId}` | OPERATIONAL_HEAD |  |  | `TenantStateResponse` | One state |
| POST `/tenant/district` | OPERATIONAL_HEAD |  | `TenantDistrictRequest` | `SingleResponse` | Create |
| GET `/tenant/district/page/{pageNo}` | every tenant user | +P |  | `TenantStateDistrictResponse[]` | All, grouped by state |
| GET `/tenant/district/{districtId}` | every tenant user |  |  | `TenantDistrictResponse` | One district |
| GET `/tenant/district/state/{stateId}/page/{pageNo}` | every tenant user | +P |  | `TenantStateDistrictResponse` | Of a state |
| POST `/tenant/city` | OPERATIONAL_HEAD |  | `TenantCityRequest` | `SingleResponse` | Create |
| GET `/tenant/city/page/{pageNo}` | every tenant user | +P |  | `TenantStateDistrictCityResponse[]` | All, grouped |
| GET `/tenant/city/{cityId}` | every tenant user |  |  | `TenantCityResponse` | One city |
| GET `/tenant/city/state/{stateId}/page/{pageNo}` | every tenant user | +P |  | `TenantStateDistrictCityResponse` | Of a state |
| GET `/tenant/city/district/{districtId}/page/{pageNo}` | every tenant user | +P |  | `TenantDistrictCityResponse` | Of a district |
| POST `/tenant/area` | OPERATIONAL_HEAD |  | `TenantAreaRequest` | `SingleResponse` | Create. Names must be spelled like the platform locations |
| GET `/tenant/area/page/{pageNo}` | every tenant user | +P |  | `TenantStateDistrictCityAreaResponse[]` | All, grouped |
| GET `/tenant/area/{areaId}` | every tenant user |  |  | `TenantAreaResponse` | One area |
| GET `/tenant/area/state/{stateId}/page/{pageNo}` | every tenant user | +P |  | `TenantStateDistrictCityAreaResponse` | Of a state |
| GET `/tenant/area/district/{districtId}/page/{pageNo}` | every tenant user | +P |  | `TenantDistrictCityAreaResponse` | Of a district |
| GET `/tenant/area/city/{cityId}/page/{pageNo}` | every tenant user | +P |  | `TenantCityAreaResponse` | Of a city |

### Tenant: meter types, customers, connections and bills

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| POST `/tenant/meter-type` | OPERATIONAL_HEAD |  | `MeterTypeRequest` | `SingleResponse` | New meter type with rate |
| PATCH `/tenant/meter-type` | OPERATIONAL_HEAD |  | `MeterUpdateRequest` | `SingleResponse` | Change it. The ID is in the body |
| GET `/tenant/meter-type/page/{pageNo}` | OPERATIONAL_HEAD | +P |  | `MeterTypeResponse[]` | All meter types |
| GET `/tenant/meter-type/{meterTypeId}` | OPERATIONAL_HEAD |  |  | `MeterTypeResponse` | One meter type |
| GET `/tenant/customer` | every tenant user | `search`, `cityId`, `areaId`, +P +S |  | `Page<CustomerResponse>` | Customers. `search`: name, email or mobile. Sort: id, name, username |
| GET `/tenant/customer/{customerId}` | every tenant user |  |  | `CustomerDetailsResponse` | Details with addresses and connections |
| GET `/tenant/meter-connection/{connectionId}` | every tenant user |  |  | `MeterInstallationResponse` | One connection |
| GET `/tenant/meter-connection/customer/{customerId}/page/{pageNo}` | every tenant user | +P |  | `MeterInstallationResponse[]` | Connections of a customer |
| GET `/tenant/bill` | every tenant user | `customerId`, `meterNo`, `status`, `month`, +P +S |  | `Page<CustomerMeterBillResponse>` | Bills, read only. Sort: id, generatedAt, dueDate, totalAmount |
| GET `/tenant/bill/{billId}` | every tenant user |  |  | `CustomerMeterBillResponse` | One bill |

### Tenant: complaints

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| GET `/tenant/complaint` | every tenant user | `status`, `handlerRole`, `customerId`, +P +S |  | `Page<ComplaintResponse>` | Complaints. Call centre roles see only their assigned areas. Sort: id, createdAt |
| GET `/tenant/complaint/{complaintId}` | every tenant user |  |  | `ComplaintDetailsResponse` | Details with address and assignment history |
| GET `/tenant/complaint/{complaintId}/technicians` | every tenant user |  |  | `TechnicianResponse[]` | Technicians who may be sent |
| POST `/tenant/complaint/{complaintId}/assign` | every tenant user |  | `ComplaintAssignRequest` | `SingleResponse` | Send or replace the technician |
| PATCH `/tenant/complaint/{complaintId}/escalate` | every tenant user |  |  | `SingleResponse` | Hand over to the next level |
| PATCH `/tenant/complaint/{complaintId}/resolve` | every tenant user |  | `ComplaintResolveRequest` | `SingleResponse` | Close a `FIXED` complaint |

### Tenant: call centres

| Endpoint | Role | Query | Body | `data` | Purpose |
|---|---|---|---|---|---|
| GET `/tenant/bpo` | OPERATIONAL_HEAD | +P |  | `Page<BpoResponse>` | Call centres |
| POST `/tenant/bpo` | OPERATIONAL_HEAD |  | `BpoRequest` | `SingleResponse` | New call centre, one per state |
| PATCH `/tenant/bpo/{bpoId}` | OPERATIONAL_HEAD |  | `BpoUpdateRequest` | `BpoResponse` | Rename, activate or deactivate |
| GET `/tenant/bpo/{bpoId}/staff` | OPERATIONAL_HEAD |  |  | `BpoStaffResponse[]` | People with their areas |
| PUT `/tenant/bpo/{bpoId}/staff/{staffId}` | OPERATIONAL_HEAD |  | `BpoStaffRequest` | `SingleResponse` | Replace all areas of a person. An empty list removes them |

## 9. Request types

`?` means optional. In a `PATCH` request you may leave out an optional field that should not change. `CustomerUpdateRequest` always needs both fields.

```ts
type AccountStatusRequest = { enabled: boolean }
type AreaRequest = { areaName: string; cityId: number; pincode: string }
type BpoRequest = { bpoName: string; stateId: number }
type BpoStaffRequest = { areaIds: number[] }
type BpoUpdateRequest = { bpoName?: string; active?: boolean }
type CityHeadAssignRequest = { cityHeadEmail: string }
type CityRequest = { cityName: string; districtId: number; cityHeadEmail: string }
type ComplaintAssignRequest = { technicianId: number }
type ComplaintRequest = { customerMeterId: number; description: string }
type ComplaintResolveRequest = { resolutionNote: string }
type ComplaintWorkRequest = { status: ComplaintStatus; note?: string }
type CustomerMeterBillRequest = { meterNo: string; meterReadingId: number }
type CustomerOnBoardRequest = { username: string; tenantId: string; customerName: string; mobileNo: string; stateId: number; districtId: number; cityId: number; areaId: number; addressLine: string; landMark?: string }
type CustomerUpdateRequest = { customerName: string; mobileNo: string }
type DistrictHeadAssignRequest = { districtHeadEmail: string }
type DistrictRequest = { stateId: number; districtName: string; districtHeadEmail: string }
type GenerateBillRequest = { tenantId: string; amount: number; dueDate: string }
type InvitationRequest = { email: string; tenantId?: string; role: PlatformRole }
type LoginRequest = { username: string; password: string }
type MeterConnectionRequest = { tenantId: string; customerEmail: string; meterTypeId: number; addressId: number }
type MeterInstallationRequest = { initialReading: number }
type MeterReadingRequest = { meterNo: string; currentReading: number; latitude?: number; longitude?: number }
type MeterReadingUpdateRequest = { currentReading: number }
type MeterTypeRequest = { meterName: string; description: string; ratePerUnit: number; fixedCharge: number; photosRequired?: number; photosInterval?: number }
type MeterUpdateRequest = { meterTypeId: number; meterName?: string; description?: string; ratePerUnit?: number; fixedCharge?: number; photosRequired?: number; photosInterval?: number }
type NameUpdateRequest = { fullName: string }
type PortfolioAssignRequest = { tenantId: string; salesPersonEmail: string }
type PortfolioUpdateRequest = { tenantId?: string; salesPersonEmail?: string; isActive?: boolean }
type RefreshTokenRequest = { refreshToken: string }
type RegisterRequest = { username: string; password: string; code: string; fullName: string }
type ServiceAreaRequest = { areaId: number; employeeEmail: string; serviceType: ServiceType }
type StateHeadAssignRequest = { stateHeadEmail: string }
type StateRequest = { name: string; stateHeadEmail: string }
type TenantAreaRequest = { areaName: string; pincode: string; cityId: number }
type TenantBillingStatusUpdateRequest = { billingStatus: BillingStatus }
type TenantCityRequest = { cityName: string; districtId: number }
type TenantDistrictRequest = { districtName: string; stateId: number }
type TenantInvitationRequest = { email: string; role: TenantRole }
type TenantOnBoardRequest = { providerName: string; tenantPocEmail: string }
type TenantRegisterRequest = { username: string; password: string; code: string; fullName: string }
type TenantStateRequest = { stateName: string }
type TenantUpdateRequest = { providerName?: string; isActive?: boolean }
```

**Limits**

| Field | Rule |
|---|---|
| `password` | At least 6 characters |
| `fullName` | 2 to 100 letters; spaces, dots, apostrophes and hyphens are allowed |
| `providerName` | 2 to 50 letters, digits and spaces, starting with a letter |
| `mobileNo` | 10 to 15 digits, may start with `+` |
| `customerName`, `bpoName` | At most 100 characters |
| `addressLine`, `landMark` | At most 255 characters |
| `description` of a complaint | At most 1000 characters |
| `note`, `resolutionNote` | At most 500 characters |
| `ratePerUnit` | More than 0, at most 4 decimals |
| `fixedCharge` | 0 or more, at most 2 decimals |
| `amount` of an invoice | More than 0, at most 2 decimals |
| `dueDate` of an invoice | In the future, for example `2030-01-31T00:00:00` |
| `currentReading`, `initialReading` | Whole number, 0 or more |
| `latitude`, `longitude` | -90 to 90 and -180 to 180. Both or none |
| `status` in `ComplaintWorkRequest` | Only `IN_PROGRESS` or `FIXED` |
| `role` in an invitation | Lower than the own role |

## 10. Response types

Any field without a value is `null`. Numbers with decimals are normal JSON numbers; show amounts with two decimals and do not calculate with them.

```ts
type ApiResponse<T> = { data: T | null; errorResponseList: ApiError[] | null }
type ApiError = { message: string; localDateTime: string | null; statusCode: number; field?: string }
type Page<T> = { data: T[]; page: number; size: number; totalElements: number; totalPages: number; last: boolean }
```

```ts
type AccessTokenResponse = { accessToken: string }
type AllCustomerMeterConnectionResponse = { customerName: string; customerEmail: string; meters: CustomerMeterResponse[] }
type AllTenantBillingResponse = { tenantId: string; providerName: string; bills: TenantBillResponse[] }
type AreaResponse = { areaId: number; areaName: string; pincode: string; city: CityResponse }
type BpoResponse = { bpoId: number; bpoName: string; stateId: number; stateName: string; active: boolean }
type BpoStaffResponse = { staff: TenantStaffResponse; areas: TenantLocationResponse[] }
type CityAreaResponse = { cityId: number; cityName: string; areas: AreaResponse[] }
type CityResponse = { cityName: string; cityHeadEmail: string; cityId: number }
type CityResponseItem = { cityName: string; cityHeadEmail: string; cityId: number }
type CityServiceAreaResponse = { cityId: number; cityName: string; serviceAreas: ServiceAreaResponse[] }
type ComplaintAssignmentResponse = { technicianId: number; technicianName: string; technicianEmail: string; assignedBy: string; assignedAt: string; completedAt: string; note: string }
type ComplaintDetailsResponse = { complaint: ComplaintResponse; customerMobileNo: string; address: CustomerAddressResponse; assignments: ComplaintAssignmentResponse[] }
type ComplaintResponse = { complaintId: number; customerId: number; customerName: string; meterNo: string; area: string; description: string; status: ComplaintStatus; handlerRole: TenantRole; technicianId: number; technicianName: string; createdAt: string; resolvedAt: string; resolutionNote: string }
type ComplaintWorkResponse = { complaintId: number; description: string; status: ComplaintStatus; customerName: string; customerMobileNo: string; meterNo: string; address: CustomerAddressResponse }
type ConnectionRequestResponse = { requestId: number; customerMeterConnectionId: number; customerEmail: string; technicianId: number; technicianName: string; requestStatus: ConnectionRequestStatus; assignedAt: string; completedAt: string }
type CrmMeterDetailsResponse = { meterTypeId: number; meterName: string; description: string; ratePerUnit: number; fixedCharge: number }
type CurrentUserResponse = { id: number; fullName: string; email: string; role: string; enabled: boolean; tenantId: string; providerName: string; locations: LocationResponse[] }
type CustomerAddressResponse = { addressId: number; state: string; district: string; city: string; area: string; pincode: string; addressLine: string; landMark: string }
type CustomerConnectionResponse = { connectionId: number; addressId: number; meterTypeId: number; meterType: string; connectionStatus: MeterConnectionStatus; customerMeterId: number; meterNo: string }
type CustomerDetailsForInstallation = { meterConnectionRequestId: number; meterConnectionId: number; requestStatus: ConnectionRequestStatus; customerName: string; customerEmail: string; meterType: string; address: CustomerAddressResponse }
type CustomerDetailsResponse = { customerId: number; customerName: string; customerEmail: string; mobileNo: string; active: boolean; addresses: CustomerAddressResponse[]; connections: CustomerConnectionResponse[] }
type CustomerMeterBillResponse = { billId: number; billNumber: string; customerName: string; customerEmail: string; meterNumber: string; meterType: string; billingMonth: string; previousReading: number; currentReading: number; unitsConsumed: number; ratePerUnit: number; amount: number; taxPercent: number; tax: number; fixedCharge: number; totalAmount: number; billStatus: BillingStatus; generatedAt: string; dueDate: string }
type CustomerMeterConnectionRequestDto = { customerEmail: string; customerMeterConnectionId: number; technicianId: number; tenantId: string }
type CustomerMeterConnectionResponse = { customerMeterConnectionId: number; customerEmail: string; meterTypeId: number; meterType: string; meterDescription: string; customerArea: string }
type CustomerMeterConnectionResponseForArea = { customerMeterConnectionId: number; customerEmail: string; meterTypeId: number; meterType: string; meterDescription: string }
type CustomerMeterResponse = { customerMeterConnectionId: number; customerMeterId: number; meterNo: string; meterStatus: CustomerMeterStatus; initialReading: number; installationDate: string; meterTypeId: number; meterType: string; meterDescription: string; customerArea: string }
type CustomerMeterResponseForBill = { customerName: string; customerEmail: string; meter: MeterResponseForBill; address: CustomerAddressResponse }
type CustomerResponse = { customerId: number; customerName: string; customerEmail: string; mobileNo: string; active: boolean }
type DistrictCityAreaResponse = { districtId: number; districtName: string; cities: CityAreaResponse[] }
type DistrictCityResponse = { districtId: number; districtName: string; cityResponse: CityResponseItem[] }
type DistrictCityResponseItem = { districtId: number; districtName: string; districtHeadEmail: string; cityResponse: CityResponseItem[] }
type DistrictCityServiceAreaResponse = { districtId: number; districtName: string; cities: CityServiceAreaResponse[] }
type DistrictResponse = { districtId: number; districtName: string; state: StateResponse; districtHeadEmail: string }
type EmployeeServiceAreaResponse = { employeeId: number; employeeName: string } // employeeName is the email
type InvitationDetailsResponse = { invitationId: number; email: string; role: PlatformRole; status: InvitationStatus; expireAt: string; invitedBy: string; tenantId: string; location: LocationResponse }
type InvitationResponse = { message: string }
type LocationResponse = { type: LocationType; id: number; name: string }
type LoginResponseTokens = { accessToken: string; refreshToken: string }
type LogoutResponse = { message: string }
type MeterInstallationResponse = { connectionId: number; customerResponse: CustomerResponse; meterTypeResponse: MeterTypeResponse; connectionStatus: MeterConnectionStatus; customerAddressResponse: CustomerAddressResponse }
type MeterReadingPhotoResponse = { photoId: number; capturedAt: string }
type MeterReadingResponseForBiller = { meterReadingId: number; meterNo: string; customerName: string; customerEmail: string; previousReading: number; currentReading: number; billingMonth: string; readingDate: string; capturedBy: number; latitude: number; longitude: number; billed: boolean }
type MeterResponseForBill = { customerMeterNo: string; meterType: string; meterStatus: CustomerMeterStatus; initialReading: number; installationDate: string; ratePerUnit: number; fixedCharge: number; photosRequired: number; photosInterval: number }
type MeterTypeResponse = { meterTypeId: number; meterTypeName: string; description: string; ratePerUnit: number; fixedCharge: number; photosRequired: number; photosInterval: number }
type PortfolioResponse = { portfolioId: number; active: boolean; tenantResponse: TenantResponse; salesPersonEmail: string }
type ProviderResponse = { tenantId: string; providerName: string }
type RegisterResponse = { message: string }
type ServiceAreaResponse = { serviceAreaId: number; areaId: number; areaName: string; employeeId: number; employeeEmail: string; serviceType: ServiceType }
type SingleResponse = { message: string; id: number }
type StaffDetailsResponse = { staffId: number; fullName: string; email: string; role: PlatformRole; enabled: boolean; locations: LocationResponse[] }
type StaffResponse = { staffId: number; fullName: string; email: string; role: PlatformRole; enabled: boolean }
type StateDistrictCityAreaResponse = { stateId: number; stateName: string; districts: DistrictCityAreaResponse[] }
type StateDistrictCityResponse = { stateId: number; stateName: string; districtCityResponse: DistrictCityResponseItem[] }
type StateDistrictCityServiceAreaResponse = { stateId: number; stateName: string; districts: DistrictCityServiceAreaResponse[] }
type StateResponse = { stateId: number; stateName: string; stateHeadEmail: string }
type TechnicianResponse = { technicianId: number; fullName: string; email: string }
type TenantAreaResponse = { areaId: number; areaName: string; pincode: string }
type TenantBillResponse = { tenantBillingId: number; amount: number; dueDate: string; billingDate: string; billingStatus: BillingStatus }
type TenantBillingResponse = { tenantBillingId: number; tenant: TenantResponseForBill; amount: number; dueDate: string; billingDate: string; billingStatus: BillingStatus }
type TenantCityAreaResponse = { cityId: number; cityName: string; areas: TenantAreaResponse[] }
type TenantCityResponse = { cityId: number; cityName: string }
type TenantDistrictCityAreaResponse = { districtId: number; districtName: string; cities: TenantCityAreaResponse[] }
type TenantDistrictCityResponse = { districtId: number; districtName: string; cities: TenantCityResponse[] }
type TenantDistrictResponse = { districtId: number; districtName: string }
type TenantInvitationDetailsResponse = { invitationId: number; email: string; role: TenantRole; status: InvitationStatus; expireAt: string; invitedBy: string }
type TenantLocationResponse = { stateId: number; stateName: string; districtId: number; districtName: string; cityId: number; cityName: string; areaId: number; areaName: string; pincode: string }
type TenantRegisterResponse = { message: string }
type TenantResponse = { tenantId: string; providerName: string; schemaName: string; invitedBy: string; active: boolean }
type TenantResponseForBill = { tenantId: string; providerName: string; isActive: boolean }
type TenantStaffResponse = { staffId: number; fullName: string; email: string; role: TenantRole; enabled: boolean }
type TenantStateDistrictCityAreaResponse = { stateId: number; stateName: string; districts: TenantDistrictCityAreaResponse[] }
type TenantStateDistrictCityResponse = { stateId: number; stateName: string; districts: TenantDistrictCityResponse[] }
type TenantStateDistrictResponse = { stateId: number; stateName: string; districts: TenantDistrictResponse[] }
type TenantStateResponse = { stateId: number; stateName: string }
type UpdateResponse = { message: string }
```

`SingleResponse.id` is the ID of the new record. It is `null` after changes, and after onboarding a provider: reload the list there.

## 11. Workflows with examples

### 11.1 Register a customer and get a meter

| Step | Who | Request |
|---|---|---|
| 1 | CRM agent | `POST /platform/invite` with `{"email": "atharvabhatkande@electrohub.com", "role": "CUSTOMER"}` |
| 2 | Customer | `POST /platform/auth/register` with the code from the email |
| 3 | CRM agent | `GET /platform/providers`, then `GET /platform/crm/tenant/meter-details?tenantId=...` to compare rates |
| 4 | CRM agent | `GET /platform/crm/tenant/locations?tenantId=...&search=kothrud` |
| 5 | CRM agent | `POST /platform/crm/customer/on-board` with the four IDs of step 4 |
| 6 | CRM agent | `GET /platform/crm/customer/{customerId}?tenantId=...` for the `addressId` |
| 7 | CRM agent | `POST /platform/crm/meter-connection` |
| 8 | City head | `GET /platform/city-head/area?connectionStatus=PENDING&areaName=Kothrud&tenantId=...&pageNo=0` |
| 9 | City head | `GET /platform/service-area/employee/TECHNICIAN/area/{areaId}` with the platform area ID |
| 10 | City head | `POST /platform/city-head/assign/technician` |
| 11 | Technician | `GET /platform/technician/{ownId}?tenantId=...` |
| 12 | Technician | `POST /platform/technician/install-meter/connection/{meterConnectionRequestId}?tenantId=...` |

Step 5:

```json
{"username": "atharvabhatkande@electrohub.com", "tenantId": "d58a70f8-...", "customerName": "Atharva Bhatkande", "mobileNo": "9876543210",
 "stateId": 1, "districtId": 1, "cityId": 1, "areaId": 1, "addressLine": "12 Karve Road", "landMark": null}
```

Step 7: `{"tenantId": "d58a70f8-...", "customerEmail": "atharvabhatkande@electrohub.com", "meterTypeId": 1, "addressId": 1}`

Step 10: `{"tenantId": "d58a70f8-...", "customerEmail": "atharvabhatkande@electrohub.com", "customerMeterConnectionId": 1, "technicianId": 7}`.
A technician who does not work in the area returns 403.

Step 12: `{"initialReading": 100}`, the number that the meter shows on this day.

### 11.2 Reading, photos and bill

1. `GET /platform/biller?tenantId=...&areaName=Kothrud` shows the meters and how many photos each needs.
2. `POST /platform/biller/meter/generate-reading?tenantId=...`

   ```json
   {"meterNo": "E9B105CEF7", "currentReading": 223, "latitude": 18.5204303, "longitude": 73.8567437}
   ```

   Answer 201 with the `id` of the reading. The location is optional; use it only if the browser gives it. Errors: 400 lower than the
   previous reading, 404 not in an own area, 409 already read this month.
3. Upload the photos (section 6).
4. `POST /platform/biller/meter/generate-bill?tenantId=...` with `{"meterNo": "E9B105CEF7", "meterReadingId": 1}`. Answer 201 with the `id` of the bill.
   Show the `message`: it says so if the bill was saved but its email could not be sent. Then offer "Send again", which calls
   `POST /platform/biller/bills/{billId}/email`.

   409 means: already billed, no rate, or photos are missing.

A bill, for the biller, the customer and the provider:

```json
{"billId": 1, "billNumber": "5315817DB5", "customerName": "Atharva Bhatkande", "customerEmail": "atharvabhatkande@electrohub.com",
 "meterNumber": "E9B105CEF7", "meterType": "Household", "billingMonth": "2026-12", "previousReading": 100,
 "currentReading": 223, "unitsConsumed": 123, "ratePerUnit": 8.55, "amount": 1051.65, "taxPercent": 18.0, "tax": 189.3,
 "fixedCharge": 50.0, "totalAmount": 1290.95, "billStatus": "PENDING",
 "generatedAt": "2026-12-26T12:08:52.439025", "dueDate": "2027-01-26T12:08:52.439025"}
```

The rate is the one of the day the bill is **created**. A later price change does not touch old bills.

### 11.3 Complaint

| Step | Who | Request |
|---|---|---|
| 1 | Customer | `POST /platform/customer/complaints?tenantId=...` with `{"customerMeterId": 1, "description": "No power since morning"}` |
| 2 | Call centre | `GET /tenant/complaint?status=PENDING`, `GET /tenant/complaint/{id}/technicians` |
| 3 | Call centre | `POST /tenant/complaint/{id}/assign` with `{"technicianId": 7}` |
| 4 | Technician | `PATCH /platform/technician/complaints/{id}?tenantId=...` with `{"status": "FIXED", "note": "Changed the fuse"}` |
| 5 | Call centre | `PATCH /tenant/complaint/{id}/resolve` with `{"resolutionNote": "Customer confirmed"}`, or `/escalate` without a body |

### 11.4 New provider

1. Sales: `POST /platform/tenant/onboard` with `{"providerName": "Tata Power", "tenantPocEmail": "poc@electrohub.com"}`.
2. POC: `POST /tenant/auth/register/poc`, header with the tenant ID, both from the email.
3. POC: `POST /tenant/invite` with `{"email": "...", "role": "OPERATIONAL_HEAD"}`.
4. Operational head: state, district, city, area, then a meter type:

   ```json
   {"meterName": "Household", "description": "Homes up to 5 kW", "ratePerUnit": 8.55, "fixedCharge": 50, "photosRequired": 2, "photosInterval": 5}
   ```
5. Operational head: `POST /tenant/bpo` with `{"bpoName": "Pune centre", "stateId": 1}`, invites staff, then
   `PUT /tenant/bpo/{bpoId}/staff/{staffId}` with `{"areaIds": [1, 2]}`. **Without this step call centre staff see no complaints.**

## 12. Not for the frontend

- `/v3/api-docs` and `/swagger-ui/**` are for developers.
- The path of a photo file, the invitation code and the token hashes are never returned.
- `schemaName` of a provider is internal. Management may see it, but no page needs it.
- Tenant schemas are updated when the backend starts. There is no endpoint for it any more.

These are usable but rarely needed: single-record endpoints for locations (`/platform/state/{id}` and similar), because the lists contain the same fields.

## 13. Things to watch out for

- **Two different areas.** Platform area IDs and tenant area IDs are different numbers. Service areas and `/platform/city-head` use platform IDs. Customer
  registration, call centres and `/tenant/**` use tenant IDs. `areaName` parameters are the plain name.
- **Two different technician tasks.** `meterConnectionRequestId` is the job, `meterConnectionId` the customer's connection. Installing needs the first.
- **Own ID in the URL.** `/platform/technician/{technicianId}` and `.../meter-readings/biller/{billerId}` need the ID from `/platform/me`.
- **One provider at a time.** Billers, technicians and CRM agents have no list across all providers. The page needs a provider select box.
- **No numbers for dashboards.** There is no statistics endpoint. Call a list with `size=1` and show `totalElements` (`useTotals` in the frontend).
- **No password change or reset**, no payment and no bill download as PDF.
- `addressId` in the list of installations is `null`. The address text is complete.
