// Creates the demo data. Started by seed-demo.ps1, which checks that only the demo database is used.
// Everything is created through the normal API, so all rules of the application apply. SQL is used for one thing only:
// the API always uses the date of today, so finished months are moved into the past afterwards.
import { execFileSync } from "node:child_process"
import { readFileSync } from "node:fs"
import { resolve } from "node:path"
import { createMeterPhoto } from "./meter-photo.mjs"

const API = "http://127.0.0.1:8080/electrohub/v1"
const { DEMO_LOG, DEMO_PSQL, DEMO_DATA_FOLDER, DEMO_PASSWORD: PASSWORD, DEMO_ADMIN: ADMIN } = process.env
const MONTHS = 6 // months with finished bills, before the current month
const NEW_PRICE_AFTER = 3 // after so many months the household price rises

// ---------- helpers

async function call(method, path, { token, provider, body, form } = {}) {
  const headers = { ...(token && { Authorization: `Bearer ${token}` }), ...(provider && { "X-TENANT-NAME": provider }), ...(body && { "Content-Type": "application/json" }) }
  const response = await fetch(API + path, { method, headers, body: form ?? (body && JSON.stringify(body)) })
  const answer = await response.json()
  if (!response.ok) throw new Error(`${method} ${path}: ${response.status} ${JSON.stringify(answer.errorResponseList ?? answer).slice(0, 300)}`)
  return answer.data
}

function sql(query) {
  return execFileSync(DEMO_PSQL, ["-w", "-X", "-At", "-v", "ON_ERROR_STOP=1", "-c", query], { encoding: "utf8" }).trim()
}

const tokens = new Map()
/** Logs in only once per person. "provider" is the ID of the organisation, for provider staff. */
async function as(email, provider) {
  const key = email + provider
  if (!tokens.has(key)) {
    const data = await call("POST", `/${provider ? "tenant" : "platform"}/auth/login`, { provider, body: { username: email, password: PASSWORD } })
    tokens.set(key, data.accessToken)
  }
  return tokens.get(key)
}

/** The backend prints emails into its log instead of sending them. The invitation code is read there and never shown. */
async function register(email, fullName) {
  let mail
  for (let attempt = 0; !mail && attempt < 50; attempt++) {
    mail = readFileSync(DEMO_LOG, "utf8").split("Email sending is disabled.").findLast((text) => text.startsWith(` To: ${email}, Subject: Invitation Link`))
    if (!mail) await new Promise((done) => setTimeout(done, 100))
  }
  if (!mail) throw new Error(`No invitation for ${email} was found in the backend log`)
  const code = mail.match(/Invitation Code: (\S+)/)[1]
  const provider = mail.match(/Tenant Id: (\S+)/)?.[1]
  const path = !provider ? "/platform/auth/register" : mail.includes("/register/poc") ? "/tenant/auth/register/poc" : "/tenant/auth/register"
  await call("POST", path, { provider, body: { username: email, password: PASSWORD, code, fullName } })
  return provider
}

const idOf = (list, test) => list.find(test) ?? (() => { throw new Error("A record is missing: " + test) })()

// ---------- people and places

