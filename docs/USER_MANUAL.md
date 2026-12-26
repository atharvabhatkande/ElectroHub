# User Manual

How to work with the application, for every role. The pictures were taken in the real application with [demo data](DEMO_ACCOUNTS.md). To start it, see [QUICK_START.md](QUICK_START.md).

**Contents:** [General](#1-general) · [Administration](#2-administration) · [Provider administration](#3-provider-administration) · [CRM agent](#4-crm-agent) · [City head](#5-city-head) ·
[Technician](#6-technician) · [Biller](#7-biller) · [Customer](#8-customer) · [Complaints](#9-complaints-provider-staff) · [What does not exist](#10-what-does-not-exist)

## 1. General

### Log in

| Who | Page |
|---|---|
| Service company (administration, field work) and customers | `/login` |
| Staff of an electricity provider | `/tenant/login`, with the **Organisation ID** of the provider |

1. Enter **Email** and **Password**, for providers also the **Organisation ID**.
2. Click **Log in**. Your dashboard opens. The menu shows only the pages of your role.

![Platform login](screenshots/platform-login.jpg)
![Provider login](screenshots/provider-login.jpg)

*Common errors:* wrong password or disabled account (the message is the same); five failed attempts block the login for 15 minutes; a customer cannot use the provider login.

### Create an account

Nobody can register without an invitation.

1. Open the link from the invitation email. In the local version the email is printed in a log, see [QUICK_START.md](QUICK_START.md), section 9.
2. Enter the invited email, the **Invitation code**, your **Full name**, and the password twice (at least 6 characters). Provider staff also enter the **Organisation ID** ("Tenant Id" in the email).
3. Click **Create account**, then log in.

*Common errors:* the code is older than 50 minutes or was already used (ask for a new invitation); another email than the invited one.

### On every page

- **Dashboard:** numbers and charts of your own work. A click on a number opens the page behind it.
- **Your name, top right:** profile and **Log out**. On the profile page you can only change your name.
- **Moon or sun:** dark or light theme. **On a phone** the menu opens with the button at the top left.
- **Provider box:** field staff and customers choose the provider first. All lists below belong to it.

![Phone](screenshots/mobile-layout.jpg)
![Dark theme](screenshots/dark-theme.jpg)

## 2. Administration

Login page `/login`. Super admin and management have the same pages.

![Dashboard of management](screenshots/admin-dashboard.jpg)

### Staff

*Roles: super admin, management, state, district and city heads. Heads see only their own places.*

Menu **Staff**. Filter by role, state, district and city. **Details** shows name, email, role and locations.

![Staff](screenshots/platform-staff.jpg)

**Disable an account** (super admin and management only): **Disable** in the row, then **Disable account**. The person is logged out with the next click and cannot log in. **Enable** reverses it.
You cannot disable people of your own rank or above.

### Invite somebody

*Roles: super admin, management, sales, heads, CRM agent (customers only).*

1. Menu **Invitations** (or **Staff**), button **Invite somebody**.
2. Choose the **Role**. Only lower roles are offered. For a contact person of a provider also choose the **Provider**.
3. Enter the **Email** and click **Send invitation**.

The list shows all invitations that were not accepted yet, and which ones are expired.

*Common errors:* the person already has an account; the email could not be sent.

### Locations and their heads

The order is state, district, city, area. **Each head adds the next level:**

| Level | Added by | Button |
|---|---|---|
| State | Super admin, management | **Add state** |
| District | Head of this state | **Add district** |
| City | Head of this district | **Add city** |
| Area | Head of this city | **Add area** |

1. Menu **Locations**, choose the tab, click the button.
2. Enter the **Name**, for districts and cities also the parent, and the **Email of the ... head**. For an area enter **City**, **Name** and **Pincode**.
3. Click **Add**.

A registered head is assigned at once. Somebody new receives an invitation and becomes the head after the registration.

**Change head** in the row of a state, district or city: choose the new person. The old head loses access to this place at once.

![Locations](screenshots/locations.jpg)

*Common errors:* the name already exists in this place; a button is missing because another person is the head (the page explains it). Names cannot be changed later.

### Service areas

*Roles: super admin, management, heads.* They decide where technicians and billers may work.

1. Menu **Service areas**, button **Add service area**.
2. Choose **City**, **Area**, **Work** (Technician or Biller) and **Person**. Click **Add**.

The biller sees a new area after loading the page again. *Common error:* the person already works in this area. A service area cannot be ended.

### Providers

*Roles: super admin, management, sales. Sales sees only the own providers.*

1. Menu **Providers**, button **Add provider**.
2. Enter **Name of the provider** (letters, digits, spaces) and **Email of the contact person**. Click **Add provider**. This takes some seconds.

The contact person receives an invitation. If it is too old: **Invite contact** in the row.

![Providers](screenshots/providers.jpg)

- **Details:** also shows the **Organisation ID** that the staff need for the login.
- **Rename:** changes only the visible name.
- **Deactivate:** all staff of this provider are locked out until somebody clicks **Activate**.

### Portfolios

Which sales person looks after which provider. Super admin and management change them, sales only reads.

Menu **Portfolios**, **Assign sales person**, choose **Provider** and **Sales person**, click **Assign**. **Change** sets another person or the status "Inactive".

### Provider invoices

*Roles: super admin, management.* What the service company charges the providers. These are not electricity bills.

1. Menu **Provider invoices**, button **Create invoice**.
2. Choose the **Provider**, enter **Amount in rupees** and **Due date** (in the future). Click **Create invoice**.
3. **Change status** sets Pending, Due or Paid by hand. No money is moved.

The amount cannot be changed afterwards.

## 3. Provider administration

*Roles: point of contact (POC) and operational head.* Login page `/tenant/login`. Every page shows only the own provider.

![Provider dashboard](screenshots/provider-dashboard.jpg)

**First setup of a new provider, in this order:** locations, meter types, staff, call centres.

### Locations

Menu **Locations**, tabs **States**, **Districts**, **Cities**, **Areas**. Add them from top to bottom.

**Write all names exactly like the service company, also capital letters.** The system finds city heads, technicians and billers by these four names. With a different spelling they do not see the customers.
Names cannot be changed later.

### Meter types and rates

1. Menu **Meter types**, button **Add meter type**.
2. Enter **Name**, **Description**, **Rate (₹ per kWh)**, **Fixed charge per bill (₹)**, **Photos per reading** (0 means none) and **Seconds between two photos**. Click **Save**.

**Change** sets new values. They count for new bills only. Existing bills never change.

![Meter types](screenshots/meter-types.jpg)

### Staff and invitations

**Staff** and **Invitations** work like in the administration. The roles are operational head (only the POC can invite one), higher manager, manager and personnel.

### Call centres

One call centre for each state. **Without an assigned area, higher managers, managers and personnel see no complaints.**

1. Menu **Call centres**, button **Add call centre**: **Name** and **State**, then **Save**.
2. **Staff and areas** in the row, then **Choose areas** next to a person.
3. Tick the areas and click **Save areas**.

![Areas of the call centre staff](screenshots/call-centre-areas.jpg)

### Customers and bills

All five provider roles can read **Customers** and **Bills**. **Details** shows address, meters and connections. Only the service company changes customers and creates bills.

## 4. CRM agent

Login page `/login`. A CRM agent sees only customers that they invited or registered. The heads, sales and management have the customers page too.

### From a person to a meter request

1. **Compare providers:** choose up to three providers. Rates, fixed charges and areas appear next to each other. The page gives no recommendation.

   ![Compare providers](screenshots/compare-providers.jpg)

2. **Customers**, **Invite customer**: enter the email. The person must create the account before the next step.
3. Choose the provider, then **Register customer**: **Email of the account**, **Name**, **Mobile number**, state, district, city, area, **House and street**, **Landmark (optional)**.
4. The details of the customer open. Click **Request a meter**, choose the **Meter type** and check rate and fixed charge. Click **Request meter**.

The request is now visible to the city head. The same person can be a customer of several providers.

![Customers](screenshots/crm-customers.jpg)

**Change contact data** (in the details) changes name and mobile number. Email and address stay.

*Common errors:* nobody has this email yet (invite the person first); already a customer of this provider; the provider has no meter types or areas.

## 5. City head

Login page `/login`, menu **Installations**. Choose the provider.

- **Requests:** customers of your city who wait for a meter, or already have one (filter).
- **Assigned by me:** all jobs you gave to technicians, also finished ones.

**Send a technician:** **Send technician** in the row, choose the **Technician**, click **Send technician**. Only active technicians with this service area are offered.

**Change technician** sends somebody else, as long as the meter is not installed. The first technician no longer sees the job.

![Send a technician](screenshots/assign-technician.jpg)

*Common errors:* no technician is offered (add a service area first); a warning names areas of the provider that are missing in your list (different spelling).

City heads also use **Locations** (add areas), **Service areas**, **Staff**, **Customers** and **Invitations** (technicians, billers, CRM agents, customers).

## 6. Technician

Login page `/login`. Works well on a phone.

### Install a meter

1. Menu **Installations**, choose the provider. The list shows name, address and meter type.
2. Click **Install** and enter the **Initial reading (kWh)**: the number on the meter now. A used meter does not start at 0. **You cannot change it later.**
3. Click **Finish installation**. The system creates the meter number.

![Install a meter](screenshots/meter-installation.jpg)

### Fix a problem

1. Menu **Complaints**, choose the provider. The mobile number of the customer is a link.
2. **Start** when you begin (optional).
3. **Fixed**, describe the work in **What did you do?**, click **Report as fixed**.

The call centre then asks the customer and closes the complaint. You cannot close it.

![Complaints of a technician](screenshots/technician-complaints.jpg)

## 7. Biller

Login page `/login`. You see only meters in your service areas.

![Meters](screenshots/biller-meters.jpg)

### Enter a reading

1. Menu **Meters and readings**. Choose the provider and the area, then **Open** a meter.
2. Click **Enter reading** and type the complete **Number on the meter (kWh)**.
3. Optional: **Use my location**, or type **Latitude** and **Longitude**. Fill in both or none.
4. Click **Save reading**.

One reading per meter and calendar month, always with the date of today.

![Reading](screenshots/reading-form.jpg)

**Correct reading** changes a typing mistake, as long as no bill exists for it.

*Common errors:* the number is below the previous reading; it is not a whole number; only one coordinate.

### Add photos

1. Click **Take or choose a photo of the meter**. JPEG or PNG, at most 5 MB. On a phone the camera opens.
2. Check the preview and click **Upload**.
3. If the meter type needs more photos, the button counts down the seconds until the next one.

![Photo](screenshots/photo-upload.jpg)

Photos are private. Only billers of this area can see them.

### Create and send a bill

1. Click **Create bill** and confirm. The button works as soon as all photos are saved.
2. The bill opens. It was also sent to the customer by email. If the email failed, the page says so, and the bill is still valid.
3. **Send again** repeats the email. **Print** prints the bill or saves it as PDF with the browser.

![Bill](screenshots/bill-details.jpg)

| Line | In this example |
|---|---|
| Units used | 2005 - 1881 = 124 kWh |
| Energy charge | 124 x 8.25 = 1023.00 |
| Tax, 18% of the energy charge | 184.14 |
| Fixed charge | 60.00 |
| **Total** | **1267.14** |

**A bill cannot be changed or deleted.** Menu **Bills** lists all bills of your areas, with filters for meter, month and status.

*Common errors:* the meter type has no rate (the provider must set it); this month already has a bill.

## 8. Customer

Login page `/login`, after the registration with the invitation.

![Dashboard of a customer](screenshots/customer-dashboard.jpg)

- **My meters:** installed meters and your data at the provider. For corrections contact the service company.
- **My bills:** filter by meter, month and status. **Details** shows how the total was calculated. **Print** also works for a PDF.

![My meters](screenshots/customer-meters.jpg)
![My bills](screenshots/customer-bills.jpg)

The status of all bills is "Pending", because the application has no payments.

### Report a problem

1. Menu **My complaints**, button **Report a problem**. You need an installed meter.
2. Choose the **Meter**, describe the problem and click **Send complaint**.
3. **Details** shows the status, the technician and at the end the closing note.

![Report a problem](screenshots/complaint-registration.jpg)

## 9. Complaints (provider staff)

Login page `/tenant/login`, menu **Complaints**. POC and operational head see all, the others only their areas. Filter by **Status** and **Level**.

![Complaints of the provider](screenshots/provider-complaints.jpg)

| Status | Meaning | Next step |
|---|---|---|
| Pending | New | **Send technician**, or **Escalate** |
| Assigned | A technician was sent | The technician works. **Change technician** sends somebody else |
| In progress | The technician has started | The same |
| Fixed | The technician reports success | Ask the customer. **Resolve**, or send somebody again, or **Escalate** |
| Escalated | The next level must act | That level sends a technician |
| Resolved | Closed | Nothing. It cannot be opened again |

1. **Open** a complaint. The page shows the problem, the customer, and under "Technicians sent" who came and what they did.
2. **Send technician**: only people who work in this area are offered.
3. After "Fixed", call the customer. **Resolve** needs a **Closing note**, which the customer can read.

**Escalate** hands the complaint from personnel to manager, and from manager to higher manager. After that the lower level can only read it.

![Closed complaint](screenshots/resolved-complaint.jpg)

*Common errors:* an empty list with "No areas are assigned to you yet" (section 3, call centres); a button is missing because a higher level must act now.

## 10. What does not exist

These functions are not part of the project. No button for them is missing by mistake:

- Payments, and a bill status other than "Pending"
- Forgotten or changed passwords, changing an email address or a role
- Correcting or cancelling a bill; replacing or resetting a meter; correcting an initial reading
- Price levels (slabs), official tariffs, own PDF files
- Deleting or renaming locations and meter types, ending a service area, cancelling an invitation or a meter request
- Notifications, maps, telephony, other languages
