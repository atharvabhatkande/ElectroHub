# Frontend Pages

All pages of the React frontend with their roles and endpoints. There are 25 business pages and the dashboards.
They are explained in [FRONTEND_EXPLANATION.md](FRONTEND_EXPLANATION.md). The endpoints are described in
[FRONTEND_API_CONTRACT.md](FRONTEND_API_CONTRACT.md). Paths below are written without `/electrohub/v1`.

## 1. Portals

One React application with two logins and one shared layout. The role from `/me` decides the navigation.

| Portal | Who | Login |
|---|---|---|
| **Administration** | `SUPER_ADMIN`, `MANAGEMENT`, `SALES`, `STATE_HEAD`, `DISTRICT_HEAD`, `CITY_HEAD` | `/login` |
| **Field work** | `CRM_AGENT`, `TECHNICIAN`, `BILLER` | `/login` |
| **Customer** | `CUSTOMER` | `/login` |
| **Provider** | `POC`, `OPERATIONAL_HEAD`, `HIGHER_MANAGER`, `MANAGER`, `PERSONNEL` | `/tenant/login` |

The first three are the same platform login and differ only in their menu. `SUPER_ADMIN` and `MANAGEMENT` have the same pages.

A senior platform role technically has the permissions of all roles below it. The menu shows only pages that make sense for the role: Management
does not get "My installations".

## 2. Technology and structure

React, TypeScript, Vite, Tailwind CSS, shadcn/ui, React Router, Axios, TanStack Query. Forms use `react-hook-form` with `zod`. No Redux: TanStack Query keeps server data, and one React context keeps the session.

```text
frontend/src/
  api/          axios client, errors, login requests
  auth/         tokens, login state, roles
  routes/       list of pages (navigation.ts), routes, access check
  layouts/      menu, top bar, login layout
  pages/        one file for each page
  features/     parts of one topic, for example dashboard/
  components/   shared parts; components/ui/ is shadcn/ui
  hooks/  lib/  types/  test/
```

Rules that keep it simple:

- One component for one page. Take code out into a shared component when a second page needs it.
- No generic "CRUD engine". A table with columns and a form in a dialog are enough.
- The backend decides about permissions. The frontend only hides what would fail.

## 3. Shared building blocks

| Block | File |
|---|---|
| Axios client with refresh | `api/client.ts` |
| Loading data, safe cache key | `hooks/useApiQuery.ts` |
| Login state | `auth/AuthContext.tsx` |
| Access check | `routes/ProtectedRoute.tsx` |
| Layout, menu, drawer, light and dark theme | `layouts/` |
| Table with sorting, loading, empty and error state; page buttons | `components/DataTable.tsx`, `Pagination.tsx` |
| Search and filters | `components/Filters.tsx` |
| Form fields with messages, submit button | `components/FormFields.tsx`, `SubmitButton.tsx` |
| Dialog, confirmation | `components/Dialogs.tsx` |
| Status badge, messages, empty and error state | `components/StatusBadge.tsx`, `Message.tsx`, `States.tsx` |
| Choose, check and preview a photo | `components/PhotoUpload.tsx` |
| Choose a provider, kept in the address | `features/providers/ProviderChoice.tsx`, `useChosenProvider.ts` |
| One bill for customer, biller and provider, can be printed | `features/bills/BillView.tsx` |

All of them can be seen at `http://localhost:5173/dev/components` with `npm run dev`.

**Tokens.** Access token in memory, refresh token in `localStorage`. The risk and the reason are in
[FRONTEND_EXPLANATION.md](FRONTEND_EXPLANATION.md), section 6. Never use `dangerouslySetInnerHTML`.

**Tenant ID.** The provider login has a field "Organisation ID". Fill it in from the last login (`localStorage`).

## 4. Public pages

| Page | Route | API | Notes |
|---|---|---|---|
| Login | `/login` | POST `/platform/auth/login`, GET `/platform/me` | 401 and 429 show the message |
| Provider login | `/tenant/login` | POST `/tenant/auth/login`, GET `/tenant/me` | Organisation ID, email, password |
| Registration | `/register` | POST `/platform/auth/register` | Email, code, name, password. The route is fixed: the email links to it |
| Staff registration | `/tenant/register` | POST `/tenant/auth/register` | Also the Organisation ID. Fixed route |
| POC registration | `/tenant/register/poc` | POST `/tenant/auth/register/poc` | The same form. Fixed route |
| Not allowed, not found | | | |

## 5. Navigation

The list is in `frontend/src/routes/navigation.ts`. Everybody starts on a dashboard. Addresses of provider staff start with `/provider`.

