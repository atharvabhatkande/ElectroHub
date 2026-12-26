# Manual Test Checklist

Test the application yourself, step by step. It takes about two hours, or do one section at a time.

**Before you start:** a freshly filled demo ([QUICK_START.md](QUICK_START.md)). Accounts and the password are in [DEMO_ACCOUNTS.md](DEMO_ACCOUNTS.md); below only the part before `@electrohub.com` is written.
Follow the order inside a section, because later tests use earlier results. Some tests change data. To repeat them, delete the demo and create it again.
**+** is a normal case, **-** must be refused. Tick the box when the result is correct.

Tip: use a normal and a private browser window to be logged in as two people.

## A. Start, stop, data

| ID | Role | Precondition | Steps | Expected result | OK |
|---|---|---|---|---|---|
| A1 + | - | Setup is done | Run `start.ps1` | "The application is running" with the addresses | ☐ |
| A2 - | - | A1 | Run `start.ps1` again | "already running", nothing changes | ☐ |
| A3 + | - | Demo is filled | Run `seed-demo.ps1` again | "The demo data already exists. Nothing was changed." | ☐ |
| A4 - | - | A1 | Run `reset-demo.ps1` | Refused, because the application is running | ☐ |
| A5 + | Management: `deeppatil` | Logged in | `stop.ps1`, `start.ps1`, reload the page | Still logged in, all data is there | ☐ |
| A6 - | Management: `deeppatil` | Logged in | `stop.ps1`, then click a menu entry | An error message, no white page. After `start.ps1` the page works again | ☐ |

## B. Login and session

| ID | Role | Precondition | Steps | Expected result | OK |
|---|---|---|---|---|---|
| B1 + | Management: `deeppatil` | - | Log in at `/login` | Dashboard "Welcome, Deep Patil" | ☐ |
| B2 + | POC: `atharvabhatkande.sunrise` | Organisation ID of Sunrise | Log in at `/tenant/login` | Provider dashboard of Sunrise Power | ☐ |
| B3 - | Customer: `abidkasu.customer` | - | Log in with a wrong password | Message, no login | ☐ |
| B4 - | POC: `swapnilpatil.coastal` | - | Provider login with the ID of **Sunrise** | Refused | ☐ |
| B5 - | Management: `deeppatil` | - | Use this account at `/tenant/login` | Refused | ☐ |
| B6 - | Customer: `abidkasu.customer` | - | Enter a wrong password six times | "Too many login attempts" | ☐ |
| B7 + | Sales: `abidkasu` | Logged in | Reload the page | Still logged in | ☐ |
| B8 + | Sales: `abidkasu` | Logged in | Log out, then press "Back" in the browser | Login page, no data visible | ☐ |

## C. Invitations and staff

| ID | Role | Precondition | Steps | Expected result | OK |
|---|---|---|---|---|---|
| C1 + | Management: `deeppatil` | - | Invite `test.crm@electrohub.com` as CRM agent. Take the code from the log, register, log in | The new person sees the CRM menu | ☐ |
| C2 - | - | C1 | Register again with the same code | Refused | ☐ |
| C3 - | CRM agent: `abidkasu.crm` | - | Open "Invite customer" | No other role than customer is possible | ☐ |
| C4 + | Management: `deeppatil` | C1, person logged in in a second window | Staff, "Disable" at this person. Click something in the second window | The second window goes to the login; a new login is refused | ☐ |
| C5 + | Management: `deeppatil` | C4 | "Enable" | Login works again | ☐ |
| C6 - | City head: `siddhijaiswal` | - | Open "Staff" | Only people of Pune, no "Disable" button | ☐ |

## D. Permissions

| ID | Role | Precondition | Steps | Expected result | OK |
|---|---|---|---|---|---|
| D1 - | Technician: `prajwalgawade` | - | Type `/staff` into the address | "Access denied" | ☐ |
| D2 - | Customer: `swapnilpatil` | - | Type `/invoices` | "Access denied" | ☐ |
| D3 - | Personnel: `siddhijaiswal.sunrise` | - | Type `/provider/meter-types` | "Access denied" | ☐ |
| D4 - | Sales: `abidkasu` | - | Open "Providers" | Only Sunrise Power | ☐ |
| D5 + | One account per role | - | Compare the menu with [FRONTEND_PAGES.md](FRONTEND_PAGES.md), section 5 | Equal, and every page opens | ☐ |

## E. Locations

