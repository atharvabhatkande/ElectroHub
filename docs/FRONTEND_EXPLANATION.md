# Frontend Explanation

How the React frontend works, for somebody who knows Java and Spring Boot and is learning React. All files are in [frontend/src](../frontend/src).
All pages and their endpoints are listed in [FRONTEND_PAGES.md](FRONTEND_PAGES.md), the requests are in [FRONTEND_API_CONTRACT.md](FRONTEND_API_CONTRACT.md).

Contents: 1 The idea, 2 Folders, 3 React basics, 4 Pages and protected routes, 5 Requests with Axios, 6 Login state and token refresh,
7 Server data with TanStack Query, 8 Forms, 9 Tenants, 10 Menu and layout, 11 Examples, 12 Tests, 13 How to add a page, 14 Questions and answers,
15 The administration pages, 16 Provider setup, customers and installations, 17 Meters, bills and complaints, 18 Dashboards, 19 Learning order and files to study

## 1. The idea

The backend sends JSON. The frontend is a program that runs in the browser, asks for this JSON and draws the page. After the first load the browser
never loads a new HTML page: JavaScript changes what is visible. This is called a *single-page application*.

| You know from Spring | Similar in this frontend |
|---|---|
| `@RestController` and `@GetMapping` | A route in `routes/AppRoutes.tsx` |
| Thymeleaf template or DTO | A component (function that returns HTML-like JSX) |
| `SecurityConfig` role rules | `routes/navigation.ts` and `routes/ProtectedRoute.tsx`, but only for convenience |
| `SecurityContextHolder` | `useAuth()` from `auth/AuthContext.tsx` |
| `OncePerRequestFilter` | Axios interceptor in `api/client.ts` |
| `@ControllerAdvice` | `toApiError` in `api/apiError.ts` |
| `@Valid` with annotations | A Zod schema |
| `@Cacheable` | TanStack Query |
| JUnit, MockMvc | Vitest, React Testing Library |

**The frontend protects nothing.** Everybody can change JavaScript in their own browser. It only hides what would fail. The backend checks each request.

## 2. Folders

| Folder | Content |
|---|---|
| `main.tsx`, `App.tsx` | Start of the program. `App` puts cache, router and login around all pages |
| `api/` | Axios client, errors, requests for login and profile |
| `auth/` | Tokens (`session.ts`), login state (`AuthContext.tsx`), roles (`roles.ts`) |
| `routes/` | List of pages, routes, access check |
| `layouts/` | Frame around pages: menu, top bar, login layout |
| `pages/` | One file for each page |
| `features/` | Parts that belong to one topic: `staff/`, `invitations/`, `locations/`, `providers/`, `portfolios/`, `invoices/`, `places/`, `customers/`, `installations/`, `meters/`, `bills/`, `complaints/`, `callCentres/`, `dashboard/` and others |
| `components/` | Shared parts: table, dialogs, form fields, badges |
| `components/ui/` | shadcn/ui: copied source code of buttons, inputs, menus. It belongs to this project and may be changed |
| `hooks/` | Reusable functions with state |
| `types/api.ts` | TypeScript types of the backend, copied from the contract |
| `lib/` | Small helpers: validation rules, `cn` for class names |
| `test/` | Setup and the fake backend for tests |

`@/components/...` means `src/components/...`. A test is next to the file that it tests.

## 3. React basics

**Component.** A function that returns what should be visible. From `components/PageHeader.tsx`, shortened:

```tsx
export function PageHeader({ title, description }: { title: string; description?: string }) {
  return (
    <div>
      <h1>{title}</h1>
      {description && <p>{description}</p>}
    </div>
  )
}
```

The HTML-like part is JSX. Inside `{ }` is normal TypeScript. `description && <p>` means: show it only if there is a description.

**Props** are the parameters: `<PageHeader title="Customers" />`. A component must not change its props, like `final` parameters.

**State** is a value that a component remembers. When it changes, React calls the function again and updates the page. From `PasswordField` in
`components/FormFields.tsx`:

```tsx
const [isVisible, setIsVisible] = useState(false)
<Input type={isVisible ? "text" : "password"} />
<button onClick={() => setIsVisible(!isVisible)}>
```

You never write "change the type of this input". You change the state, and the page follows. This is the most important idea in React.

**Hooks** are functions that start with `use`. They connect a component with React features. Call them only at the top of a component, never inside an `if`.

| Hook | Used for | Example |
|---|---|---|
| `useState` | Remember a value | `layouts/AppLayout.tsx`: is the drawer open? |
| `useEffect` | Do something outside React after drawing | `hooks/usePageTitle.ts`: title of the browser tab |
| `useContext` | Read a value from a component further outside | `useAuth()` |
| Own hooks | Give a name to repeated code | `hooks/useApiQuery.ts`, `hooks/useTheme.ts` |

**Context** makes one value available everywhere, without passing it through each component. Compare it with a singleton bean that you inject. `AuthProvider`
offers the login state, and every component inside can call `useAuth()`. Redux would do the same with more code, so it is not needed.

## 4. Pages and protected routes

React Router compares the address with the routes in `routes/AppRoutes.tsx` and shows the matching component.