| Role | Menu |
|---|---|
| `SUPER_ADMIN`, `MANAGEMENT` | Dashboard, Providers, Portfolios, Provider invoices, Locations, Service areas, Staff, Customers, Invitations |
| `SALES` | Dashboard, Providers, Portfolios, Customers, Invitations |
| `STATE_HEAD`, `DISTRICT_HEAD` | Dashboard, Locations, Service areas, Staff, Customers, Invitations |
| `CITY_HEAD` | Dashboard, Installations, Locations, Service areas, Staff, Customers, Invitations |
| `CRM_AGENT` | Dashboard, Customers, Compare providers, Invitations |
| `TECHNICIAN` | Dashboard, Installations, Complaints |
| `BILLER` | Dashboard, Meters and readings, Bills |
| `CUSTOMER` | Dashboard, My meters, My bills, My complaints |
| `POC`, `OPERATIONAL_HEAD` | Dashboard, Complaints, Customers, Bills, Meter types, Locations, Call centres, Staff, Invitations |
| `HIGHER_MANAGER`, `MANAGER`, `PERSONNEL` | Dashboard, Complaints, Customers, Bills |

A test opens every address of the menu.

Everybody has "My profile": name, email, role, locations, change the name (`/platform/me` or `/tenant/me`).

## 6. Pages

`T` = table with paging, `F` = form. The columns are fields of the response.

### Administration

| Page | Roles | Content | API |
|---|---|---|---|
| Dashboard | All administration roles | Cards with counts, see section 7 | Lists with `size=1` |
| Providers | Management, Sales | T: name, active, added by. F: add (name, POC email), rename, deactivate | GET `/platform/tenant/page/{pageNo}`, POST `/platform/tenant/onboard`, PATCH `/platform/tenant/{tenantId}` |
| Provider details | Management, Sales | A dialog: name, status, organisation ID. "Invite contact" is in the table. The invoices of one provider are on the invoice page (filter) | GET `/platform/tenant/{tenantId}`, POST `/platform/invite` |
| Portfolios | Management; Sales read only | T: provider, sales person, active. F: assign, change | GET, POST `/platform/portfolio`, PATCH `/platform/portfolio/{portfolioId}`. Sales people: `/platform/staff?role=SALES` |
| Invoices | Management | T: provider, amount, due date, status. F: create. Change the status | `/platform/tenant-billing...` |
| Locations | Management to City head | Tabs: states, districts, cities, areas. F: add, change the head, only for the head of the place above (states: Management). Shows only the tabs that the role may open | `/platform/state`, `/platform/district`, `/platform/city`, `/platform/area` |
| Service areas | Management to City head | T: area, person, type. F: add | GET, POST `/platform/service-area`. People: `/platform/staff?role=TECHNICIAN` |
| Staff | Management and heads, not Sales | T: name, email, role, status. Filters: role, state, district, city. Management can disable | GET `/platform/staff`, PATCH `/platform/staff/{staffId}/status` |
| Staff details | The same | Data and locations | GET `/platform/staff/{staffId}` |
| Invitations | All above, and CRM agent | T: email, role, status, expires, location. F: invite. The role list contains only lower roles | GET, POST `/platform/invite` |
| Installations | City head | Provider, own city, status. T: customer, area, meter type, technician, status. "Send technician" and "Change technician" open a dialog. Second tab: all jobs given by this city head | GET `/platform/city-head/all`, `/assigned`; GET `/platform/service-area/employee/TECHNICIAN/area/{areaId}`; POST, PATCH `/platform/city-head/assign/technician` |

### Field work

| Page | Role | Content | API |
|---|---|---|---|
| Customers | CRM agent, also city head and above | Provider select. T: name, email, mobile. Search, city and area filter | GET `/platform/crm/customer` |
| Customer details | The same | Contact, addresses, connections with status. F: edit contact, request a connection | GET, PATCH `/platform/crm/customer/{customerId}`, POST `/platform/crm/meter-connection` |
| Register customer | The same | F in a dialog, see section 8 | POST `/platform/crm/customer/on-board` |
| Compare providers | CRM agent | Meter types with rate and fixed charge of up to three providers, and their areas with a search. No recommendation | GET `/platform/crm/tenant/meter-details` and `/platform/crm/tenant/locations` for each provider |
| My installations | Technician | T: customer, address, meter type, status. "Install" asks for the number on the meter. The backend creates the meter number | GET `/platform/technician/{technicianId}`, POST `/platform/technician/install-meter/connection/{id}` |
| My complaints | Technician | T: description, address, mobile, status. Buttons "Start" and "Done" with a note | GET, PATCH `/platform/technician/complaints` |
| Meters | Biller | Provider and area select. T: meter number, customer, address, rate | GET `/platform/biller`. The own areas come from `/platform/me` |
| Meter | Biller | History of readings; new reading, photos, bill | See section 8 |
| Bills | Biller | T with filters meter, month, status. Details, send again | GET `/platform/biller/bills`, POST `.../{billId}/email` |

Field pages are used on a phone: large buttons, cards instead of wide tables, `<input type="file" accept="image/*" capture="environment">` opens
the camera.

### Customer

If the customer has one provider, choose it automatically.

| Page | Content | API |
|---|---|---|
| Dashboard | See section 7 | GET `/platform/customer/meters`, `/bills`, `/complaints` |
| Meters | T: number, type, status, installed on | GET `/platform/customer/meters` |
| Bills | T: month, units, total, due date. Filters: meter, month. Details with the calculation | GET `/platform/customer/bills`, `/bills/{billId}` |
| Complaints | T: date, meter, status. F: new complaint (choose a meter) | GET, POST `/platform/customer/complaints` |
| Complaint | Status, technician, note at the end | GET `/platform/customer/complaints/{complaintId}` |

