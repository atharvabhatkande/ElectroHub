# Backend Code Walkthrough

A guided tour through the important files, in the order in which they are easiest to understand. Read it next to the open code. The ideas behind it are in
[PROJECT_EXPLANATION.md](PROJECT_EXPLANATION.md).

## How to use it

Every important class has: why it exists, what to know, annotations, methods, the classes it uses, and the classes that use it. The lists come from the code of
26 December 2026.

**The same shape everywhere**

```text
Controller  receives the request, validates it, calls one service method
Service     checks the rules and changes data
Repository  reads and writes the database
Mapper      turns an entity into a response
```

For platform staff who work with a provider there is one more step:

```text
Controller -> platform service (checks rights, switches schema) -> helper -> tenant service -> repository
```

**Annotations that appear all the time**

| Annotation | Meaning |
|---|---|
| `@RestController`, `@RequestMapping` | This class answers HTTP requests below this path |
| `@Service`, `@Component` | Spring creates one object of this class and gives it to others |
| `@RequiredArgsConstructor` | Lombok writes the constructor for all `final` fields, and Spring fills it |
| `@Transactional` | All database changes of this method are saved together or not at all |
| `@Valid`, `@NotNull`, `@NotBlank` | Check the input before the method runs. A mistake gives 400 |
| `@AuthenticationPrincipal` | The logged-in user from the token |
| `@Value("${...}")` | A value from `application.yaml` |
| `@Entity`, `@ManyToOne` | A table, and a link to another table |
| `@Query` | An own query in JPQL |
| `@Lock(PESSIMISTIC_WRITE)` | Lock the row until the transaction ends |

**A plan for studying**

| Day | Groups | Afterwards you can explain |
|---|---|---|
| 1 | 1, 2, 3 | How one application keeps providers apart |
| 2 | 4, 5, 15 | What happens to a request before it reaches a controller |
| 3 | 6, 7, 8 | How a provider is created and who may see whom |
| 4 | 9, 10, 11 | Registration in one transaction, the steps of a complaint |
| 5 | 12, 13, 14 | From a meter to a correct bill |
| 6 | 16, and the debugging examples | How you know that it works |

If you have only one hour: `JwtFilter`, `CustomMultiTenantConnectionProvider`, `SecurityConfig`, `CrmService`, `BillingService`, `TenantIsolationTest`.

## 1. Application configuration

### 1. [ElectricityservicemanagementApplication](../src/main/java/com/atharva/electricityservicemanagement/ElectricityservicemanagementApplication.java)

**Why it exists:** Starts the program. Spring Boot scans this package and all packages below it for classes with annotations such as `@Service`.

**What to know:** One line of code. The interesting part is what Spring does because of `@SpringBootApplication`.

- **Annotations:** `@SpringBootApplication`

### 2. `application.yaml`

**Why it exists:** All settings: database, mail, token lifetimes, tax, login limit, photo folder, frontend address.

**What to know:** `${DB_URL}` has no default, so the application does not start without it. `${BILL_TAX_PERCENT:18}` has the default 18. Secrets are never written here. `application-local.yaml` is added in the `local` profile: it reads `.env` and prints emails instead of sending them.

### 3. [FirstAdminSetup](../src/main/java/com/atharva/electricityservicemanagement/common/config/FirstAdminSetup.java)

**Why it exists:** Everybody needs an invitation, so an empty database needs one first user.

**What to know:** Creates one `SUPER_ADMIN` only if `ADMIN_EMAIL` and `ADMIN_PASSWORD` are set **and** there are no users. There is no built-in password. After the first start it does nothing.

- **Annotations:** `@Component`, `@RequiredArgsConstructor`, `@Value`, `@Override`
- **Methods:** `run`
- **Uses:** `PlatformUserRepository`

## 2. Database and Flyway

### 4. `db/migration/platform/V1__*.sql to V11`

**Why it exists:** The history of the `public` tables. Start with V1 for the tables, then V7 and V9 for the unique rules, then V11.

**What to know:** Flyway runs each file once and remembers it in `flyway_schema_history`. Never edit a file that was already applied; add the next number.

### 5. `db/migration/tenant/V1__*.sql to V13`

**Why it exists:** The same for every provider schema. Study V10 (readings, rates, bills), V12 (call centres) and V13 (reading location).

**What to know:** V10 uses `CHECK ... NOT VALID`: new rows must follow the rule, old rows stay untouched.

### 6. [TenantMigrationService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/TenantMigrationService.java)

**Why it exists:** Spring Boot migrates only the `public` schema. This class migrates every tenant schema, before the first request is accepted.

