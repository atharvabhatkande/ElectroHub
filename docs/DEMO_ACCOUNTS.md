# Demo Accounts

**For local demonstration only.** These accounts exist only in the demo database that [setup.ps1](../scripts/setup.ps1) and [seed-demo.ps1](../scripts/seed-demo.ps1) create on your computer.
All people, addresses and phone numbers are invented. The password is public: never use it anywhere else.

| | |
|---|---|
| Password of **all** demo accounts | `DemoOnly-2026` |
| Service company and customers | `http://localhost:5173/login` |
| Staff of an electricity provider | `http://localhost:5173/tenant/login`, also needs the **Organisation ID** |

No demo yet? Follow [QUICK_START.md](QUICK_START.md).

## The Organisation ID

It is a long random number, new for every demo database. To find it:

1. Log in at `/login` as `management@example.com`.
2. Open **Providers** and click **Details** at "Sunrise Power" or "Coastal Grid".
3. Copy the **Organisation ID**, log out and paste it into the provider login.

The browser remembers the last one. Change it when you change the provider. With the ID of the wrong provider the login is refused: this is correct, and a good thing to show.

## Service company

| Role | Email | Name | Place | Main work |
|---|---|---|---|---|
| Super admin | `super.admin@example.com` | Nandini Bose | Everywhere | Everything that management can do |
| Management | `management@example.com` | Vikram Rao | Everywhere | Staff, locations, providers, portfolios, invoices |
| Sales | `sales@example.com` | Pooja Mehta | Sunrise Power | Add and look after providers |
| Sales | `sales2@example.com` | Imran Shaikh | Coastal Grid | The same |
| State head | `state.head@example.com` | Sunita Deshmukh | Maharashtra | Districts of the state |
| State head | `state.head.goa@example.com` | Anton Dias | Goa | |
| District head | `district.head@example.com` | Rahul Joshi | Pune | Cities of the district |
| District head | `district.head.goa@example.com` | Priya Naik | North Goa | |
| City head | `city.head@example.com` | Meera Patil | Pune City | Areas, field staff, sending technicians |
| City head | `city.head.goa@example.com` | Sameer Kamat | Panaji | |
| CRM agent | `crm@example.com` | Omkar Salvi | Customers in Pune | Invite and register customers, request meters |
| CRM agent | `crm2@example.com` | Julia Costa | Customers in Panaji | |
| Technician | `technician@example.com` | Arjun Pawar | Kothrud, Baner | Install meters, fix problems |
| Technician | `technician2@example.com` | Neha Shinde | Kothrud, Baner | No work yet, good for "Change technician" |
| Technician | `technician.goa@example.com` | Ravi Gaonkar | Altinho, Miramar | |
| Biller | `biller@example.com` | Kiran More | Kothrud, Baner | Readings, photos, bills |
| Biller | `biller.goa@example.com` | Lena Fernandes | Altinho, Miramar | |

## Customers

| Email | Name | Provider and area | What it shows |
|---|---|---|---|
| `customer@example.com` | Aarav Sharma | Sunrise, Kothrud **and** Coastal, Altinho | Two providers. The Sunrise meter has no reading this month: use it for the demonstration |
| `customer2@example.com` | Isha Kapoor | Sunrise, Kothrud | Reading and photos are ready, only the bill is missing |
| `customer3@example.com` | Rohan Gokhale | Sunrise, Baner | A shop with higher rates |
| `customer4@example.com` | Sana Mirza | Sunrise, Baner | Waits for the technician |
| `customer5@example.com` | Dev Malhotra | Sunrise, Kothrud | Waits for the city head |
| `customer6@example.com` | Maria Souza | Coastal, Altinho | Escalated complaint |
| `customer7@example.com` | Nikhil Parab | Coastal, Miramar | The reading still needs a photo |
| `customer8@example.com` | Tara Bandekar | Coastal, Miramar and Sunrise, Altinho | New meter without a reading, and an open request |

## Provider staff

| Role | Sunrise Power | Coastal Grid | Sees complaints of |
|---|---|---|---|
| Point of contact (POC) | `poc.sunrise@example.com`, Leela Iyer | `poc.coastal@example.com`, Carlos Menezes | All areas |
| Operational head | `operational.head.sunrise@example.com`, Manoj Kulkarni | `operational.head.coastal@example.com`, Divya Prabhu | All areas |
| Higher manager | `higher.manager.sunrise@example.com`, Farah Khan | `higher.manager.coastal@example.com`, Nitin Sawant | All four areas |
| Manager | `manager.sunrise@example.com`, Deepak Verma | `manager.coastal@example.com`, Rhea Lobo | All four areas |
| Personnel | `personnel.sunrise@example.com`, Asmita Jadhav | `personnel.coastal@example.com`, Ganesh Bhat | Kothrud, Baner |
| Personnel | `personnel2.sunrise@example.com`, Joel Pinto | `personnel2.coastal@example.com`, Tina Rodrigues | Altinho, Miramar |

POC and operational head also manage staff, locations, meter types and call centres. What each role may do: [PROJECT_STATUS.md](PROJECT_STATUS.md), section 5.

## The data

| | Sunrise Power | Coastal Grid |
|---|---|---|
| Home meter | Household, ₹8.25 per kWh (₹7.50 in the first three months), ₹60 fixed, 2 photos | Home Basic, ₹7.35 (before ₹6.90), ₹85 fixed, 1 photo |
| Business meter | Commercial, ₹11.20, ₹180 fixed, 2 photos | Business, ₹10.40, ₹210 fixed, 1 photo |
| Call centres | One for Maharashtra, one for Goa | The same |

These are invented rates, not official tariffs. There are bills of the last six months, complaints in every status, five provider invoices, two portfolios and two open invitations
(`future.customer@example.com` and `future.manager.sunrise@example.com`). The numbers are the same after every reset. Dates, IDs and meter numbers are new.

To start again from the beginning, see "Delete the demo" in [QUICK_START.md](QUICK_START.md).