`routes/navigation.ts` has one entry for each page:

```ts
{ path: "/staff", label: "Staff", icon: Users, roles: [...MANAGEMENT_ROLES, ...HEAD_ROLES], description: "..." }
```

The menu, the routes, the page title and the access check all use this list. So the menu can never show a page that the route refuses.

Two checks are in `routes/ProtectedRoute.tsx`:

1. `ProtectedRoute`: is somebody logged in? If not, go to `/login`, or to `/tenant/login` for addresses that start with `/provider/`.
2. `RequireRole`: is the role allowed? If not, show "Access denied". The page component is never started, so it sends no request.

Roles are compared exactly. In the backend `SUPER_ADMIN` inherits lower roles, but a menu with "My installations" makes no sense for an administrator.

## 5. Requests with Axios

`api/client.ts` creates one Axios object. All requests use it. It has two interceptors, which work like filters:

- **Before a request:** add `Authorization: Bearer <token>`. Login, registration and refresh go without it, because an old token would make the backend refuse them.
- **After an error:** for a 401, refresh the token and try once more. Every other error becomes an `ApiError` with `status`, `message` and `fieldErrors`.

`ApiError` does not contain the request. The original Axios error does, with the token inside, and could end in a log.
`allowAbsoluteUrls: false` means that the client can only call the backend, so the token cannot go to another website.

`async`/`await`: a request returns a `Promise`, similar to `CompletableFuture`. `await` waits for the result without blocking the page.

## 6. Login state and token refresh

**Where are the tokens?** Only `auth/session.ts` knows.

| Value | Place | Why |
|---|---|---|
| Access token (15 minutes) | Memory | Gone after a reload, never stored |
| Refresh token (7 days), kind of login, tenant ID | `localStorage` | Needed after a reload |
| Name, role, email | Memory (`AuthContext`) | Loaded again with `/me` |
| Last organisation ID, theme, menu width | `localStorage` | Not secret |

**This has a known weakness.** JavaScript that an attacker manages to run in the page (XSS) can read `localStorage`. An `HttpOnly` cookie cannot be
read by JavaScript and would be safer. It needs a change in the backend and protection against CSRF, so it is not part of this project. What reduces the
risk: React escapes all text, the project never uses `dangerouslySetInnerHTML`, the access token is short, and logout deletes the refresh token
in the backend. An injected script could still use the session while the page is open. A cookie would not prevent that either.

**Four states** in `AuthContext.tsx`: `checking` (page was just opened), `loggedIn` (with the user), `loggedOut` (with the reason) and
`unreachable` (the backend does not answer, so we keep the session and offer "Try again").

**Refresh.** After 15 minutes the backend answers 401. The interceptor then calls `/auth/refresh` and repeats the request. The user notices nothing.
Four rules prevent trouble:

1. *Several requests fail together:* they share one refresh (`runningRefresh`).
2. *No endless loop:* a request is repeated only once (`wasRetried`), and a failed login or refresh is never repeated.
3. *Refresh refused:* the session ends, and the login page explains it. If the server is only unreachable, the user stays logged in.
4. *Somebody logged out or in meanwhile:* `sessionNumber` has changed, so an old request is not repeated with the token of the new user.

The backend keeps one refresh token per user. If the same person logs in on a second device, the first device must log in again after at most 15 minutes.

## 7. Server data with TanStack Query

Loading data needs a loading state, an error state, a cache and repeated loading. TanStack Query does this. Our hook `useApiQuery` adds the rules of this project:

```tsx
const { data, error, refetch } = useApiQuery<Page<ProviderResponse>>("/platform/providers", { size: 100 })
```

- `data` is `undefined` while loading, `error` is an `ApiError`.
- The **cache key** contains the kind of login, tenant ID, user ID, address and parameters. The same key returns the cached answer, another key loads again.
- `AuthContext` empties the cache at login, at logout and when the session ends.
- A 4xx error is not repeated. A server error is tried once more.
- `DataTable` shows an error instead of old rows.

Rule: data of the backend belongs in TanStack Query, things of the page (is a dialog open?) in `useState`.

**Lists and pages.** The backend sends one page: `{ data, page, totalElements, totalPages }`. The page number is `useState`, and it is one of the parameters of `useApiQuery`.
"Next" changes the state, the parameters are different, so the cache key is different, and the next page loads. A new filter also sets the page back to 0.

**Complete lists.** The backend cannot search in locations, providers, portfolios, invitations and meters. `useAllPages` loads these lists completely, 100 records with each
request, and `LocalTable` searches and divides them in the browser. This is simple and fast for some thousand records. For staff, customers, bills and complaints the
backend divides the list, because these can become long.

**Changes.** `hooks/useSave.ts` sends a change and then marks all lists as old whose address begins with one of the given addresses:

```tsx
const save = useSave(sendTheRequest, ["/platform/portfolio", "/platform/tenant/"])
await save.mutateAsync(form)
```

Inside are `useMutation` and `invalidateQueries`. TanStack Query loads the visible lists again. `mutateAsync` is finished after that, so the dialog closes when the new row is there.

## 8. Forms