const PLACES = [
  {
    state: "Maharashtra", district: "Pune", city: "Pune City", areas: [["Kothrud", "411038", 18.5074, 73.8077], ["Baner", "411045", 18.559, 73.7868]],
    heads: [["atharvaghongade@electrohub.com", "Atharva Ghongade"], ["swapnilpatil.district@electrohub.com", "Swapnil Patil"], ["siddhijaiswal@electrohub.com", "Siddhi Jaiswal"]],
    technicians: [["prajwalgawade@electrohub.com", "Prajwal Gawade"], ["deeppatil.technician@electrohub.com", "Deep Patil"]], billers: [["atharvabhatkande.biller@electrohub.com", "Atharva Bhatkande"]],
  },
  {
    state: "Goa", district: "North Goa", city: "Panaji", areas: [["Altinho", "403001", 15.4957, 73.8236], ["Miramar", "403002", 15.4824, 73.8075]],
    heads: [["atharvaghongade.goa@electrohub.com", "Atharva Ghongade"], ["deeppatil.goa@electrohub.com", "Deep Patil"], ["abidkasu.goa@electrohub.com", "Abid Kasu"]],
    technicians: [["swapnilpatil.goa@electrohub.com", "Swapnil Patil"]], billers: [["siddhijaiswal.goa@electrohub.com", "Siddhi Jaiswal"]],
  },
]
const COMPANY = [["deeppatil@electrohub.com", "MANAGEMENT", "Deep Patil"], ["abidkasu@electrohub.com", "SALES", "Abid Kasu"], ["prajwalgawade.sales@electrohub.com", "SALES", "Prajwal Gawade"]]
const PROVIDERS = [
  {
    key: "sunrise", name: "Sunrise Power", seller: "abidkasu@electrohub.com",
    types: [
      { meterName: "Household", description: "Homes up to 5 kW", ratePerUnit: 7.5, fixedCharge: 60, photosRequired: 2, photosInterval: 5 },
      { meterName: "Commercial", description: "Shops and offices", ratePerUnit: 11.2, fixedCharge: 180, photosRequired: 2, photosInterval: 5 },
    ],
    newPrice: 8.25,
    people: ["Atharva Bhatkande", "Deep Patil", "Abid Kasu", "Atharva Ghongade", "Siddhi Jaiswal", "Prajwal Gawade"],
  },
  {
    key: "coastal", name: "Coastal Grid", seller: "prajwalgawade.sales@electrohub.com",
    types: [
      { meterName: "Home Basic", description: "Homes up to 3 kW", ratePerUnit: 6.9, fixedCharge: 85, photosRequired: 1, photosInterval: 5 },
      { meterName: "Business", description: "Shops, hotels and offices", ratePerUnit: 10.4, fixedCharge: 210, photosRequired: 1, photosInterval: 5 },
    ],
    newPrice: 7.35,
    people: ["Swapnil Patil", "Siddhi Jaiswal", "Atharva Ghongade", "Prajwal Gawade", "Abid Kasu", "Deep Patil"],
  },
]
const PROVIDER_ROLES = [["poc", "POC"], ["operational.head", "OPERATIONAL_HEAD"], ["higher.manager", "HIGHER_MANAGER"], ["manager", "MANAGER"], ["personnel", "PERSONNEL"], ["personnel2", "PERSONNEL"]]
/** meter: "bills" has the full history, "read" has a reading without a bill, "new" has just been installed, "sent" waits for the technician, "waiting" for the city head */
const CUSTOMERS = [
  { email: "swapnilpatil@electrohub.com", name: "Swapnil Patil", mobile: "9000000001", contracts: [["sunrise", "Kothrud", 0, "bills", 118], ["coastal", "Altinho", 0, "bills", 64]] },
  { email: "siddhijaiswal.customer@electrohub.com", name: "Siddhi Jaiswal", mobile: "9000000002", contracts: [["sunrise", "Kothrud", 0, "read", 142]] },
  { email: "abidkasu.customer@electrohub.com", name: "Abid Kasu", mobile: "9000000003", contracts: [["sunrise", "Baner", 1, "bills", 410]] },
  { email: "atharvaghongade.customer@electrohub.com", name: "Atharva Ghongade", mobile: "9000000004", contracts: [["sunrise", "Baner", 0, "sent"]] },
  { email: "atharvabhatkande.customer@electrohub.com", name: "Atharva Bhatkande", mobile: "9000000005", contracts: [["sunrise", "Kothrud", 0, "waiting"]] },
  { email: "prajwalgawade.customer@electrohub.com", name: "Prajwal Gawade", mobile: "9000000006", contracts: [["coastal", "Altinho", 0, "bills", 96]] },
  { email: "siddhijaiswal.business@electrohub.com", name: "Siddhi Jaiswal", mobile: "9000000007", contracts: [["coastal", "Miramar", 1, "read", 355]] },
  { email: "deeppatil.customer@electrohub.com", name: "Deep Patil", mobile: "9000000008", contracts: [["coastal", "Miramar", 0, "new"], ["sunrise", "Altinho", 0, "waiting"]] },
]
/** The steps that already happened: who worked on the complaint, and how it ended */
const COMPLAINTS = [
  { customer: "swapnilpatil@electrohub.com", key: "sunrise", text: "The meter display is dark since this morning.", days: 0, steps: [] },
  { customer: "abidkasu.customer@electrohub.com", key: "sunrise", text: "The main switch next to the meter becomes hot.", days: 1, steps: ["assign"] },
  { customer: "siddhijaiswal.customer@electrohub.com", key: "sunrise", text: "Power fails for some minutes every evening.", days: 3, steps: ["assign", "start"] },
  { customer: "swapnilpatil@electrohub.com", key: "sunrise", text: "The meter makes a loud humming noise.", days: 6, steps: ["assign", "fix"] },
  { customer: "abidkasu.customer@electrohub.com", key: "sunrise", text: "Two technicians came, but the voltage is still too low.", days: 9, steps: ["assign", "fix", "escalate"] },
  { customer: "siddhijaiswal.customer@electrohub.com", key: "sunrise", text: "The seal of the meter is broken.", days: 40, steps: ["assign", "fix", "resolve"] },
  { customer: "swapnilpatil@electrohub.com", key: "coastal", text: "No power on the upper floor.", days: 25, steps: ["assign", "fix", "resolve"] },
  { customer: "prajwalgawade.customer@electrohub.com", key: "coastal", text: "The cover of the meter box is missing.", days: 2, steps: ["escalate"] },
  { customer: "siddhijaiswal.business@electrohub.com", key: "coastal", text: "The meter counts although everything is switched off.", days: 0, steps: [] },
]