| ID | Role | Precondition | Steps | Expected result | OK |
|---|---|---|---|---|---|
| E1 + | Management: `deeppatil` | - | Locations, "Add state": Kerala, head `test.state@electrohub.com` | Kerala is in the list | ☐ |
| E2 - | Management: `deeppatil` | E1 | Add Kerala again | Message, no second Kerala | ☐ |
| E3 + | `test.state` | E1, registered with the code | "Add district": Ernakulam with a new head | In the list. Only Kerala can be chosen | ☐ |
| E4 + | City head: `siddhijaiswal` | - | "Add area": Aundh, pincode 411007 | In the list | ☐ |
| E5 + | City head: `siddhijaiswal` | E4 | "Add service area": Aundh, Technician, Deep Patil | In the list | ☐ |
| E6 - | City head: `siddhijaiswal` | E5 | The same again | "already works in this area" | ☐ |
| E7 - | City head: `abidkasu.goa` | E4 | Look for Aundh in "Locations" | Not visible | ☐ |

## F. New provider

| ID | Role | Precondition | Steps | Expected result | OK |
|---|---|---|---|---|---|
| F1 + | Sales: `abidkasu` | - | "Add provider": Delta Energy, contact `test.poc@electrohub.com` | In the list after some seconds | ☐ |
| F2 - | Sales: `abidkasu` | F1 | Add Delta Energy again | Refused | ☐ |
| F3 + | `test.poc` | F1, code and Tenant Id from the log | Register, log in at `/tenant/login` | Empty dashboard of Delta Energy, no data of other providers | ☐ |
| F4 + | `test.poc` | F3 | Add Maharashtra, Pune, Pune City, Kothrud (411038) and the meter type "Home", 8.00, 50, 0 photos | All in the lists | ☐ |
| F5 - | `test.poc` | F4 | Meter type with the rate `-1` | Message at the field | ☐ |
| F6 + | Management: `deeppatil` | F1 | "Deactivate" Delta Energy; `test.poc` clicks something; "Activate" again | Locked out, then login works again | ☐ |
| F7 + | Management: `deeppatil` | F1 | Create an invoice of 1000.50, then "Change status" to Paid | In the list with ₹1,000.50 and "Paid" | ☐ |

## G. Customer and installation

| ID | Role | Precondition | Steps | Expected result | OK |
|---|---|---|---|---|---|
| G1 - | CRM agent: `abidkasu.crm` | - | Sunrise, "Register customer" with `nobody@electrohub.com` | Message: invite the customer first | ☐ |
| G2 + | CRM agent: `abidkasu.crm` | - | "Invite customer" `test.customer@electrohub.com`, register the account, then "Register customer" in Kothrud | Details of the customer open | ☐ |
| G3 + | CRM agent: `abidkasu.crm` | G2 | "Request a meter": Household | Connection "Pending" | ☐ |
| G4 - | CRM agent: `atharvaghongade.crm` | G2 | Look for this customer | Not found | ☐ |
| G5 + | City head: `siddhijaiswal` | G3 | Installations, Sunrise, "Send technician": Prajwal Gawade. Then "Change technician": Deep Patil | Deep Patil is shown | ☐ |
| G6 - | Technician: `prajwalgawade` | G5 | Open "Installations" | This customer is not there | ☐ |
| G7 - | Technician: `deeppatil.technician` | G5 | "Install" with an empty field, then with `-3` | Message at the field | ☐ |
| G8 + | Technician: `deeppatil.technician` | G5 | "Install" with `120` | The job is finished | ☐ |
| G9 + | `test.customer` | G8 | "My meters" | One meter, initial reading 120 kWh | ☐ |

## H. Readings, photos, bills

Meter of Swapnil Patil, Sunrise Power, Kothrud. The previous reading is 1,881 kWh.