React Hook Form keeps the values and errors. Zod describes the rules. From `pages/ProfilePage.tsx` and `lib/validation.ts`:

```tsx
const schema = z.object({ fullName: fullNameSchema })
const { register, handleSubmit, formState } = useForm<NameForm>({ resolver: zodResolver(schema) })

<form onSubmit={handleSubmit(submit)}>
  <TextField label="Full name" error={formState.errors.fullName?.message} {...register("fullName")} />
```

- `register("fullName")` connects the input with the form.
- `handleSubmit` checks the rules first. `submit` runs only if everything is valid.
- `formState.isSubmitting` disables the button while the request runs.
- `showFieldErrors` puts messages of the backend below the right input.
- `type NameForm = z.infer<typeof schema>` creates the TypeScript type from the rules.

These checks are only for comfort. The backend repeats them.

Forms in a dialog use `components/DialogForm.tsx` for the message, the two buttons and the disabled state. `showFormError` puts an error of the backend below its field, or
above the form (`errors.root`) if it belongs to no field. The dialog stays open, so nobody types everything again.

**Select boxes that depend on each other.** `features/locations/LocationFilter.tsx` shows state, district and city. The district box contains only districts of the chosen
state. A new state sets district and city to `undefined`, because the old ones do not belong to it. `AddServiceAreaDialog.tsx` does the same in a form:
`useWatch` reads the chosen city, and `onChange: () => setValue("areaId", "")` empties the area.

## 9. Tenants

A provider user belongs to one tenant. The frontend never sends a schema name and has no "change tenant" button.

1. At login the user types the organisation ID from the invitation email. It is sent as `X-TENANT-NAME`.
2. The backend checks it and puts the tenant into the token.
3. Later requests send only the token. Only `/tenant/auth/refresh` sends the ID again, and it comes from the stored session.
4. The name of the provider comes from `/tenant/me`. The menu shows it.

IDs repeat across tenants: customer 1 exists at both providers. This is why the tenant ID is part of the cache key.

Platform staff choose a provider on some pages. There `tenantId` is a normal parameter. `useApiQuery` also puts it into the key and never shows
rows of the previous provider while the new ones load.

If a second browser tab logs in or out, the first tab reloads (`storage` event in `AuthContext.tsx`). So two tabs never mix two users.

## 10. Menu and layout

`layouts/AppLayout.tsx` is the frame: `Sidebar`, top bar and the page. `<Outlet />` marks the place of the page. `Sidebar` shows `getNavigation(user)`, the pages for
this role. On a computer it can be narrow, on a phone it is a drawer. Both use the same component.

**Styling** uses Tailwind: small classes in the JSX, for example `flex gap-2 text-sm`. `md:` means "from 768 pixels". Colours are names such as `bg-primary`.
Their values are in `index.css`, once for light and once for dark. The dark theme is only the class `dark` on `<html>`.

## 11. Examples

### Example 1: the login form sends the data to Spring Boot

1. `/login` shows `pages/LoginPage.tsx` with `kind="platform"`.
2. The user clicks "Log in". Zod checks email and password. With an error, nothing is sent.
3. `submit` calls `login(...)` of `AuthContext`, which calls `api/authApi.ts`: `POST /platform/auth/login` with `{ username, password }`.
4. In Spring, `AuthController` answers with two tokens. If the password is wrong, it answers 401, and the page shows a message.
5. The backend says "Bad Credentials" for a wrong password and for a disabled account. So the page says "wrong, or the account is disabled".

### Example 2: React stores the user

1. `startSession` keeps the access token in memory and the refresh token in `localStorage`.
2. `GET /platform/me` returns name, role and locations.
3. `setState({ status: "loggedIn", user })` in `AuthContext`. All components that use `useAuth()` are drawn again.
4. `LoginPage` sees `loggedIn` and returns `<Navigate>` to the dashboard.
5. After a reload memory is empty. `restoreSession` gets a new access token with the refresh token and calls `/me` again.

### Example 3: a request with a token

1. The dashboard of a head shows `features/dashboard/CountCard.tsx`, which calls `useTotals("/platform/staff", [{}])`. This asks for one record (`size=1`).
2. Is the answer in the cache and younger than 30 seconds? Then no request.
3. Otherwise the interceptor adds the token. `JwtFilter` in Spring reads it, and `SecurityConfig` checks the role.
4. The backend answers with a page. `totalElements` is the number on the card.
5. If the token is too old: 401, refresh, the same request again, 200. You can see these three requests in the network tab.

### Example 4: a protected route checks the role

1. A technician types `/staff` into the address bar.
2. `ProtectedRoute` waits until the session is checked. The user is logged in, so it shows `<Outlet />`.
3. `RequireRole` looks for `TECHNICIAN` in the roles of `/staff`. It is missing, so "Access denied" appears.
4. If the technician calls `GET /platform/staff` with another tool, the backend answers 403. This is the real protection.

### Example 5: logout

1. "Log out" in `layouts/UserMenu.tsx` calls `logout()` of `AuthContext`.
2. `POST /platform/auth/logout`: the backend deletes the hash of the refresh token.
3. `endSession` removes both tokens in the browser, also if the backend does not answer.
4. `queryClient.clear()` deletes all loaded data.
5. The state is `loggedOut`. `ProtectedRoute` opens the login page. The next user starts on their own dashboard, not on the last page.