// ---------- steps

async function createCompany() {
  const admin = await as(ADMIN)
  await call("PATCH", "/platform/me", { token: admin, body: { fullName: "Atharva Bhatkande" } })
  for (const [email, role, name] of COMPANY) {
    await call("POST", "/platform/invite", { token: admin, body: { email, role } })
    await register(email, name)
  }
  for (const [email, name] of [["abidkasu.crm@electrohub.com", "Abid Kasu"], ["atharvaghongade.crm@electrohub.com", "Atharva Ghongade"]]) {
    await call("POST", "/platform/invite", { token: await as("deeppatil@electrohub.com"), body: { email, role: "CRM_AGENT" } })
    await register(email, name)
  }
}

async function createPlace(place) {
  const [[stateHead, stateName], [districtHead, districtName], [cityHead, cityName]] = place.heads
  const { id: stateId } = await call("POST", "/platform/state", { token: await as("deeppatil@electrohub.com"), body: { name: place.state, stateHeadEmail: stateHead } })
  await register(stateHead, stateName)
  const { id: districtId } = await call("POST", "/platform/district", { token: await as(stateHead), body: { stateId, districtName: place.district, districtHeadEmail: districtHead } })
  await register(districtHead, districtName)
  const { id: cityId } = await call("POST", "/platform/city", { token: await as(districtHead), body: { cityName: place.city, districtId, cityHeadEmail: cityHead } })
  await register(cityHead, cityName)

  const token = await as(cityHead)
  const staff = [...place.technicians.map((person) => [...person, "TECHNICIAN"]), ...place.billers.map((person) => [...person, "BILLER"])]
  for (const [email, name, role] of staff) {
    await call("POST", "/platform/invite", { token, body: { email, role } })
    await register(email, name)
  }
  for (const [areaName, pincode] of place.areas) {
    const { id: areaId } = await call("POST", "/platform/area", { token, body: { areaName, cityId, pincode } })
    for (const [employeeEmail, , serviceType] of staff) await call("POST", "/platform/service-area", { token, body: { areaId, employeeEmail, serviceType } })
  }
}