**What to know:** `SmartInitializingSingleton` is called when all objects exist but the web server is not open yet. Every tenant is tried. If one fails, the start stops with a list of the failed schemas. Flyway undoes the failed file, so no data is lost.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Override`
- **Methods:** `afterSingletonsInstantiated`, `migrateAllTenants`, `migrateSchema`
- **Uses:** `TenantRepository`
- **Used by:** `TenantService`

## 3. Multi-tenancy

### 7. [TenantContext](../src/main/java/com/atharva/electricityservicemanagement/common/config/TenantContext.java)

**Why it exists:** Remembers which schema the current request uses.

**What to know:** `ThreadLocal` means every thread has its own value. The server reuses threads, so the value must be cleared at the end.

- **Annotations:** none
- **Methods:** `setCurrentTenant`, `setCurrentSchema`, `getCurrentTenant`, `getCurrentSchema`, `clear`
- **Used by:** `BillerService`, `CityHeadService`, `CrmService`, `CustomCurrentTenantIdentifierResolver`, `CustomUserDetailsService`, `CustomerMeterConnectionRequestService`, `CustomerService`, `JwtFilter`, `LoginAttemptService` and 6 more

### 8. [TenantSchemaResolver](../src/main/java/com/atharva/electricityservicemanagement/common/config/TenantSchemaResolver.java)

**Why it exists:** The only place that turns a tenant ID into a schema name.

**What to know:** Uses the stored `schema_name`, never the provider's name. Refuses unknown and inactive tenants. Checks the name with `tenant_[a-z0-9_]+`, because it becomes part of an SQL command.

- **Annotations:** `@Component`, `@RequiredArgsConstructor`
- **Methods:** `getTenantSchema`, `isValidSchemaName`
- **Uses:** `TenantRepository`
- **Used by:** `BillerService`, `CityHeadService`, `CrmService`, `CustomMultiTenantConnectionProvider`, `CustomerMeterConnectionRequestService`, `InvitationService`, `JwtFilter`, `MasterCustomerService`, `TechnicianService` and 2 more

### 9. [CustomCurrentTenantIdentifierResolver](../src/main/java/com/atharva/electricityservicemanagement/common/config/CustomCurrentTenantIdentifierResolver.java)

**Why it exists:** Hibernate asks this class "which tenant now?" when it opens a session.

**What to know:** Returns the value of `TenantContext`. A session keeps its answer, so the schema must be switched **before** a transaction starts.

- **Annotations:** `@Component`, `@Override`
- **Methods:** `resolveCurrentTenantIdentifier`, `validateExistingCurrentSessions`, `customize`

### 10. [CustomMultiTenantConnectionProvider](../src/main/java/com/atharva/electricityservicemanagement/common/config/CustomMultiTenantConnectionProvider.java)

**Why it exists:** Hibernate gets its database connections here.

**What to know:** Runs `SET search_path TO tenant_x, public` on the connection, and sets it back to `public` before the connection returns to the pool. If that fails, the connection is still closed.

- **Annotations:** `@Component`, `@RequiredArgsConstructor`, `@Override`
- **Methods:** `getAnyConnection`, `releaseAnyConnection`, `getConnection`, `releaseConnection`, `supportsAggressiveRelease`, `isUnwrappableAs`, `unwrap`, `customize`

## 4. Authentication

### 11. [JwtFilter](../src/main/java/com/atharva/electricityservicemanagement/common/filter/JwtFilter.java)

**Why it exists:** Runs before every request: who is it, and which tenant?

**What to know:** With a token, the tenant comes from the token and the header is ignored. Without a token, `/tenant/**` uses the header `X-TENANT-NAME`. The user is loaded from the database each time, so a disabled person is stopped at once. `finally` clears `TenantContext`.

- **Annotations:** `@Component`, `@RequiredArgsConstructor`, `@Override`
- **Methods:** `doFilterInternal`
- **Uses:** `JwtUtil`, `TenantSchemaResolver`, `CustomUserDetailsService`, `ErrorResponseWriter`
- **Used by:** `SecurityConfig`

### 12. [JwtUtil](../src/main/java/com/atharva/electricityservicemanagement/common/util/JwtUtil.java)

**Why it exists:** Creates and reads tokens.

**What to know:** A token contains user name, roles, type (`access` or `refresh`), tenant and a random ID. The signature proves that nobody changed it. The content is readable, so no secrets in it. The type is checked, so a refresh token cannot be used as an access token.

- **Annotations:** `@Component`, `@Value`
- **Methods:** `generatePlatformTokens`, `generateTenantTokens`, `generateTokenInternal`, `extractTypeFromToken`, `extractTenantIdFromToken`, `extractClaims`, `extractUsername`, `getUsernameFromRefreshToken`
- **Used by:** `AuthService`, `JwtFilter`, `TenantAuthService`

### 13. [CustomUserDetailsService](../src/main/java/com/atharva/electricityservicemanagement/common/security/CustomUserDetailsService.java)

**Why it exists:** Spring Security asks it for the user.

**What to know:** Looks into `platform_users` or, if a tenant schema is active, into `tenant_users`.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Override`
- **Methods:** `loadUserByUsername`
- **Uses:** `PlatformUserRepository`, `TenantUserRepository`
- **Used by:** `JwtFilter`, `SecurityConfig`

### 14. [AuthService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/AuthService.java)

**Why it exists:** Login, registration, refresh and logout of platform users.

**What to know:** Order at login: count the attempt, check the password, create two tokens, save only the **hash** of the refresh token. Registration takes the role from the invitation, never from the request, and deletes the invitation. `linkHeadToLocation` makes an invited head the head of their location.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Value`, `@Transactional`, `@Valid`
- **Methods:** `loginPlatformUser`, `registerPlatformUser`, `logoutUser`, `generateAccessToken`, `getALlRoles`
- **Uses:** `PlatformUserRepository`, `JwtUtil`, `LoginAttemptService`, `InvitationRepository`, `RefreshTokenRepository`
- **Used by:** `AuthController`, `FirstAdminSetup`

### 15. [TenantAuthService](../src/main/java/com/atharva/electricityservicemanagement/tenant/service/TenantAuthService.java)

**Why it exists:** The same for provider staff, in the schema of the provider.

**What to know:** Compare it with `AuthService`. The two are similar on purpose: users, tables and rules are separate, and two plain classes are easier to read than one shared one.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Value`, `@Transactional`
- **Methods:** `registerTenantPoc`, `registerTenantUser`, `loginTenantUser`, `logoutUser`, `generateAccessToken`, `getAllRoles`
- **Uses:** `TenantUserRepository`, `InvitationRepository`, `TenantRefreshTokenRepository`, `JwtUtil`, `LoginAttemptService`, `TenantInvitationRepository`
- **Used by:** `TenantAuthController`

### 16. [TokenHasher](../src/main/java/com/atharva/electricityservicemanagement/common/util/TokenHasher.java)

**Why it exists:** A stolen copy of the database must not contain usable tokens.

**What to know:** SHA-256 of the token. Passwords use slow BCrypt because people choose weak ones. A token is long and random, so a fast hash is enough. After a logout the stored hash is empty and nothing matches.

- **Annotations:** none
- **Methods:** `hash`, `matches`
- **Used by:** `AuthService`, `TenantAuthService`

### 17. [LoginAttemptService](../src/main/java/com/atharva/electricityservicemanagement/common/security/LoginAttemptService.java)

**Why it exists:** Makes password guessing slow.

**What to know:** Counts attempts per schema, user name and client address. After 5 it throws 429 for 15 minutes. It counts **before** the password check, so parallel requests cannot slip through. At most 10,000 entries. Kept in memory: lost at a restart.

- **Annotations:** `@Service`, `@Override`, `@Value`
- **Methods:** `startAttempt`, `loginSucceeded`
- **Used by:** `AuthService`, `TenantAuthService`

## 5. Authorization

### 18. [SecurityConfig](../src/main/java/com/atharva/electricityservicemanagement/common/security/SecurityConfig.java)

**Why it exists:** One place that shows which role may call which URL.

**What to know:** Rules are read from top to bottom and the first match wins, so `/platform/state/page/**` stands before `/platform/state/**`. The last rule is `denyAll()`: a forgotten URL is closed. CORS allows only the address of the frontend.

- **Annotations:** `@Configuration`, `@RequiredArgsConstructor`, `@Bean`, `@Value`, `@Primary`
- **Methods:** `securityFilterChain`, `corsConfigurationSource`, `passwordEncoder`, `userDetailsService`, `authenticationManager`
- **Uses:** `JwtFilter`, `CustomUserDetailsService`, `ErrorResponseWriter`

### 19. [RoleType](../src/main/java/com/atharva/electricityservicemanagement/platform/enums/RoleType.java)

**Why it exists:** The roles and their order. A lower number means a higher rank.

**What to know:** `getHighestPriorityRole` is used for "who may invite or disable whom". Roles are stored as a set, because a head also has the roles below.

- **Annotations:** `@Getter`
- **Methods:** `getHighestPriorityRole`
- **Used by:** `AreaService`, `AuthService`, `CityService`, `CrmService`, `DistrictService`, `FirstAdminSetup`, `Invitation`, `InvitationDetailsResponse`, `InvitationRequest` and 15 more

### 20. [InvitationService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/InvitationService.java)

**Why it exists:** Nobody signs up freely. This class decides who may invite whom.

**What to know:** `checkInviteAuthority`: only lower roles; a CRM agent only customers; a POC only by Sales or above. The email is sent last inside the transaction, so a failed email also undoes the saved invitation.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Value`, `@Transactional`
- **Methods:** `sendInvitation`, `inviteStateHead`, `inviteDistrictHead`, `inviteCityHead`, `getInvitations`
- **Uses:** `InvitationRepository`, `PlatformUserRepository`, `TenantRepository`, `TenantSchemaResolver`, `EmailService`, `InvitationMapper`
- **Used by:** `CityService`, `DistrictService`, `InvitationController`, `StateService`, `TenantService`

## 6. Master administration

### 21. [StateService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/StateService.java)

**Why it exists:** Creates states and assigns their heads. `DistrictService`, `CityService` and `AreaService` follow the same pattern one level lower.

**What to know:** A registered head is assigned at once, otherwise they are invited. Heads see only their own locations (`findVisible`).

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Transactional`, `@Valid`
- **Methods:** `addState`, `getALlStates`, `getState`, `assignStateHead`
- **Uses:** `StateRepository`, `StateMapper`, `InvitationService`, `PlatformUserRepository`, `StaffService`
- **Used by:** `StateController`

### 22. [ServiceAreaService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/ServiceAreaService.java)

**Why it exists:** Says which technician or biller works in which area.

**What to know:** Only the head of the city may add one, and the person must have the matching role. These rows later decide what a biller may see.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`
- **Methods:** `addServiceArea`, `getServiceArea`, `getServiceAreaOfCity`, `getServiceAreaOfDistrict`, `getServiceAreaOfState`, `getServiceAreaOfAllState`, `getEmployeeOfServiceArea`
- **Uses:** `ServiceAreaRepository`, `AreaRepository`, `StaffService`, `CityRepository`, `DistrictRepository`, `StateRepository`, `ServiceAreaMapper`
- **Used by:** `ServiceAreaController`

### 23. [PortfolioService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/PortfolioService.java)

**Why it exists:** Says which sales person looks after which provider.

**What to know:** An active row gives Sales access to the provider. The rule itself is the query `TenantRepository.isTenantOfSalesUser`.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Transactional`
- **Methods:** `assignPortfolio`, `getAllPortfolios`, `getPortfolio`, `updatePortfolio`
- **Uses:** `PortfolioRepository`, `StaffService`, `TenantRepository`, `PortfolioMapper`
- **Used by:** `PortfolioController`

### 24. [TenantBillingService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/TenantBillingService.java)

**Why it exists:** Invoices from the service company to a provider. Not the customer bills.

**What to know:** A small class: create, list, change the status. A good first service to read.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Transactional`
- **Methods:** `generateBill`, `getALlBillsOfTenant`, `getALlBillsOfAllTenant`, `updateBillStatus`
- **Uses:** `TenantBillingRepository`, `TenantRepository`, `TenantBillingMapper`
- **Used by:** `TenantBillingController`

## 7. Tenant onboarding

### 25. [TenantController](../src/main/java/com/atharva/electricityservicemanagement/platform/controller/TenantController.java)

**Why it exists:** Receives the requests about providers. A typical controller.

**What to know:** Validates with `@Valid`, takes the user from `@AuthenticationPrincipal`, calls one service method and wraps the answer in `ApplicationResponse`. It contains no rules.

- **Annotations:** `@RestController`, `@RequestMapping`, `@RequiredArgsConstructor`, `@PostMapping`, `@Valid`, `@AuthenticationPrincipal`, `@GetMapping`, `@RequestParam`, `@PatchMapping`
- **Methods:** `onBoardTenant`, `getAllTenants`, `getTenant`, `updateTenantData`
- **Uses:** `TenantService`

### 26. [TenantService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/TenantService.java)

**Why it exists:** Creates a provider with its own schema.

**What to know:** Name check, `CREATE SCHEMA`, Flyway, tenant row, invitation of the POC. These steps cannot share one transaction, so the `catch` block removes what was created. Renaming changes only the display name.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Valid`
- **Methods:** `onBoardTenant`, `getAllTenants`, `getTenant`, `getProviders`, `updateTenantData`
- **Uses:** `TenantRepository`, `InvitationService`, `TenantMigrationService`, `TenantMapper`
- **Used by:** `ProviderController`, `TenantController`

## 8. Staff management

### 27. [StaffService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/StaffService.java)

**Why it exists:** Staff list, own profile, disabling accounts, and `getActiveUserWithRole`.

**What to know:** `getActiveUserWithRole` is used whenever somebody is chosen for a job: the person must exist, be enabled and have the role. Only a higher rank may disable somebody, and that also deletes the refresh token.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Transactional`
- **Methods:** `getStaff`, `getStaffMember`, `getCurrentUser`, `updateName`, `changeAccountStatus`, `getActiveUserWithRole`
- **Uses:** `PlatformUserRepository`, `StateRepository`, `DistrictRepository`, `CityRepository`, `ServiceAreaRepository`, `RefreshTokenRepository`, `StaffMapper`, `LocationMapper`
- **Used by:** `CityService`, `CrmService`, `DistrictService`, `PortfolioService`, `ServiceAreaService`, `StaffController`, `StateService`, `TechnicianService`

### 28. [TenantStaffService](../src/main/java/com/atharva/electricityservicemanagement/tenant/service/TenantStaffService.java)

**Why it exists:** The same for the staff of one provider.

**What to know:** There is no tenant check in the code, because the schema of the token already limits every query to one provider.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Transactional`
- **Methods:** `getStaff`, `getStaffMember`, `changeAccountStatus`
- **Uses:** `TenantUserRepository`, `TenantRefreshTokenRepository`, `TenantStaffMapper`
- **Used by:** `TenantStaffController`

## 9. Customer management

### 29. [CrmService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/CrmService.java)

**Why it exists:** Platform staff work with customers of a provider. The clearest example of switching the schema.

**What to know:** Check the rights in `public`, switch the schema, call the helper. It must **not** be `@Transactional`: a transaction would keep the first schema.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`
- **Methods:** `addCustomer`, `getCustomers`, `getCustomer`, `updateCustomer`, `createMeterConnection`, `getMeterDetails`, `searchLocations`
- **Uses:** `StaffService`, `TenantSchemaResolver`, `TenantRepository`, `CrmHelper`
- **Used by:** `CrmController`

### 30. [CrmHelper](../src/main/java/com/atharva/electricityservicemanagement/helper/CrmHelper.java)

**Why it exists:** The bridge between the platform side and the tenant side.

**What to know:** Only passes calls on. All helpers exist for this reason: they are called after the switch, and the tenant services behind them start their own transaction.

- **Annotations:** `@Component`, `@RequiredArgsConstructor`
- **Methods:** `addCustomer`, `getCustomers`, `getCustomer`, `updateCustomer`, `searchLocations`, `getMeterDetailsForCrm`, `createMeterConnection`
- **Uses:** `CustomerService`, `MeterTypeService`, `MeterConnectionService`, `TenantAreaService`
- **Used by:** `CrmService`

### 31. [CustomerService](../src/main/java/com/atharva/electricityservicemanagement/tenant/service/CustomerService.java)

**Why it exists:** Registers and shows customers.

**What to know:** `addCustomer` is one transaction over two schemas: customer and address in the tenant schema, the link `master_customer` in `public`. It works because both are in one database and use one connection.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Transactional`
- **Methods:** `addCustomer`, `getCustomers`, `getCustomer`, `getOwnDetails`, `updateCustomer`, `verifyAccess`
- **Uses:** `CustomerRepository`, `CustomerAddressRepository`, `MeterConnectionRepository`, `CustomerMeterRepository`, `TenantAreaRepository`, `MasterCustomerRepository`, `CustomerMapper`
- **Used by:** `CrmHelper`, `CustomerHelper`, `TenantCustomerController`

### 32. [CustomerRepository](../src/main/java/com/atharva/electricityservicemanagement/tenant/repository/CustomerRepository.java)

**Why it exists:** Contains the condition for who may see a customer.

**What to know:** The list and the single record use the same condition, so they cannot disagree.

- **Annotations:** `@Repository`, `@Query`
- **Methods:** `findByUsername`, `findCustomers`, `isVisibleToUser`
- **Used by:** `BillingService`, `ComplaintService`, `CustomerMeterService`, `CustomerService`, `MeterConnectionService`

### 33. [MasterCustomerService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/MasterCustomerService.java)

**Why it exists:** Everything a customer sees about themselves.

**What to know:** `switchToCustomerTenant` checks in `master_customer` that the person belongs to this provider, then switches. The user name always comes from the token.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`
- **Methods:** `getProviderCustomerMeters`, `getProviderCustomerMeterBills`, `getBill`, `getOwnDetails`, `createComplaint`, `getComplaints`, `getComplaint`
- **Uses:** `TenantSchemaResolver`, `MasterCustomerRepository`, `CustomerHelper`
- **Used by:** `MasterCustomerController`

## 10. CRM and complaints

### 34. [ComplaintService](../src/main/java/com/atharva/electricityservicemanagement/tenant/service/ComplaintService.java)

**Why it exists:** All steps of a complaint. The best class for learning a status flow without a framework.

**What to know:** `findForHandling` is used by every change: lock the row, check the area, check the level, check that it is not closed. A wrong step gives 409. Escalation moves `handlerRole` from `PERSONNEL` to `MANAGER` to `HIGHER_MANAGER`.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Transactional`
- **Methods:** `createComplaint`, `getComplaintsOfCustomer`, `getComplaintOfCustomer`, `getComplaints`, `getComplaint`, `getAvailableTechnicians`, `assignTechnician`, `escalate`, `resolve`, `getWorkOfTechnician`, `updateWork`
- **Uses:** `ComplaintRepository`, `ComplaintAssignmentRepository`, `CustomerRepository`, `CustomerMeterRepository`, `BpoAreaRepository`, `WorkforceHelper`, `ComplaintMapper`
- **Used by:** `ComplaintController`, `CustomerHelper`, `TechnicianHelper`

### 35. [BpoService](../src/main/java/com/atharva/electricityservicemanagement/tenant/service/BpoService.java)

**Why it exists:** Call centres: one per state, and the areas of each staff member.

**What to know:** `assignAreas` replaces the whole list of a person. The areas must be in the state of the call centre. `ComplaintService` reads these rows to decide what a staff member sees.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Transactional`
- **Methods:** `addBpo`, `getBpos`, `updateBpo`, `getStaff`, `assignAreas`
- **Uses:** `BpoRepository`, `BpoAreaRepository`, `TenantStateRepository`, `TenantAreaRepository`, `TenantUserRepository`, `BpoMapper`
- **Used by:** `BpoController`

### 36. [ComplaintController](../src/main/java/com/atharva/electricityservicemanagement/tenant/controller/ComplaintController.java)

**Why it exists:** The URLs of the provider for complaints.

**What to know:** The technician's part is in `TechnicianController`, the customer's part in `MasterCustomerController`, because they are platform users.

- **Annotations:** `@RestController`, `@RequiredArgsConstructor`, `@RequestMapping`, `@Operation`, `@GetMapping`, `@AuthenticationPrincipal`, `@RequestParam`, `@PostMapping`, `@Valid`, `@PatchMapping`
- **Methods:** `getComplaints`, `getComplaint`, `getAvailableTechnicians`, `assignTechnician`, `escalate`, `resolve`
- **Uses:** `ComplaintService`

## 11. Workforce

### 37. [WorkforceHelper](../src/main/java/com/atharva/electricityservicemanagement/helper/WorkforceHelper.java)

**Why it exists:** One rule for "which technicians can be sent here".

**What to know:** Enabled, with a service area of type `TECHNICIAN` in the same area. Complaints and installations both use it.

- **Annotations:** `@Component`, `@RequiredArgsConstructor`
- **Methods:** `getTechnicians`, `getTechnician`
- **Uses:** `ServiceAreaRepository`
- **Used by:** `ComplaintService`, `CustomerMeterConnectionRequestService`

### 38. [LocationHelper](../src/main/java/com/atharva/electricityservicemanagement/helper/LocationHelper.java)

**Why it exists:** Platform and provider have separate location tables with different IDs. This class decides whether two areas are the same place.

**What to know:** Compares area, city, district and state by name. Two cities can both have a "Shivaji Nagar", so the area name alone is not enough.

- **Annotations:** `@Component`, `@RequiredArgsConstructor`
- **Methods:** `findTenantAreaIds`, `findTenantCityIds`, `isSameArea`
- **Uses:** `TenantAreaRepository`, `TenantCityRepository`
- **Used by:** `BillerHelper`, `BillerService`, `CityHeadService`, `CustomerMeterConnectionRequestService`

### 39. [CustomerMeterConnectionRequestService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/CustomerMeterConnectionRequestService.java)

**Why it exists:** The city head sends a technician to install a meter, or replaces them.

**What to know:** The technician must work in the area. A finished job cannot be changed (409).

- **Annotations:** `@Service`, `@RequiredArgsConstructor`
- **Methods:** `createCustomerMeterConnectionRequest`, `reassignTechnician`, `getAssignedRequests`
- **Uses:** `CustomerMeterConnectionRequestRepository`, `CityHeadHelper`, `LocationHelper`, `WorkforceHelper`, `TenantSchemaResolver`, `AreaRepository`, `PlatformUserRepository`
- **Used by:** `CityHeadController`

## 12. Meter installation

### 40. [TechnicianService](../src/main/java/com/atharva/electricityservicemanagement/platform/service/TechnicianService.java)

**Why it exists:** Work list and actions of a technician.

**What to know:** Before using the row ID it compares the tenant of the request, because every provider can have a connection 5.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`
- **Methods:** `getMetersAssigned`, `installMeter`, `getComplaints`, `updateComplaint`
- **Uses:** `PlatformUserRepository`, `CustomerMeterConnectionRequestRepository`, `TechnicianHelper`, `StaffService`, `TenantSchemaResolver`, `TenantRepository`
- **Used by:** `TechnicianController`

### 41. [CustomerMeterService](../src/main/java/com/atharva/electricityservicemanagement/tenant/service/CustomerMeterService.java)

**Why it exists:** Creates the installed meter.

**What to know:** One transaction: insert the meter with its initial reading, set the connection to `INSTALLED`, set the job to `COMPLETED`.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Transactional`
- **Methods:** `installCustomerMeter`, `getAllCustomerMeterForBilling`, `getAreaOfCustomerMeter`, `getProviderCustomerMeters`
- **Uses:** `CustomerMeterRepository`, `MeterConnectionRepository`, `CustomerRepository`, `CustomerMeterConnectionRequestRepository`, `CustomerMeterMapper`
- **Used by:** `BillerHelper`, `CustomerHelper`, `TechnicianHelper`

## 13. Meter readings

### 42. [MeterReadingService](../src/main/java/com/atharva/electricityservicemanagement/tenant/service/MeterReadingService.java)

**Why it exists:** Rules for readings.

**What to know:** One per calendar month, not lower than the previous one, starting at the initial reading. The meter row is locked first. A mistake can be corrected until the bill exists.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Transactional`
- **Methods:** `generateMeterReadings`, `updateMeterReading`, `getMeterReadings`, `getReadingsOfMeter`, `getMeterNo`
- **Uses:** `MeterReadingRepository`, `CustomerMeterRepository`, `BillingRepository`, `MeterReadingMapper`
- **Used by:** `BillerHelper`

### 43. [MeterReadingPhotoService](../src/main/java/com/atharva/electricityservicemanagement/tenant/service/MeterReadingPhotoService.java)

**Why it exists:** Photos of a reading.

**What to know:** Checks the waiting time between photos and that there is no bill yet. Saves the row first and the file last, so a failed file undoes the row.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Transactional`
- **Methods:** `addPhoto`, `getPhotos`, `getPhotoFile`, `getMeterNo`
- **Uses:** `MeterReadingPhotoRepository`, `MeterReadingRepository`, `CustomerMeterRepository`, `BillingRepository`, `MeterReadingMapper`, `PhotoStorage`
- **Used by:** `BillerHelper`

### 44. [PhotoStorage](../src/main/java/com/atharva/electricityservicemanagement/common/util/PhotoStorage.java)

**Why it exists:** Saves and loads files in a private folder.

**What to know:** Checks the first bytes of the file, makes its own file name, and refuses any path outside the folder.

- **Annotations:** `@Component`, `@Value`
- **Methods:** `createFileName`, `save`, `load`
- **Used by:** `MeterReadingPhotoService`

## 14. Electricity billing

### 45. [BillerController](../src/main/java/com/atharva/electricityservicemanagement/platform/controller/BillerController.java)

**Why it exists:** All URLs of a biller. The largest controller, but every method has the same form.

**What to know:** `BillerService` switches the schema, `BillerHelper` checks the area, the tenant services do the work.

- **Annotations:** `@RestController`, `@RequiredArgsConstructor`, `@RequestMapping`, `@GetMapping`, `@RequestParam`, `@AuthenticationPrincipal`, `@Operation`, `@PostMapping`, `@Valid`, `@PatchMapping`, `@RequestPart`
- **Methods:** `getAllCustomerMeterForBilling`, `generateMeterReadings`, `getMeterReadings`, `generateMeterBill`, `updateMeterReading`, `getReadingsOfMeter`, `addPhoto`, `getPhotos`, `getPhotoFile`, `getBills`, `getBill`, `resendBill`
- **Uses:** `BillerService`

### 46. [BillerHelper](../src/main/java/com/atharva/electricityservicemanagement/helper/BillerHelper.java)

**Why it exists:** Checks that a meter is in an area of the biller, and sends the bill email.

**What to know:** `generateMeterBill` here is not transactional. So the bill is already saved when the email is sent, and a mail problem cannot undo it.

- **Annotations:** `@Component`, `@RequiredArgsConstructor`
- **Methods:** `getAllCustomerMeterForBilling`, `generateMeterReadings`, `updateMeterReading`, `getMeterReadings`, `getReadingsOfMeter`, `addPhoto`, `getPhotos`, `getPhotoFile`, `generateMeterBill`, `resendBill`, `getBills`, `getBill`
- **Uses:** `CustomerMeterService`, `MeterReadingService`, `MeterReadingPhotoService`, `ServiceAreaRepository`, `BillingService`, `BillEmailService`, `LocationHelper`
- **Used by:** `BillerService`

### 47. [BillingService](../src/main/java/com/atharva/electricityservicemanagement/tenant/service/BillingService.java)

**Why it exists:** Calculates and shows bills. The most important class to be able to explain.

**What to know:** Read `generateMeterBill` first, then `createBill`. Money is `BigDecimal`. The bill copies rate, fixed charge and tax, so later price changes do not touch it. The rate is the one of the day the bill is created.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`, `@Value`, `@Transactional`
- **Methods:** `generateMeterBill`, `getProviderCustomerMeterBills`, `getBillOfCustomer`, `getBills`, `getBillsOfAreas`, `getBill`
- **Uses:** `BillingRepository`, `MeterReadingRepository`, `MeterReadingPhotoRepository`, `CustomerMeterRepository`, `CustomerRepository`, `BillingMapper`
- **Used by:** `BillEmailService`, `BillerHelper`, `CustomerHelper`, `TenantBillController`

### 48. [BillEmailService](../src/main/java/com/atharva/electricityservicemanagement/tenant/service/BillEmailService.java)

**Why it exists:** Writes the text of the bill email.

**What to know:** Used after billing and by "send again". Throws a `MailException`; the caller decides what that means.

- **Annotations:** `@Service`, `@RequiredArgsConstructor`
- **Methods:** `sendBill`
- **Uses:** `BillingService`, `EmailService`
- **Used by:** `BillerHelper`

### 49. [CustomerMeterRepository](../src/main/java/com/atharva/electricityservicemanagement/tenant/repository/CustomerMeterRepository.java)

**Why it exists:** Contains `findForUpdate`, which locks one meter.

**What to know:** `PESSIMISTIC_WRITE` becomes `SELECT ... FOR UPDATE`. A second request for the same meter waits until the first is finished.

- **Annotations:** `@Repository`, `@Lock`, `@Query`
- **Methods:** `findByCustomerMeterConnection_Id`, `findByCustomerMeterConnection_CustomerAddress_TenantArea_IdIn`, `findByMeterNo`, `findForUpdate`, `findByCustomer_Id`
- **Used by:** `BillingService`, `ComplaintService`, `CustomerMeterService`, `CustomerService`, `MeterReadingPhotoService`, `MeterReadingService`

## 15. Exception handling

### 50. [GlobalExceptionHandler](../src/main/java/com/atharva/electricityservicemanagement/common/exception/GlobalExceptionHandler.java)

**Why it exists:** Turns exceptions into the common error format.

**What to know:** Services only throw, for example `NotFoundException`. Unknown errors are logged with details, but the client gets a general text. A violated unique rule of the database becomes 409.

- **Annotations:** `@ControllerAdvice`, `@ExceptionHandler`
- **Methods:** `handleNotFoundException`, `handleConflict`, `handleAuthenticationException`, `handleForbiddenException`, `handleInvalidSortField`, `handleBadRequestException`, `handleDataIntegrityViolation`, `handleTooManyRequests`, `handleMailException`, `handleMissingParameter`, `handleMissingPart`, `handleInvalidUpload`, `handleUnreadableRequest`, `handleUnexpectedException`, `handleValidationException`

### 51. [ErrorResponseWriter](../src/main/java/com/atharva/electricityservicemanagement/common/util/ErrorResponseWriter.java)

**Why it exists:** Errors inside the security filters never reach the class above.

**What to know:** Writes the same JSON for 401 and 403.

- **Annotations:** `@Component`, `@RequiredArgsConstructor`
- **Methods:** `write`
- **Used by:** `JwtFilter`, `SecurityConfig`

## 16. Automated testing

### 52. [IntegrationTest](../src/test/java/com/atharva/electricityservicemanagement/IntegrationTest.java)

**Why it exists:** The base of the tests.

**What to know:** Starts a temporary PostgreSQL and the whole application, and replaces `EmailService` with a mock. A real PostgreSQL is needed because schemas and `search_path` are its features.

- **Annotations:** `@SpringBootTest`, `@AutoConfigureMockMvc`, `@ActiveProfiles`, `@MockitoBean`, `@Autowired`, `@DynamicPropertySource`, `@AfterEach`, `@test`
- **Helpers:** `unique`, `createPlatformUser`, `onboardTenant`, `createTenantUser`, `insert`, `count`, `loginPlatform`, `loginTenant`, `loginBody`, `readTokens`, `getAs`, `postAs`, `patchAs`, `send`, `registerInvited`, `registerBody`, `readId`, `findUser`

### 53. [WorkflowTest](../src/test/java/com/atharva/electricityservicemanagement/WorkflowTest.java)

**Why it exists:** Helper methods to build a provider, a customer, a meter and a complaint through the real API.

**What to know:** Read it to see a whole workflow in code.

- **Annotations:** `@BeforeEach`
- **Helpers:** `Location`, `TenantLocation`, `createPlatformLocation`, `addServiceArea`, `createTenantLocation`, `customerBody`, `onboardCustomer`, `createConnection`, `connectionRequestBody`, `createMeterType`, `meterTypeBody`, `installMeter`, `installationBody`, `meterNo`, `createBpo`, `assignAreas`, `enterReading`, `generateBill`, `moveReadingsToPreviousMonth`

### 54. [TenantIsolationTest](../src/test/java/com/atharva/electricityservicemanagement/TenantIsolationTest.java)

**Why it exists:** Proves that two providers stay separate, also with 200 parallel requests.

**What to know:** Both have rows with the same IDs. If the schema were wrong, the test would find the other provider's data.

- **Annotations:** `@BeforeEach`, `@Test`
- **Tests:** for example `eachTenantSeesOnlyItsOwnData`, `theHeaderCannotMoveALoggedInUserToAnotherTenant`, `aUserOfOneTenantCannotLogInToAnother`

### 55. [BillingTest](../src/test/java/com/atharva/electricityservicemanagement/BillingTest.java)

**Why it exists:** Calculation, rounding, parallel requests, old bills, emails.

**What to know:** Read the test names first. They are a list of the billing rules.

- **Annotations:** `@BeforeEach`, `@Test`, `@ParameterizedTest`, `@CsvSource`
- **Tests:** for example `aBillIsCalculatedAndShownToTheCustomer`, `aBillNeedsARateAndAValidReading`, `aBillNeedsTheRequiredNumberOfPhotos`

### 56. [StartupTest](../src/test/java/com/atharva/electricityservicemanagement/StartupTest.java)

**Why it exists:** Starts the real application several times with a fresh, an outdated and a broken database.

**What to know:** Proves that a failed tenant migration stops the start and keeps the data.

- **Annotations:** `@Test`, `@test`
- **Tests:** for example `tenantSchemasAreUpdatedBeforeTheApplicationAcceptsRequests`

## Debugging examples

Start the application in IntelliJ in debug mode with the profile `local`, and send requests with Swagger. Open Swagger at
`http://localhost:8080/electrohub/v1/swagger-ui/index.html`, log in, and put the access token into "Authorize".

### 1. Watch how the schema is chosen

1. Breakpoints: `JwtFilter.identifyUserAndTenant`, `CustomMultiTenantConnectionProvider.setSearchPath`.
2. Log in as provider staff and call `GET /tenant/state/page/0`.
3. In the first breakpoint look at `tenantId`. In the second look at `schemaName` and the finished `searchPath`.
4. Press "Resume" until the request ends. The path is set back to `public`.

### 2. "I get 403 and do not know why"

1. No breakpoint in a controller or service is reached: the **role** is missing. Find the URL in `EndPoints` and its rule in `SecurityConfig`. No rule also means 403.
2. A service is reached: the **record** belongs to somebody else. Set a breakpoint in the constructor of `AuthorizationException` and look at the call stack.

### 3. "I get 401 but the login worked"

Breakpoint in the `catch` of `JwtFilter.identifyUserAndTenant`, look at `e`. `ExpiredJwtException`: older than 15 minutes. `UsernameNotFoundException`: user is not in this schema.
`AuthorizationException`: the provider is inactive. No exception: the user is disabled, or a refresh token was sent.

### 4. Follow a bill

1. Breakpoint in `BillingService.createBill`.
2. Bill a reading from 100 to 223 with rate 8.55 and fixed charge 50.
3. Step through: `amount` 1051.65, `tax` 189.30, `totalAmount` 1290.95.
4. Step out to `BillerHelper.generateMeterBill`. The bill is now in the database, before the email is sent.

### 5. "The list is empty, but the data exists"

| List | Check |
|---|---|
| Meters of a biller | `service_area` has the biller and area; area, city, district and state have the same names on both sides |
| Complaints of call centre staff | `bpo_area` has the person and area, and the call centre is active |
| Customers of a CRM agent | The agent added or invited the customer |
| Providers of Sales | An active row in `portfolio`, or the person onboarded the provider |

### 6. Look into the database

```sql
SELECT id, provider_name, schema_name, is_active FROM public.tenant;
SET search_path TO tenant_tata_power, public;   -- one of the names above
SELECT * FROM customer_meter;
SELECT version, description, success FROM flyway_schema_history ORDER BY installed_rank;
RESET search_path;
```

### 7. The application does not start

Read the **last** `Caused by` in the console.

| Message | Reason |
|---|---|
| `Could not resolve placeholder 'DB_URL'` | `.env` is missing, or the profile `local` is not active |
| `Connection refused` | PostgreSQL is not running |
| `specified key byte array is ... bits` | `JWT_SECRET` is shorter than 32 characters |
| `these tenant schemas could not be updated: [...]` | Data of this provider breaks a rule of a new migration. The error above it names the rule. See `PROJECT_STATUS.md`, section 9 |
| `Port 8080 was already in use` | Another copy is still running |

### 8. Run one test in the debugger

Open `BillingTest`, click the green arrow next to one test and choose "Debug". It uses its own temporary database, so nothing of yours can break.

## Exercises

1. Which class would you change so that call centre staff may see the bills of their areas only?
2. Why would `@Transactional` on `CrmService.addCustomer` be a mistake? Try it and run `CustomerTest`.
3. Remove `TenantContext.clear()` and run `TenantIsolationTest`. Which test fails, and why?
4. What happens to an old bill when the rate changes? Find the test that proves it.
5. Two billers press "Create bill" at the same moment. Follow both requests.

Undo your changes afterwards.