### Example 6: create a state, a district and a city

1. Management opens `/locations`. `StatesTab.tsx` calls `useStates()`: `GET /platform/state`.
2. "Add state" opens `AddLocationDialog` with `kind="state"`. `toRequest` builds `{ name, stateHeadEmail }`, and `useSave` sends `POST /platform/state`.
3. In Spring, `StateService` looks for the email. A registered state head is assigned at once. Somebody new gets an invitation, and until the registration Management is the head.
4. `LOCATION_URLS` are marked as old, the list loads again, and the new state is visible.
5. The state head registers, logs in and adds a district. The select box contains only states where `stateHeadEmail` is the own email, because the backend accepts nothing else.
6. The district head does the same for a city, and the city head adds the areas.

### Example 7: invite a staff member

1. "Invite somebody" (`features/invitations/InviteButton.tsx`) opens `InviteDialog`. The roles come from `getInvitableRoles` in `auth/roles.ts`: only lower roles.
2. Zod checks role and email. If the service company invites a contact person (POC), the provider is needed too.
3. `POST /platform/invite` or `POST /tenant/invite`. The kind of login decides. On the provider side no provider is sent, the backend takes it from the token.
4. The answer never contains the code. With the `local` profile the link and the code are in the log of the backend, see [QUICK_START.md](QUICK_START.md), section 9.
5. The person opens the link, registers and logs in. The invitation is deleted, and the person appears in the staff list.

### Example 8: create a provider and invite its contact person

1. Sales opens `/providers` and clicks "Add provider" (`features/providers/AddProviderDialog.tsx`).
2. One request does both: `POST /platform/tenant/onboard` with name and email. The backend creates a schema, runs the migrations and invites the contact person. This takes
   some seconds. The button stays disabled, so a second click does nothing.
3. The contact person opens the link to `/tenant/register/poc` and enters the organisation ID ("Tenant Id") and the code.
4. Was the invitation too old? "Invite contact" opens the same `InviteDialog`, with the provider already chosen.

### Example 9: disable an account

1. `StaffTable` shows "Disable" only if the user is an administrator and `isMoreSenior(user.role, person.role)` is true.
2. The click only sets the state `changing`. This opens the `ConfirmDialog`. Nothing is sent yet.
3. "Disable account" sends `PATCH /platform/staff/5/status` with `{ enabled: false }`.
4. `StaffService` checks the rank again, saves, and deletes the refresh token. `JwtFilter` refuses the next request of this person.
5. The list loads again and shows "Disabled". If the backend refuses, the dialog stays open and shows the reason.

## 12. Tests

189 tests in 21 files, `npm test`. They open the whole application in a simulated browser (jsdom), click and type like a user, and look for visible text.

`test/fakeBackend.ts` replaces the network. The real Axios client with its interceptors still runs. **These tests do not check the backend.** That is the task
of the 175 Java tests and of the check in a real browser.

`loggedIn("SALES")` in this file starts a test with a session of this role.

Good files to read: `pages/StaffPages.test.tsx`, `pages/LoginPage.test.tsx`, then `api/client.test.ts` for the refresh.

## 13. How to add a page

1. Find the endpoint and its type in the contract. The type is already in `types/api.ts`.
2. Write the page with `PageHeader`, `useApiQuery`, `DataTable` and `Pagination`. `pages/TenantStaffPage.tsx` is a short example.
3. Add it to `routes/AppRoutes.tsx`: one `lazy` line and one line in `PAGES`. Menu, title and access already work. `lazy` means that the browser loads the code
   of the page when somebody opens it. `Suspense` in `layouts/AppLayout.tsx` shows a spinner until then.
4. Test it with an empty list, an error, a forbidden role and on a narrow screen.

`http://localhost:5173/dev/components` shows all shared components (only with `npm run dev`, after login). `pages/ComponentsPage.tsx` shows how to use them.

## 14. Questions and answers

**Why keep the access token in memory?** It cannot be read from storage later. The price is one refresh after each reload.

**Why not Redux?** Server data is in TanStack Query. What remains is the login and the theme. One context and one hook are enough.

**What happens when five requests get a 401?** They wait for one shared refresh, then each is repeated once.

**Is hiding a menu item security?** No. It is comfort. The backend refuses the request.

**How do you prevent data of tenant A at tenant B?** Three layers: the backend takes the tenant from the signed token, the cache key contains the tenant, and the cache is
emptied at every login and logout.

**What would you improve?** Refresh token in an `HttpOnly` cookie, tests that use a real browser and backend automatically, and a search in the backend for locations and
providers when there are many.

**How does a list know that something has changed?** `useSave` invalidates the queries by address. Nobody changes the table by hand, so it always shows what the backend has saved.

## 15. The administration pages

