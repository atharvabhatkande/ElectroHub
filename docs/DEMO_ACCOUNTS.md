# Demo Accounts

**For local demonstration only.** These accounts exist only in the demo database that [setup.ps1](../scripts/setup.ps1) and [seed-demo.ps1](../scripts/seed-demo.ps1) create on your computer.
The accounts, addresses and phone numbers are sample data, and no email is sent to these addresses.
Seven names are used for all roles. The part after the dot shows which account it is: `deeppatil@` is management, `deeppatil.technician@` is a technician, `deeppatil.sunrise@` works for Sunrise Power. The password is public: never use it anywhere else.

| | |
|---|---|
| Password of **all** demo accounts | `DemoOnly-2026` |
| Service company and customers | `http://localhost:5173/login` |
| Staff of an electricity provider | `http://localhost:5173/tenant/login`, also needs the **Organisation ID** |

No demo yet? Follow [QUICK_START.md](QUICK_START.md).

## The Organisation ID

It is a long random number, new for every demo database. To find it:

1. Log in at `/login` as `deeppatil@electrohub.com`.
2. Open **Providers** and click **Details** at "Sunrise Power" or "Coastal Grid".
3. Copy the **Organisation ID**, log out and paste it into the provider login.

The browser remembers the last one. Change it when you change the provider. With the ID of the wrong provider the login is refused: this is correct, and a good thing to show.

## Service company

| Role | Email | Name | Place | Main work |
|---|---|---|---|---|
| Super admin | `atharvabhatkande@electrohub.com` | Atharva Bhatkande | Everywhere | Everything that management can do |
| Management | `deeppatil@electrohub.com` | Deep Patil | Everywhere | Staff, locations, providers, portfolios, invoices |
| Sales | `abidkasu@electrohub.com` | Abid Kasu | Sunrise Power | Add and look after providers |
| Sales | `prajwalgawade.sales@electrohub.com` | Prajwal Gawade | Coastal Grid | The same |
| State head | `atharvaghongade@electrohub.com` | Atharva Ghongade | Maharashtra | Districts of the state |
| State head | `atharvaghongade.goa@electrohub.com` | Atharva Ghongade | Goa | |
| District head | `swapnilpatil.district@electrohub.com` | Swapnil Patil | Pune | Cities of the district |
| District head | `deeppatil.goa@electrohub.com` | Deep Patil | North Goa | |
| City head | `siddhijaiswal@electrohub.com` | Siddhi Jaiswal | Pune City | Areas, field staff, sending technicians |
| City head | `abidkasu.goa@electrohub.com` | Abid Kasu | Panaji | |
| CRM agent | `abidkasu.crm@electrohub.com` | Abid Kasu | Customers in Pune | Invite and register customers, request meters |
| CRM agent | `atharvaghongade.crm@electrohub.com` | Atharva Ghongade | Customers in Panaji | |
| Technician | `prajwalgawade@electrohub.com` | Prajwal Gawade | Kothrud, Baner | Install meters, fix problems |
| Technician | `deeppatil.technician@electrohub.com` | Deep Patil | Kothrud, Baner | No work yet, good for "Change technician" |
| Technician | `swapnilpatil.goa@electrohub.com` | Swapnil Patil | Altinho, Miramar | |
| Biller | `atharvabhatkande.biller@electrohub.com` | Atharva Bhatkande | Kothrud, Baner | Readings, photos, bills |
| Biller | `siddhijaiswal.goa@electrohub.com` | Siddhi Jaiswal | Altinho, Miramar | |

## Customers

| Email | Name | Provider and area | What it shows |
|---|---|---|---|
| `swapnilpatil@electrohub.com` | Swapnil Patil | Sunrise, Kothrud **and** Coastal, Altinho | Two providers. The Sunrise meter has no reading this month: use it for the demonstration |
| `siddhijaiswal.customer@electrohub.com` | Siddhi Jaiswal | Sunrise, Kothrud | Reading and photos are ready, only the bill is missing |
| `abidkasu.customer@electrohub.com` | Abid Kasu | Sunrise, Baner | A shop with higher rates |
| `atharvaghongade.customer@electrohub.com` | Atharva Ghongade | Sunrise, Baner | Waits for the technician |
| `atharvabhatkande.customer@electrohub.com` | Atharva Bhatkande | Sunrise, Kothrud | Waits for the city head |
| `prajwalgawade.customer@electrohub.com` | Prajwal Gawade | Coastal, Altinho | Escalated complaint |
| `siddhijaiswal.business@electrohub.com` | Siddhi Jaiswal | Coastal, Miramar | The reading still needs a photo |
| `deeppatil.customer@electrohub.com` | Deep Patil | Coastal, Miramar and Sunrise, Altinho | New meter without a reading, and an open request |

## Provider staff

| Role | Sunrise Power | Coastal Grid | Sees complaints of |
|---|---|---|---|
| Point of contact (POC) | `atharvabhatkande.sunrise@electrohub.com`, Atharva Bhatkande | `swapnilpatil.coastal@electrohub.com`, Swapnil Patil | All areas |
| Operational head | `deeppatil.sunrise@electrohub.com`, Deep Patil | `siddhijaiswal.coastal@electrohub.com`, Siddhi Jaiswal | All areas |
| Higher manager | `abidkasu.sunrise@electrohub.com`, Abid Kasu | `atharvaghongade.coastal@electrohub.com`, Atharva Ghongade | All four areas |
| Manager | `atharvaghongade.sunrise@electrohub.com`, Atharva Ghongade | `prajwalgawade.coastal@electrohub.com`, Prajwal Gawade | All four areas |
| Personnel | `siddhijaiswal.sunrise@electrohub.com`, Siddhi Jaiswal | `abidkasu.coastal@electrohub.com`, Abid Kasu | Kothrud, Baner |
| Personnel | `prajwalgawade.sunrise@electrohub.com`, Prajwal Gawade | `deeppatil.coastal@electrohub.com`, Deep Patil | Altinho, Miramar |

POC and operational head also manage staff, locations, meter types and call centres. What each role may do: [PROJECT_STATUS.md](PROJECT_STATUS.md), section 5.

## The data

| | Sunrise Power | Coastal Grid |
|---|---|---|
| Home meter | Household, ₹8.25 per kWh (₹7.50 in the first three months), ₹60 fixed, 2 photos | Home Basic, ₹7.35 (before ₹6.90), ₹85 fixed, 1 photo |
| Business meter | Commercial, ₹11.20, ₹180 fixed, 2 photos | Business, ₹10.40, ₹210 fixed, 1 photo |
| Call centres | One for Maharashtra, one for Goa | The same |

These are invented rates, not official tariffs. There are bills of the last six months, complaints in every status, five provider invoices, two portfolios and two open invitations
(`future.customer@electrohub.com` and `future.manager.sunrise@electrohub.com`). The numbers are the same after every reset. Dates, IDs and meter numbers are new.

To start again from the beginning, see "Delete the demo" in [QUICK_START.md](QUICK_START.md).