/** "Deep Patil" with the job "operational.head" at Sunrise Power is deeppatil.sunrise@electrohub.com */
function staffEmail(provider, job) {
  const person = provider.people[PROVIDER_ROLES.findIndex(([name]) => name === job)]
  return `${person.toLowerCase().replace(" ", "")}.${provider.key}@electrohub.com`
}

async function createProvider(provider) {
  await call("POST", "/platform/tenant/onboard", { token: await as(provider.seller), body: { providerName: provider.name, tenantPocEmail: staffEmail(provider, "poc") } })
  provider.id = await register(staffEmail(provider, "poc"), provider.people[0])
  const poc = await as(staffEmail(provider, "poc"), provider.id)
  for (const [index, [name, role]] of PROVIDER_ROLES.entries()) {
    if (role === "POC") continue
    await call("POST", "/tenant/invite", { token: poc, body: { email: staffEmail(provider, name), role } })
    await register(staffEmail(provider, name), provider.people[index])
  }

  const head = await as(staffEmail(provider, "operational.head"), provider.id)
  const create = async (path, body) => (await call("POST", path, { token: head, body })).id
  const staff = (await call("GET", "/tenant/staff?size=50", { token: head })).data
  provider.areaIds = {}
  for (const place of PLACES) {
    const stateId = await create("/tenant/state", { stateName: place.state })
    const districtId = await create("/tenant/district", { districtName: place.district, stateId })
    const cityId = await create("/tenant/city", { cityName: place.city, districtId })
    for (const [areaName, pincode] of place.areas) provider.areaIds[areaName] = await create("/tenant/area", { areaName, pincode, cityId })
    const bpoId = await create("/tenant/bpo", { bpoName: `${place.city} service centre`, stateId })
    // The first person of the call centre works for Maharashtra, the second one for Goa, the managers for both
    const isFirst = place === PLACES[0]
    for (const name of ["higher.manager", "manager", isFirst ? "personnel" : "personnel2"]) {
      const { staffId } = idOf(staff, ({ email }) => email === staffEmail(provider, name))
      await call("PUT", `/tenant/bpo/${bpoId}/staff/${staffId}`, { token: head, body: { areaIds: place.areas.map(([area]) => provider.areaIds[area]) } })
    }
  }
  provider.typeIds = []
  for (const type of provider.types) provider.typeIds.push(await create("/tenant/meter-type", type))
}

const placeOf = (areaName) => PLACES.find(({ areas }) => areas.some(([name]) => name === areaName))
const crmOf = (areaName) => (placeOf(areaName) === PLACES[0] ? "abidkasu.crm@electrohub.com" : "atharvaghongade.crm@electrohub.com")

