# Documentation

| Document | Content |
|---|---|
| [Project README](../README.md) | Overview, architecture, setup |
| [QUICK_START.md](QUICK_START.md) | Install, start and stop on Windows, own database, troubleshooting |
| [DEMO_ACCOUNTS.md](DEMO_ACCOUNTS.md) | Invented accounts and data of the local demo |
| [USER_MANUAL.md](USER_MANUAL.md) | What to click, for every role, with pictures |
| [MANUAL_TEST_CHECKLIST.md](MANUAL_TEST_CHECKLIST.md) | Test cases for checking everything by hand |
| [PROJECT_EXPLANATION.md](PROJECT_EXPLANATION.md) | How the backend works: multi-tenancy, security, workflows, billing |
| [BACKEND_CODE_WALKTHROUGH.md](BACKEND_CODE_WALKTHROUGH.md) | The backend classes one after the other |
| [FRONTEND_EXPLANATION.md](FRONTEND_EXPLANATION.md) | How the React application works |
| [FRONTEND_PAGES.md](FRONTEND_PAGES.md) | All pages with roles and endpoints |
| [FRONTEND_API_CONTRACT.md](FRONTEND_API_CONTRACT.md) | All endpoints, types and errors |
| [PROJECT_STATUS.md](PROJECT_STATUS.md) | Rights of the roles, limits, test results, update of an existing database |

## Diagrams

Current diagrams are in the [README](../README.md). These two pictures are the **first design** of the database. The tables in the
[migrations](../src/main/resources/db/migration) are different today, for example money is `NUMERIC`, and rates belong to the meter type.

| Service company (`public`) | One provider (`tenant_...`) |
|---|---|
| ![First design of the public schema](diagrams/initial-master-schema.webp) | ![First design of a tenant schema](diagrams/initial-tenant-schema.webp) |