There is no "Pay" button. Payments are not part of the project.

### Provider

| Page | Roles | Content | API |
|---|---|---|---|
| Dashboard | All five provider roles | See section 7 | Lists with `size=1` |
| Complaints | All | T: customer, area, description, status, level. Filters: status, level | GET `/tenant/complaint` |
| Complaint details | All | Customer, address, history. Assign, escalate, resolve | GET `/tenant/complaint/{id}`, `/technicians`; POST `/assign`; PATCH `/escalate`, `/resolve` |
| Customers, details | All, read only | T with search and filters; details with connections and meter number. Links to the bills and complaints of the customer | GET `/tenant/customer`, `/tenant/customer/{id}`, `/tenant/bill?customerId=`, `/tenant/complaint?customerId=` |
| Bills | All, read only | T with filters, details | GET `/tenant/bill`, `/tenant/bill/{billId}` |
| Meter types | POC, operational head | T: name, rate, fixed charge, photos. F: add, edit | `/tenant/meter-type` |
| Locations | POC, operational head | Tabs with tables. F: add state, district, city, area | `/tenant/state`, `/tenant/district`, `/tenant/city`, `/tenant/area` |
| Call centres | POC, operational head | T: name, state, active. Details: people with their areas. F: choose the areas of a person | `/tenant/bpo`, `/tenant/bpo/{bpoId}/staff/{staffId}` |
| Staff, invitations | POC, operational head | As in administration | `/tenant/staff`, `/tenant/invite` |

Buttons on a complaint:

| Button | Shown when |
|---|---|
| Assign, send another | Status is not `RESOLVED`, and the user has the level `handlerRole` or above |
| Escalate | `PENDING` or `FIXED`, level is below `HIGHER_MANAGER` |
| Resolve | `FIXED` |

If call centre staff have no areas (`locations` of `/tenant/me` is empty), show "No areas are assigned to you yet" instead of an empty table.

## 7. Dashboards

There is no statistics endpoint. A card calls a list with `size=1` and shows `totalElements`. A click opens the page behind it.
One page (`pages/DashboardPage.tsx`) for all roles, parts in `features/dashboard/`.

| Role | Numbers | Charts and lists |
|---|---|---|
| Super admin, management | Providers, active providers, portfolios, staff, states, cities, areas, open invitations | Staff by role, invoices by status, customers of a chosen provider |
| Sales | Own providers, portfolios, open invitations | Customers of a chosen provider |
| State, district head | Staff, own locations, service areas, open invitations | Staff by role, customers of a chosen provider |
| City head | The same, and customers waiting for a meter, installed meters, own technician jobs | The same |
| CRM agent | Open invitations | Own customers of a chosen provider |
| Technician | Meters to install, installed meters, problems to fix, finished work | Open work |
| Biller | Meters, own readings, readings without a bill, bills of the area | Bills by month, readings that wait for a bill |
| Customer | Meters, bills, open complaints | Latest bill, latest complaints, units and amounts of the last bills |
| Provider roles | Customers, bills; POC and operational head also staff and call centres | Complaints by status, bills by month, latest complaints |

Everybody also sees links to the own pages and the own account data.

## 8. Longer workflows

**Register a customer** (CRM agent)

1. Invite the customer (email). They must register before the next step; the page says so.
2. Choose the provider. Compare meter types.
3. Choose state, district, city and area of this provider. All four lists come from `/platform/crm/tenant/locations`.
4. Name, mobile number, address. Submit.
5. Open the customer and request the meter connection.

**Reading and bill** (biller, one page with three steps)

1. Number on the meter. The browser may add the location (`navigator.geolocation`); if the user refuses, send the reading without it.
2. Photos, if `photosRequired` is more than 0. Show "1 of 2", and a countdown of `photosInterval` seconds.
3. "Create bill". Show the bill, and the message if the email could not be sent.

If the biller leaves the page, `readings` of the meter shows the open reading (`billed: false`). Continue there. A typing mistake can be corrected until
the bill exists.

**Complaint**: customer creates, call centre assigns, technician finishes, call centre resolves. After each step invalidate the query of the list and of the complaint.

**First setup of a provider**: Sales onboards, POC registers and invites the operational head, who adds locations, meter types, call centre and staff.

## 9. Checks for a page

A page is finished when it works with an empty list, with a server error, after 15 minutes (refresh), with a role that is not allowed, and at 375 pixels width.

**Tests**: Vitest and React Testing Library. For each page one test of the main action and one of an error. The backend tests already cover the rules.

## 10. Local setup

See [README.md](../README.md). The backend allows only `http://localhost:5173`, so the frontend always uses this port. Another backend address goes into `frontend/.env.local`
as `VITE_API_URL`.

## 11. Not included

Payments, PDF bills, maps of readings, notifications, translations, password reset. The backend has no endpoints for them.