/** Registers the customers and brings every contract to its state. Returns the installed meters. */
async function createCustomers() {
  const meters = []
  for (const customer of CUSTOMERS) {
    await call("POST", "/platform/invite", { token: await as(crmOf(customer.contracts[0][1])), body: { email: customer.email, role: "CUSTOMER" } })
    await register(customer.email, customer.name)
    for (const [key, areaName, type, state, units] of customer.contracts) {
      const provider = PROVIDERS.find((other) => other.key === key)
      const place = placeOf(areaName)
      const token = await as(crmOf(areaName))
      const { data: [location] } = await call("GET", `/platform/crm/tenant/locations?tenantId=${provider.id}&search=${areaName}`, { token })
      const { stateId, districtId, cityId, areaId } = location
      const { id } = await call("POST", "/platform/crm/customer/on-board", {
        token, body: { username: customer.email, tenantId: provider.id, customerName: customer.name, mobileNo: customer.mobile, stateId, districtId, cityId, areaId, addressLine: `${10 + meters.length} Garden Road`, landMark: "Near the school" },
      })
      const { addresses } = await call("GET", `/platform/crm/customer/${id}?tenantId=${provider.id}`, { token })
      const { id: customerMeterConnectionId } = await call("POST", "/platform/crm/meter-connection", {
        token, body: { tenantId: provider.id, customerEmail: customer.email, meterTypeId: provider.typeIds[type], addressId: addresses[0].addressId },
      })
      if (state === "waiting") continue

      const technician = place.technicians[0][0]
      const technicianToken = await as(technician)
      const { id: technicianId } = await call("GET", "/platform/me", { token: technicianToken })
      await call("POST", "/platform/city-head/assign/technician", {
        token: await as(place.heads[2][0]), body: { tenantId: provider.id, customerEmail: customer.email, customerMeterConnectionId, technicianId },
      })
      if (state === "sent") continue

      const jobs = (await call("GET", `/platform/technician/${technicianId}?tenantId=${provider.id}&size=100`, { token: technicianToken })).data
      const { meterConnectionRequestId } = idOf(jobs, ({ meterConnectionId }) => meterConnectionId === customerMeterConnectionId)
      const reading = state === "new" ? 0 : 1000 + units
      await call("POST", `/platform/technician/install-meter/connection/${meterConnectionRequestId}?tenantId=${provider.id}`, { token: technicianToken, body: { initialReading: reading } })
      const own = (await call("GET", `/platform/customer/meters?tenantId=${provider.id}`, { token: await as(customer.email) })).data
      const { meterNo } = idOf(own, (meter) => meter.customerMeterConnectionId === customerMeterConnectionId)
      meters.push({ meterNo, provider, photos: provider.types[type].photosRequired, state, units, reading, biller: place.billers[0][0], position: place.areas.find(([name]) => name === areaName).slice(2) })
    }
  }
  return meters
}

/** Reading, photos and bill of one meter for the current month */
async function readMeter(meter, month, { withPhotos, withBill }) {
  const token = await as(meter.biller)
  // A different number every month, but the same after every reset
  meter.reading += Math.round(meter.units * [1, 1.12, 1.3, 1.22, 0.95, 0.88, 1.05][month % 7])
  const query = `?tenantId=${meter.provider.id}`
  const { id } = await call("POST", `/platform/biller/meter/generate-reading${query}`, {
    token, body: { meterNo: meter.meterNo, currentReading: meter.reading, latitude: meter.position[0], longitude: meter.position[1] },
  })
  for (let photo = 0; withPhotos && photo < meter.photos; photo++) {
    const form = new FormData()
    form.append("photo", new Blob([createMeterPhoto(meter.reading, photo)], { type: "image/png" }), "meter.png")
    await call("POST", `/platform/biller/meter/readings/${id}/photos${query}`, { token, form })
    // The next photo is allowed only some seconds later. Moving this one back a little saves the waiting time.
    sql(`UPDATE ${meter.provider.schema}.meter_reading_photo SET captured_at = captured_at - interval '20 seconds' WHERE meter_reading_id = ${Number(id)}`)
  }
  if (withBill) await call("POST", `/platform/biller/meter/generate-bill${query}`, { token, body: { meterNo: meter.meterNo, meterReadingId: id } })
}

/** Moves the readings, photos and bills of the current month into the past */
function moveMonthBack(schema, months) {
  sql(`BEGIN;
    UPDATE ${schema}.meter_reading_photo SET captured_at = captured_at - interval '${months} months'
      WHERE meter_reading_id IN (SELECT id FROM ${schema}.meter_reading WHERE billing_month = date_trunc('month', localtimestamp)::date);
    UPDATE ${schema}.bill SET generated_at = generated_at - interval '${months} months', due_date = due_date - interval '${months} months'
      WHERE meter_reading_id IN (SELECT id FROM ${schema}.meter_reading WHERE billing_month = date_trunc('month', localtimestamp)::date);
    UPDATE ${schema}.meter_reading SET reading_date = reading_date - interval '${months} months', billing_month = (billing_month - interval '${months} months')::date
      WHERE billing_month = date_trunc('month', localtimestamp)::date;
    COMMIT;`)
}