| Page | File | Main parts |
|---|---|---|
| Staff, service company | `pages/PlatformStaffPage.tsx` | `StaffTable`, `LocationFilter`, `InviteButton` |
| Staff, provider | `pages/TenantStaffPage.tsx` | `StaffTable`, `InviteButton` |
| Invitations, both sides | `pages/InvitationsPage.tsx` | `LocalTable`, `InviteButton` |
| Locations | `pages/LocationsPage.tsx` | One tab file for each level, `AddLocationDialog`, `ChangeHeadDialog` |
| Service areas | `pages/ServiceAreasPage.tsx` | `AddServiceAreaDialog` |
| Providers | `pages/ProvidersPage.tsx` | Dialogs in `features/providers/` |
| Portfolios | `pages/PortfoliosPage.tsx` | `PortfolioDialog` for adding and changing |
| Provider invoices | `pages/InvoicesPage.tsx` | `AddInvoiceDialog`, `InvoiceStatusDialog` |

**What do the two staff pages share?** The table with details, status and confirmation is the same: `StaffTable` gets the address as a prop. The filters are different, because
the backends are: the service company filters by location, a provider by text and status. So each page has its own filters, and no component has many `if`s.

**Why does a button appear only for some roles?** Three kinds of rules, all repeated from the backend:

- *Page:* the roles in `navigation.ts`.
- *Role:* for example `isManagement` in `PortfoliosPage.tsx`. Sales can only read.
- *Record:* `isMoreSenior` for people, or "is my email the head of this state?" for locations. Even Management cannot add a district to a state that has its own head.

## 16. Provider setup, customers and installations

| Page | File | Main parts |
|---|---|---|
| Provider locations | `pages/TenantLocationsPage.tsx` | `TenantLocationTab` for each level, `AddTenantLocationDialog` |
| Meter types | `pages/MeterTypesPage.tsx` | `MeterTypeDialog` for adding and changing |
| Call centres | `pages/CallCentresPage.tsx` | `CallCentreDialog`, `CallCentreStaff`, `AssignAreasDialog` |
| Customers, service company | `pages/CrmCustomersPage.tsx` | `CustomerList`, `CrmCustomer`, `RegisterCustomerDialog`, `RequestConnectionDialog` |
| Customers, provider | `pages/TenantCustomersPage.tsx` | The same `CustomerList` and `CustomerDetails`, without buttons that change something |
| Compare providers | `pages/CompareProvidersPage.tsx` | One card for each provider |
| Installations, city head | `pages/InstallationsPage.tsx` | `RequestsTab`, `AssignedTab`, `AssignTechnicianDialog` |
| Installations, technician | `pages/MyInstallationsPage.tsx` | `InstallMeterDialog` |

**How are provider locations loaded?** The backend answers with a tree: states with districts with cities with areas. `features/tenantLocations/useTenantLocations.ts` loads all pages and makes
flat rows, one for each area. The answer has no total number. So `useAllLists` asks for 100 rows each time and stops when fewer arrive.

**How do the dependent select boxes work?** A row knows all its parents. `getPlaceOptions` in `features/places/places.ts` keeps the rows of the chosen state and takes their districts, without
duplicates. `changePlace` sets the new value and empties the smaller places, so an old city can never stay with a new state. `PlaceFilter` (above tables) and `PlaceFields` (in forms) use
these two functions. The functions are plain TypeScript and have their own test, `places.test.ts`.

**Why must the names be equal?** The service company and each provider have their own location tables with different IDs. The backend compares the four names. That is how it finds the
city head and the technician for a customer.

**How is a provider chosen?** `useChosenProvider` keeps the ID in the address: `/customers?provider=...`. A reload keeps the choice. The part below has `key={tenantId}`: React throws
the old component away and starts with empty filters, because city 3 of one provider is not city 3 of the other.

**Which data is joined in the browser?** The list of requests does not say who was sent. `RequestsTab` also loads the jobs of the city head and connects both by `customerMeterConnectionId`.
`AssignTechnicianDialog` needs people who work in the area **and** have an active account. These are two endpoints, so it takes the people who are in both lists.

**How do related pages stay correct?** After a change `useSave` marks lists as old, by the beginning of their address:

| Change | Marked as old |
|---|---|
| Register, change contact, request a meter | `/platform/crm/customer` (list and all details) |
| Send or change a technician | `/platform/city-head` (both tabs) |
| Install a meter | `/platform/technician` |

Another user on another computer is not told. That browser asks again when the page is opened and the data is older than 30 seconds.

### Request 1: create a meter type

1. "Add meter type" opens `features/meterTypes/MeterTypeDialog.tsx`. Zod checks the same limits as the backend: rate above 0 with at most 4 decimals, fixed charge 0 or more with at most 2.
2. `useSave` calls `sendData("post", "/tenant/meter-type", ...)` from `api/client.ts`. No provider is sent: the backend takes it from the token.
3. `MeterTypeController` checks the values again and `MeterTypeService` saves. A name that exists gives 409, and the message appears in the dialog.
4. After 201 the dialog closes, a short message appears and the table loads again. The browser never calculates a bill. The backend does it with this rate.

### Request 2: choose the areas of call centre staff