| ID | Role | Precondition | Steps | Expected result | OK |
|---|---|---|---|---|---|
| H1 - | Biller: `atharvabhatkande.biller` | Fresh demo | "Enter reading" `1800` | "Cannot be lower than the previous reading, 1881" | ☐ |
| H2 - | Biller: `atharvabhatkande.biller` | - | `2050`, only a latitude | Message about the second coordinate | ☐ |
| H3 + | Biller: `atharvabhatkande.biller` | - | `2050`, no location, "Save reading" | "Reading of ..." with "Not billed" | ☐ |
| H4 + | Biller: `atharvabhatkande.biller` | H3 | "Correct reading" to `2005` | 2,005 kWh | ☐ |
| H5 - | Biller: `atharvabhatkande.biller` | H4 | Look at "Create bill" | Disabled, 2 photos are missing | ☐ |
| H6 - | Biller: `atharvabhatkande.biller` | - | Rename a text file to `test.jpg` and upload it | Refused | ☐ |
| H7 + | Biller: `atharvabhatkande.biller` | - | Upload two real JPEG or PNG photos | The second one must wait 5 seconds. Both are visible | ☐ |
| H8 + | Biller: `atharvabhatkande.biller` | H7 | "Create bill", double click on the confirmation | One bill: 124 kWh, 1,023.00 + 184.14 tax + 60.00 = **₹1,267.14** | ☐ |
| H9 - | Biller: `atharvabhatkande.biller` | H8 | Open the meter again | No second reading and no second bill possible this month | ☐ |
| H10 + | Customer: `swapnilpatil` | H8 | "My bills", Sunrise | The same bill with the same amounts | ☐ |
| H11 + | Biller: `atharvabhatkande.biller` | - | Bill of Siddhi Jaiswal (reading and photos exist) | 149 kWh, 1,229.25 + 221.27 + 60.00 = **₹1,510.52** | ☐ |
| H12 + | POC: `atharvabhatkande.sunrise` | H8 | Change the rate of "Household" to 10, open the bill of H8 | The bill still shows 8.25 and ₹1,267.14 | ☐ |
| H13 + | Biller: `atharvabhatkande.biller` | H8 | "Send again" and confirm | The bill is printed again in `backend.log` | ☐ |
| H14 - | Biller: `siddhijaiswal.goa` | - | Look for this meter | Kothrud is not offered | ☐ |

## I. Complaints

| ID | Role | Precondition | Steps | Expected result | OK |
|---|---|---|---|---|---|
| I1 + | Customer: `swapnilpatil` | - | "Report a problem", Sunrise | Status "Pending" | ☐ |
| I2 - | Personnel: `prajwalgawade.sunrise` | I1 | Open "Complaints" | Not visible (works for Goa) | ☐ |
| I3 + | Personnel: `siddhijaiswal.sunrise` | I1 | Open it, "Send technician": Prajwal Gawade | "Assigned" | ☐ |
| I4 + | Technician: `prajwalgawade` | I3 | "Start", then "Fixed" with a note | "Fixed", no button to close | ☐ |
| I5 + | Personnel: `siddhijaiswal.sunrise` | I4 | "Escalate" | "Escalated"; this person can now only read | ☐ |
| I6 + | Manager: `atharvaghongade.sunrise` | I5 | "Send technician" again; `prajwalgawade` reports "Fixed"; "Resolve" with a closing note | "Resolved", two entries in the history | ☐ |
| I7 + | Customer: `swapnilpatil` | I6 | Open the complaint | "Resolved" with the closing note | ☐ |

## J. Tenant isolation

| ID | Role | Precondition | Steps | Expected result | OK |
|---|---|---|---|---|---|
| J1 - | POC: `atharvabhatkande.sunrise` | - | Compare Customers and Bills with `swapnilpatil.coastal` | No common data. Swapnil Patil is at both, but with different meters | ☐ |
| J2 - | Personnel: `abidkasu.coastal` | - | Open `/provider/complaints?complaint=6` | Not found or access denied, never a complaint of Sunrise | ☐ |
| J3 + | Customer: `swapnilpatil` | - | Change the provider in "My bills" | Other bills, other meter | ☐ |

## K. Dashboards and layout

| ID | Role | Precondition | Steps | Expected result | OK |
|---|---|---|---|---|---|
| K1 + | Management: `deeppatil` | - | Compare the numbers of the dashboard with the lists | Equal | ☐ |
| K2 + | Customer: `swapnilpatil` | - | Compare the charts with "My bills" | The same units and amounts | ☐ |
| K3 + | Biller: `atharvabhatkande.biller` | H11 done | Look at the dashboard, area Kothrud | One bill more in this month | ☐ |
| K4 + | Any | - | Browser tools (F12), width 390 | Menu as a drawer, no sideways scrolling of the page (tables scroll inside) | ☐ |
| K5 + | Any | - | Dark theme, open some pages, reload | Readable, and it stays dark | ☐ |
| K6 + | Any | - | Use only the Tab and Enter keys on the login page and in one dialog | The focus is visible, Escape closes the dialog | ☐ |

What was already tested, and how: [PROJECT_STATUS.md](PROJECT_STATUS.md), section 9.