async function createBills(meters) {
  const withHistory = meters.filter(({ state }) => state !== "new")
  for (const { schema, id } of PROVIDERS) {
    const meterNumbers = withHistory.filter(({ provider }) => provider.id === id).map(({ meterNo }) => `'${meterNo}'`).join(",")
    // The meters were installed one month before the first bill
    sql(`UPDATE ${schema}.customer_meter SET installation_date = installation_date - interval '${MONTHS + 1} months' WHERE meter_no IN (${meterNumbers});
      UPDATE public.customer_meter_connection_request SET created_at = created_at - interval '${MONTHS + 1} months', assigned_at = assigned_at - interval '${MONTHS + 1} months',
        completed_at = completed_at - interval '${MONTHS + 1} months' WHERE tenant_id = '${id}' AND customer_meter_connection_id IN
        (SELECT customer_meter_connection_id FROM ${schema}.customer_meter WHERE meter_no IN (${meterNumbers}));`)
  }
  for (let month = 0; month < MONTHS; month++) {
    if (month === NEW_PRICE_AFTER) {
      for (const provider of PROVIDERS) {
        await call("PATCH", "/tenant/meter-type", { token: await as(staffEmail(provider, "operational.head"), provider.id), body: { meterTypeId: provider.typeIds[0], ratePerUnit: provider.newPrice } })
      }
    }
    for (const meter of withHistory) await readMeter(meter, month, { withPhotos: true, withBill: true })
    for (const { schema } of PROVIDERS) moveMonthBack(schema, MONTHS - month)
  }
  // This month: some bills are finished, one reading has everything for a bill, one still needs its photos, one meter was not read yet
  const [first, ...others] = withHistory.filter(({ state }) => state === "bills")
  for (const meter of others) await readMeter(meter, MONTHS, { withPhotos: true, withBill: true })
  const [ready, needsPhotos] = withHistory.filter(({ state }) => state === "read")
  await readMeter(ready, MONTHS, { withPhotos: true, withBill: false })
  await readMeter(needsPhotos, MONTHS, { withPhotos: false, withBill: false })
  return first // swapnilpatil@electrohub.com at Sunrise Power is left for the demonstration
}

async function createComplaints() {
  for (const { customer, key, text, days, steps } of COMPLAINTS) {
    const provider = PROVIDERS.find((other) => other.key === key)
    const customerToken = await as(customer)
    const [meter] = (await call("GET", `/platform/customer/meters?tenantId=${provider.id}`, { token: customerToken })).data
    const { id } = await call("POST", `/platform/customer/complaints?tenantId=${provider.id}`, { token: customerToken, body: { customerMeterId: meter.customerMeterId, description: text } })
    const place = placeOf(meter.customerArea)
    const staff = await as(staffEmail(provider, place === PLACES[0] ? "personnel" : "personnel2"), provider.id)
    const technician = await as(place.technicians[0][0])
    const work = (body) => call("PATCH", `/platform/technician/complaints/${id}?tenantId=${provider.id}`, { token: technician, body })
    const actions = {
      assign: async () => {
        const people = await call("GET", `/tenant/complaint/${id}/technicians`, { token: staff })
        await call("POST", `/tenant/complaint/${id}/assign`, { token: staff, body: { technicianId: idOf(people, ({ email }) => email === place.technicians[0][0]).technicianId } })
      },
      start: () => work({ status: "IN_PROGRESS" }),
      fix: () => work({ status: "FIXED", note: "Checked the connection and replaced a worn part." }),
      escalate: () => call("PATCH", `/tenant/complaint/${id}/escalate`, { token: staff }),
      resolve: () => call("PATCH", `/tenant/complaint/${id}/resolve`, { token: staff, body: { resolutionNote: "The customer confirmed that everything works." } }),
    }
    for (const step of steps) await actions[step]()
    if (days > 0) {
      sql(`UPDATE ${provider.schema}.complaint SET created_at = created_at - interval '${days} days', resolved_at = resolved_at - interval '${days - 1} days' WHERE id = ${Number(id)};
        UPDATE ${provider.schema}.complaint_assignment SET assigned_at = assigned_at - interval '${days} days', completed_at = completed_at - interval '${days - 1} days' WHERE complaint_id = ${Number(id)};`)
    }
  }
}