1. `CallCentreStaff.tsx` joins two answers: all higher managers, managers and personnel, and `GET /tenant/bpo/4/staff`, which contains only people with areas. So people without areas are visible too.
2. `AssignAreasDialog.tsx` shows the areas of the state of the call centre, with the present ones already checked.
3. "Save areas" sends `PUT /tenant/bpo/4/staff/2` with `{ areaIds: [11, 12] }`. PUT replaces the whole list. So the dialog always sends all chosen areas, not only the new ones.
4. The backend refuses areas of another state. After the answer the table loads again. The person now sees the complaints of these areas.

### Request 3: register a customer

1. The person needs an account first. "Invite customer" opens the same `InviteDialog` with only one role.
2. `RegisterCustomerDialog.tsx` sends `POST /platform/crm/customer/on-board` with email, contact, address and four location IDs **of this provider**.
3. The backend saves customer, address and provider link in one transaction and answers with the new `id`.
4. 404 means that nobody has this email. The dialog translates it into "invite the customer first". 409 means that the person is already a customer of this provider.
5. With the `id` the page opens the details. There "Request a meter" shows rate and fixed charge, and sends `POST /platform/crm/meter-connection`.

### Request 4: send a technician

1. `RequestsTab.tsx` loads `GET /platform/city-head/all` for the provider, the own city and the status `PENDING`.
2. `AssignTechnicianDialog.tsx` finds the own area with the same name and offers its active technicians.
3. `POST /platform/city-head/assign/technician` sends the first technician. If somebody was already sent, `PATCH` at the same address replaces the person.
4. The status of the connection stays `PENDING` until the meter is installed. The page shows "Assigned" because it knows the job.
5. The backend checks city, area, role and account again. A finished installation gives 409.

### Request 5: install a meter

1. `MyInstallationsPage.tsx` loads `GET /platform/technician/{own ID}` for the chosen provider.
2. `InstallMeterDialog.tsx` accepts only a whole number from 0. An empty field is an error, because the first bill counts from this number.
3. `POST /platform/technician/install-meter/connection/70` with `{ initialReading: 120 }`. 70 is the ID of the job (`meterConnectionRequestId`), not of the connection.
4. In one transaction the backend creates the meter with its number and sets the connection to `INSTALLED` and the job to `COMPLETED`.
5. The button is disabled while the request runs. If a second request still arrives, the backend answers 409.
6. The job moves to "Completed". Customer details show the meter number.

## 17. Meters, bills and complaints

| Page | File | Main parts |
|---|---|---|
| Meters and readings, biller | `pages/MetersPage.tsx` | `MeterList`, `MeterView`, `ReadingDialog`, `UnbilledReading`, `ReadingPhotos`, `ReadingHistory` |
| Bills, biller | `pages/BillsPage.tsx` | `BillList`, `BillPage`, `SendBillAgain` |
| My meters, customer | `pages/CustomerMetersPage.tsx` | Meters and the own contract data |
| My bills, customer | `pages/CustomerBillsPage.tsx` | The same `BillList` and `BillPage` |
| Bills, provider | `pages/TenantBillsPage.tsx` | The same again, read only |
| My complaints, customer | `pages/CustomerComplaintsPage.tsx` | `NewComplaintDialog` |
| Complaints, provider | `pages/TenantComplaintsPage.tsx` | `TenantComplaintList`, `TenantComplaint` with its dialogs |
| Complaints, technician | `pages/MyComplaintsPage.tsx` | `NoteDialog` |

**How are the meters loaded?** The biller chooses a provider and one of the own areas. The areas come with the login (`/platform/me`). `useMeters` loads all meters of the area, because the backend
cannot search meters. `LocalTable` searches in them. The page of one meter takes its data from the same list, so there is no second request for it.

**What does the reading form check?** A whole number, not negative, not below the previous reading. This is only quick help. The backend checks it again and also knows
the rule "one reading per calendar month". The date is always the time of the server, so the form has no date field.

**How does the location work?** `lib/geolocation.ts` asks the browser only after a click on "Use my location". If the person refuses, a message appears and the form still works:
type the two numbers or leave both empty.

**How is a photo sent?** As `multipart/form-data`, the format of a normal file upload. `ReadingPhotos.tsx` puts the file into a `FormData` object under the name `photo`. JSON would not work well
for a file. The reading is already saved at this time, so a failed upload can be repeated without a second reading.

**Why is a photo not a simple `<img src="http://localhost:8080/...">`?** The browser sends no token for an image address, so the backend would answer 401. A token in the address would be visible in
logs and in the history. So `useFile` loads the file with Axios, `PrivatePhoto` makes a temporary `blob:` address from it, and `URL.revokeObjectURL` frees the memory later.

**Why does the browser not calculate the bill?** Everybody can change JavaScript in the own browser, `0.1 + 0.2` is not exactly `0.3` in JavaScript, and two calculations could
differ. The backend uses `BigDecimal`, saves the result, and `BillView` only shows it. The rate and the tax are saved in the bill. So an old bill stays the same when the rate changes.

A real example from the test: 223 - 100 = 123 kWh. 123 x 8.55 = 1051.65. Tax 18% = 189.297, rounded 189.30. Fixed charge 50.00. Total **1290.95**.

**How do three portals share the bills?** `BillList` and `BillPage` get the address as a prop. Only the biller page also passes the button "Send again". `BillView` prints well: the menu
has the class `print:hidden`, and the dark theme is only for the screen.

**Which status can follow which?**

```
PENDING -> ASSIGNED -> IN_PROGRESS -> FIXED -> RESOLVED
PENDING or FIXED -> ESCALATED -> ASSIGNED -> ...
```

The technician only sets `IN_PROGRESS` and `FIXED`. Only the provider sets `RESOLVED`, after asking the customer.

**Who sees which button?** `getComplaintActions` in `features/complaints/complaintRules.ts` answers this in one place. A complaint has a level (`handlerRole`): personnel, manager or higher manager.
A person needs this level or a higher one. After "Escalate" the person can still read the complaint but no longer change it. Hidden buttons are only comfort: the backend checks every request.

**Which lists load again after a change?**

| Change | Marked as old |
|---|---|
| New or corrected reading | The readings of this meter |
| Photo | The photos of this reading |
| Bill | Everything that starts with `/platform/biller`: meters, readings, bills |
| Complaint | The complaint lists and details of this portal |

### Request 6: submit a reading

1. `MeterView.tsx` shows "Enter reading" only if the history has no reading of this month.
2. `ReadingDialog.tsx` checks the number and both coordinates with Zod.
3. `useSave` sends `POST /platform/biller/meter/generate-reading?tenantId=...` with `{ meterNo, currentReading, latitude, longitude }`.
4. The backend checks the area of the biller, locks the meter, checks the month and the previous reading, and saves.
5. The dialog closes and the readings load again. `UnbilledReading` appears with the next steps. A second reading in the same month gives 409.

### Request 7: upload and show a photo

1. `PhotoUpload.tsx` checks the type (JPEG, PNG) and the size (5 MB) and shows a preview.
2. `ReadingPhotos.tsx` sends `POST /platform/biller/meter/readings/1/photos` with `FormData`.
3. The backend looks at the first bytes of the file, not at its name. A text file called `fake.jpg` is refused with 400.
4. If the meter type needs time between two photos, the button counts down: "Upload in 4 s".
5. `GET .../readings/1/photos` gives only IDs. For each ID `PrivatePhoto.tsx` calls `GET /platform/biller/meter/photos/2` with the token and shows the file.

### Request 8: create a bill

1. "Create bill" is disabled while photos or the rate are missing. The dialog shows both readings and the present rate, but no total.
2. `UnbilledReading.tsx` sends `POST /platform/biller/meter/generate-bill` with `{ meterNo, meterReadingId }`. No amount is sent.
3. The backend calculates, saves the bill and only then sends the email. If the email fails, the bill stays and the message says so.
4. The answer contains the ID of the bill. The page opens `/bills?...&bill=1` and loads `GET /platform/biller/bills/1`.
5. A second click finds a disabled button. If a second request still arrives, the backend answers 409.

### Request 9: a customer opens a bill

1. `CustomerMetersPage.tsx` links to `/customer/bills?provider=...&meter=...`.
2. `BillList.tsx` calls `GET /platform/customer/bills` with `tenantId`, `meterNo`, `month`, `status` and the page.
3. "Details" opens `BillPage.tsx`, which calls `GET /platform/customer/bills/1`.
4. The backend takes the customer from the token. The bill of another person gives 404, even with the correct ID.

### Request 10: a customer reports a problem

1. `CustomerComplaintsPage.tsx` loads the own meters. Without an installed meter the button is disabled and the page explains why.
2. `NewComplaintDialog.tsx` sends `POST /platform/customer/complaints?tenantId=...` with `{ customerMeterId, description }`.
3. The backend checks that the meter belongs to this customer. The status is `PENDING`, the level `PERSONNEL`.
4. The list loads again and shows the new complaint.

### Request 11: the provider sends somebody, the technician fixes, the provider closes

1. `TenantComplaint.tsx` loads `GET /tenant/complaint/1`. Personnel, managers and higher managers get only complaints of their areas, otherwise 403.
2. `AssignComplaintDialog.tsx` offers `GET /tenant/complaint/1/technicians` and sends `POST /tenant/complaint/1/assign` with `{ technicianId }`. The status is now `ASSIGNED`.
3. The technician sees the job in `MyComplaintsPage.tsx`. "Start" sends `PATCH /platform/technician/complaints/1` with `IN_PROGRESS`, "Fixed" sends `FIXED` with a note.
4. The provider reads the note in "Technicians sent". `ResolveComplaintDialog.tsx` sends `PATCH /tenant/complaint/1/resolve` with a closing note.
5. The customer sees "Resolved" and the note after opening the page again.

## 18. Dashboards

`pages/DashboardPage.tsx` is one page for all 15 roles. It puts three things together:

| Part | File | Who |
|---|---|---|
| Number cards | `counts.ts` (list), `CountCard.tsx` | Everybody whose role is in the list |
| Overview of the own work | One `...Overview.tsx` for each portal | Administration, CRM agent, technician, biller, customer, provider |
| Links and account | `getNavigation(user)`, `UserDetails` | Everybody |

All files are in `features/dashboard/`.