async function createOfficeData() {
  const token = await as("deeppatil@electrohub.com")
  for (const { id: tenantId, seller: salesPersonEmail } of PROVIDERS) await call("POST", "/platform/portfolio", { token, body: { tenantId, salesPersonEmail } })
  const dueDate = new Date(Date.now() + 30 * 24 * 3600 * 1000).toISOString().slice(0, 19)
  const invoices = [[0, 48000, "PAID"], [0, 52500, "PAID"], [0, 52500, "PENDING"], [1, 31000, "PAID"], [1, 34250.5, "DUE"]]
  for (const [index, amount, billingStatus] of invoices) {
    const tenantId = PROVIDERS[index].id
    await call("POST", "/platform/tenant-billing", { token, body: { tenantId, amount, dueDate } })
    if (billingStatus === "PENDING") continue
    const [newest] = (await call("GET", `/platform/tenant-billing/tenant/${tenantId}/page/0?size=1&name=id&sortDirection=desc`, { token })).data
    await call("PATCH", `/platform/tenant-billing/status/${newest.tenantBillingId}`, { token, body: { billingStatus } })
  }
  // These two are never accepted, so the lists of open invitations are not empty
  await call("POST", "/platform/invite", { token: await as("abidkasu.crm@electrohub.com"), body: { email: "future.customer@electrohub.com", role: "CUSTOMER" } })
  await call("POST", "/tenant/invite", { token: await as(staffEmail(PROVIDERS[0], "poc"), PROVIDERS[0].id), body: { email: "future.manager.sunrise@electrohub.com", role: "MANAGER" } })
}

// ---------- start

async function step(text, action) {
  const start = Date.now()
  const result = await action()
  console.log(`    ${text} (${Math.round((Date.now() - start) / 1000)} s)`)
  return result
}

try {
  // The last safety check: the connected server must really use the folder of the demo
  const [database, folder, users] = sql("SELECT current_database(), current_setting('data_directory'), (SELECT count(*) FROM platform_users)").split("|")
  if (database !== "electrohub_demo" || resolve(folder).toLowerCase() !== resolve(DEMO_DATA_FOLDER).toLowerCase()) throw new Error("This is not the demo database. Nothing was changed.")
  if (users !== "1") throw new Error("The demo database already contains accounts. Nothing was changed.")

  await step("Service company", createCompany)
  await step("Places and field staff", async () => { for (const place of PLACES) await createPlace(place) })
  await step("Providers with staff, call centres and prices", async () => { for (const provider of PROVIDERS) await createProvider(provider) })
  for (const provider of PROVIDERS) {
    provider.schema = sql(`SELECT schema_name FROM tenant WHERE provider_name = '${provider.name}'`)
    if (!/^[a-z0-9_]+$/.test(provider.schema)) throw new Error("Unexpected schema name")
  }
  const meters = await step("Customers and installations", createCustomers)
  await step(`Readings, photos and bills of ${MONTHS} months`, () => createBills(meters))
  await step("Complaints", createComplaints)
  await step("Portfolios, invoices and open invitations", createOfficeData)
} catch (error) {
  console.error(`    ${error.message}`)
  process.exitCode = 1
}