**Where do the numbers come from?** The backend has no statistics. But every list answers with `totalElements`. `useTotals` in `hooks/useApiQuery.ts` asks for one record with each filter and keeps only the total:

```tsx
const { totals, error, refetch } = useTotals("/tenant/complaint", [{ status: "PENDING" }, { status: "FIXED" }])
```

That is one small request per number, sent at the same time with `useQueries`. The numbers appear together, when all are known. For a very large company one endpoint with a `GROUP BY` query would be
better. Here nothing had to change in the backend, and the number is always the same as on the page behind it.

**Unknown is not zero.** While a number loads, a grey box is visible. After an error the card says "Could not be loaded". It never shows 0 for something it does not know.

**The charts** are in `Charts.tsx`: `BarChart` for groups (complaints by status) and `MonthChart` for months. They are normal HTML. The length is a percentage of the largest value:

```tsx
<span className="bg-primary block h-full" style={{ width: `${getPercent(bar.value, values)}%` }} />
```

*Why no chart library?* There are two simple forms with a few bars and one colour. That is 70 lines that you can explain, and no extra package to load. For lines, zooming or several series a library such as
Recharts would be right.

*Why is the number next to each bar?* Nobody has to guess a length, and it works without seeing colours. A screen reader reads a list with labels and numbers; the bars have `aria-hidden`.

**The customer sees units and amounts of the last bills.** They come from saved bills. The browser calculates no money, it only rounds the text above the column.

**A bug from this page:** on a phone a long complaint made the page wider than the screen. In a grid a child does not become narrower than its content, unless it may: `min-w-0` in `DashboardParts.tsx`.

### Request 12: the operational head opens the dashboard

1. `DashboardPage` filters `COUNTS` by role: customers, bills, staff, call centres.
2. `ProviderOverview.tsx` asks `useTotals("/tenant/complaint", ...)` for six statuses, and loads the five latest complaints.
3. `BillsByMonth.tsx` asks for the last six months: `GET /tenant/bill?month=2026-12&size=1` and so on.
4. The backend takes the provider from the token. Personnel gets only the complaints of the own areas, so the chart shows only these.
5. A click on "Fixed" opens `/provider/complaints?status=FIXED`. The page takes its first filter from the address.

## 19. Learning order and files to study

If React is new for you, learn in this order. Every step uses only things from the steps before.

| Step | Learn | Section |
|---|---|---|
| 1 | Components, props, JSX, state | 3 |
| 2 | Routes, menu, protected routes | 4, 10 |
| 3 | Hooks and context | 3, 6 |
| 4 | Axios, token header, refresh | 5, 6 |
| 5 | TanStack Query, query keys, tenants | 7, 9 |
| 6 | Tables, pages, search, filters | 7, 15 |
| 7 | Forms with React Hook Form and Zod | 8 |
| 8 | Dependent select boxes, invalidation | 8, 16 |
| 9 | Files, private photos | 17 |
| 10 | Dashboards and charts | 18 |
| 11 | Tests | 12 |

**Then read these files.** Dashboards: `counts.ts`, `CountCard.tsx`, `Charts.tsx`, `CustomerOverview.tsx`, `pages/DashboardPage.test.tsx`.

Administration (the best start):

1. `pages/TenantStaffPage.tsx`: state for filters, a page made of parts
2. `features/staff/StaffTable.tsx`: columns, role rules, confirmation
3. `hooks/useApiQuery.ts` and `hooks/useSave.ts`: loading and changing
4. `features/invitations/InviteDialog.tsx`: a complete form
5. `features/locations/LocationFilter.tsx`: dependent select boxes
6. `features/locations/useLocations.ts`: from a tree to table rows
7. `pages/ProvidersPage.tsx`: a page with several dialogs
8. `pages/StaffPages.test.tsx`: how all this is tested

Provider setup, customers and installations:

1. `features/places/places.ts`: dependent select boxes in two small functions
2. `features/meterTypes/MeterTypeDialog.tsx`: numbers in a form
3. `features/customers/CustomerList.tsx`: search, filter, order and pages in the backend
4. `features/providers/useChosenProvider.ts`: state in the address
5. `features/customers/RegisterCustomerDialog.tsx`: the longest form
6. `features/installations/RequestsTab.tsx` and `AssignTechnicianDialog.tsx`: joining two answers
7. `features/installations/InstallMeterDialog.tsx`: a short complete example
8. `pages/InstallationPages.test.tsx`: how it is tested

Meters, bills and complaints:

1. `features/meters/ReadingDialog.tsx`: a form with a rule that depends on other data
2. `components/PhotoUpload.tsx` and `features/meters/ReadingPhotos.tsx`: files and `FormData`
3. `features/meters/PrivatePhoto.tsx`: an effect that cleans up after itself
4. `features/meters/UnbilledReading.tsx`: from the reading to the bill
5. `features/bills/BillList.tsx` and `BillView.tsx`: one part for three portals
6. `features/complaints/complaintRules.ts`: all button rules in one function
7. `features/complaints/TenantComplaint.tsx`: details, actions and history
8. `pages/ComplaintPages.test.tsx`: a fake backend that changes its answers
