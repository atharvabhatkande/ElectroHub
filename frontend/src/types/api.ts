// The types of the backend, copied from FRONTEND_API_CONTRACT.md (sections 7, 9 and 10). Change them only together with that file.

// Status values and roles
export type ComplaintStatus = "PENDING" | "RESOLVED" | "ESCALATED" | "ASSIGNED" | "IN_PROGRESS" | "FIXED"
export type TenantRole = "POC" | "OPERATIONAL_HEAD" | "HIGHER_MANAGER" | "MANAGER" | "PERSONNEL"
export type PlatformRole = "SUPER_ADMIN" | "MANAGEMENT" | "SALES" | "STATE_HEAD" | "DISTRICT_HEAD" | "CITY_HEAD" | "CRM_AGENT" | "TECHNICIAN" | "BILLER" | "CUSTOMER" | "POC"
export type ConnectionRequestStatus = "PENDING" | "COMPLETED" | "ASSIGNED"
export type MeterConnectionStatus = "PENDING" | "INSTALLED" | "CANCELLED" | "DISABLED"
export type BillingStatus = "PAID" | "DUE" | "PENDING"
export type CustomerMeterStatus = "ACTIVE" | "FAULTY" | "CLOSED"
export type ServiceType = "TECHNICIAN" | "BILLER"
export type InvitationStatus = "PENDING" | "EXPIRED"
export type LocationType = "STATE" | "DISTRICT" | "CITY" | "AREA"

// Request bodies
export type AccountStatusRequest = {
  enabled: boolean
}
export type AreaRequest = {
  areaName: string
  cityId: number
  pincode: string
}
export type BpoRequest = {
  bpoName: string
  stateId: number
}
export type BpoStaffRequest = {
  areaIds: number[]
}
export type BpoUpdateRequest = {
  bpoName?: string
  active?: boolean
}
export type CityHeadAssignRequest = {
  cityHeadEmail: string
}
export type CityRequest = {
  cityName: string
  districtId: number
  cityHeadEmail: string
}
export type ComplaintAssignRequest = {
  technicianId: number
}
export type ComplaintRequest = {
  customerMeterId: number
  description: string
}
export type ComplaintResolveRequest = {
  resolutionNote: string
}
export type ComplaintWorkRequest = {
  status: ComplaintStatus
  note?: string
}
export type CustomerMeterBillRequest = {
  meterNo: string
  meterReadingId: number
}
export type CustomerOnBoardRequest = {
  username: string
  tenantId: string
  customerName: string
  mobileNo: string
  stateId: number
  districtId: number
  cityId: number
  areaId: number
  addressLine: string
  landMark?: string
}
export type CustomerUpdateRequest = {
  customerName: string
  mobileNo: string
}
export type DistrictHeadAssignRequest = {
  districtHeadEmail: string
}
export type DistrictRequest = {
  stateId: number
  districtName: string
  districtHeadEmail: string
}
export type GenerateBillRequest = {
  tenantId: string
  amount: number
  dueDate: string
}
export type InvitationRequest = {
  email: string
  tenantId?: string
  role: PlatformRole
}
export type LoginRequest = {
  username: string
  password: string
}
export type MeterConnectionRequest = {
  tenantId: string
  customerEmail: string
  meterTypeId: number
  addressId: number
}
export type MeterInstallationRequest = {
  initialReading: number
}
export type MeterReadingRequest = {
  meterNo: string
  currentReading: number
  latitude?: number
  longitude?: number
}
export type MeterReadingUpdateRequest = {
  currentReading: number
}
export type MeterTypeRequest = {
  meterName: string
  description: string
  ratePerUnit: number
  fixedCharge: number
  photosRequired?: number
  photosInterval?: number
}
export type MeterUpdateRequest = {
  meterTypeId: number
  meterName?: string
  description?: string
  ratePerUnit?: number
  fixedCharge?: number
  photosRequired?: number
  photosInterval?: number
}
export type NameUpdateRequest = {
  fullName: string
}
export type PortfolioAssignRequest = {
  tenantId: string
  salesPersonEmail: string
}
export type PortfolioUpdateRequest = {
  tenantId?: string
  salesPersonEmail?: string
  isActive?: boolean
}
export type RefreshTokenRequest = {
  refreshToken: string
}
export type RegisterRequest = {
  username: string
  password: string
  code: string
  fullName: string
}
export type ServiceAreaRequest = {
  areaId: number
  employeeEmail: string
  serviceType: ServiceType
}
export type StateHeadAssignRequest = {
  stateHeadEmail: string
}
export type StateRequest = {
  name: string
  stateHeadEmail: string
}
export type TenantAreaRequest = {
  areaName: string
  pincode: string
  cityId: number
}
export type TenantBillingStatusUpdateRequest = {
  billingStatus: BillingStatus
}
export type TenantCityRequest = {
  cityName: string
  districtId: number
}
export type TenantDistrictRequest = {
  districtName: string
  stateId: number
}
export type TenantInvitationRequest = {
  email: string
  role: TenantRole
}
export type TenantOnBoardRequest = {
  providerName: string
  tenantPocEmail: string
}
export type TenantRegisterRequest = {
  username: string
  password: string
  code: string
  fullName: string
}
export type TenantStateRequest = {
  stateName: string
}
export type TenantUpdateRequest = {
  providerName?: string
  isActive?: boolean
}

// Formats that every response uses
export type ApiResponse<T> = {
  data: T | null
  errorResponseList: ApiError[] | null
}
export type ApiError = {
  message: string
  localDateTime: string | null
  statusCode: number
  field?: string
}
export type Page<T> = {
  data: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
  last: boolean
}

// Responses
export type AccessTokenResponse = {
  accessToken: string
}
export type AllCustomerMeterConnectionResponse = {
  customerName: string
  customerEmail: string
  meters: CustomerMeterResponse[]
}
export type AllTenantBillingResponse = {
  tenantId: string
  providerName: string
  bills: TenantBillResponse[]
}
export type AreaResponse = {
  areaId: number
  areaName: string
  pincode: string
  city: CityResponse
}
export type BpoResponse = {
  bpoId: number
  bpoName: string
  stateId: number
  stateName: string
  active: boolean
}
export type BpoStaffResponse = {
  staff: TenantStaffResponse
  areas: TenantLocationResponse[]
}
export type CityAreaResponse = {
  cityId: number
  cityName: string
  areas: AreaResponse[]
}
export type CityResponse = {
  cityName: string
  cityHeadEmail: string
  cityId: number
}
export type CityResponseItem = {
  cityName: string
  cityHeadEmail: string
  cityId: number
}
export type CityServiceAreaResponse = {
  cityId: number
  cityName: string
  serviceAreas: ServiceAreaResponse[]
}
export type ComplaintAssignmentResponse = {
  technicianId: number
  technicianName: string
  technicianEmail: string
  assignedBy: string
  assignedAt: string
  completedAt: string
  note: string
}
export type ComplaintDetailsResponse = {
  complaint: ComplaintResponse
  customerMobileNo: string
  address: CustomerAddressResponse
  assignments: ComplaintAssignmentResponse[]
}
export type ComplaintResponse = {
  complaintId: number
  customerId: number
  customerName: string
  meterNo: string
  area: string
  description: string
  status: ComplaintStatus
  handlerRole: TenantRole
  technicianId: number
  technicianName: string
  createdAt: string
  resolvedAt: string
  resolutionNote: string
}
export type ComplaintWorkResponse = {
  complaintId: number
  description: string
  status: ComplaintStatus
  customerName: string
  customerMobileNo: string
  meterNo: string
  address: CustomerAddressResponse
}
export type ConnectionRequestResponse = {
  requestId: number
  customerMeterConnectionId: number
  customerEmail: string
  technicianId: number
  technicianName: string
  requestStatus: ConnectionRequestStatus
  assignedAt: string
  completedAt: string
}
export type CrmMeterDetailsResponse = {
  meterTypeId: number
  meterName: string
  description: string
  ratePerUnit: number
  fixedCharge: number
}
export type CurrentUserResponse = {
  id: number
  fullName: string
  email: string
  role: string
  enabled: boolean
  tenantId: string
  providerName: string
  locations: LocationResponse[]
}
export type CustomerAddressResponse = {
  addressId: number
  state: string
  district: string
  city: string
  area: string
  pincode: string
  addressLine: string
  landMark: string
}
export type CustomerConnectionResponse = {
  connectionId: number
  addressId: number
  meterTypeId: number
  meterType: string
  connectionStatus: MeterConnectionStatus
  customerMeterId: number
  meterNo: string
}
export type CustomerDetailsForInstallation = {
  meterConnectionRequestId: number
  meterConnectionId: number
  requestStatus: ConnectionRequestStatus
  customerName: string
  customerEmail: string
  meterType: string
  address: CustomerAddressResponse
}
export type CustomerDetailsResponse = {
  customerId: number
  customerName: string
  customerEmail: string
  mobileNo: string
  active: boolean
  addresses: CustomerAddressResponse[]
  connections: CustomerConnectionResponse[]
}
export type CustomerMeterBillResponse = {
  billId: number
  billNumber: string
  customerName: string
  customerEmail: string
  meterNumber: string
  meterType: string
  billingMonth: string
  previousReading: number
  currentReading: number
  unitsConsumed: number
  ratePerUnit: number
  amount: number
  taxPercent: number
  tax: number
  fixedCharge: number
  totalAmount: number
  billStatus: BillingStatus
  generatedAt: string
  dueDate: string
}
export type CustomerMeterConnectionRequestDto = {
  customerEmail: string
  customerMeterConnectionId: number
  technicianId: number
  tenantId: string
}
export type CustomerMeterConnectionResponse = {
  customerMeterConnectionId: number
  customerEmail: string
  meterTypeId: number
  meterType: string
  meterDescription: string
  customerArea: string
}
export type CustomerMeterConnectionResponseForArea = {
  customerMeterConnectionId: number
  customerEmail: string
  meterTypeId: number
  meterType: string
  meterDescription: string
}
export type CustomerMeterResponse = {
  customerMeterConnectionId: number
  customerMeterId: number
  meterNo: string
  meterStatus: CustomerMeterStatus
  initialReading: number
  installationDate: string
  meterTypeId: number
  meterType: string
  meterDescription: string
  customerArea: string
}
export type CustomerMeterResponseForBill = {
  customerName: string
  customerEmail: string
  meter: MeterResponseForBill
  address: CustomerAddressResponse
}
export type CustomerResponse = {
  customerId: number
  customerName: string
  customerEmail: string
  mobileNo: string
  active: boolean
}
export type DistrictCityAreaResponse = {
  districtId: number
  districtName: string
  cities: CityAreaResponse[]
}
export type DistrictCityResponse = {
  districtId: number
  districtName: string
  cityResponse: CityResponseItem[]
}
export type DistrictCityResponseItem = {
  districtId: number
  districtName: string
  districtHeadEmail: string
  cityResponse: CityResponseItem[]
}
export type DistrictCityServiceAreaResponse = {
  districtId: number
  districtName: string
  cities: CityServiceAreaResponse[]
}
export type DistrictResponse = {
  districtId: number
  districtName: string
  state: StateResponse
  districtHeadEmail: string
}
export type EmployeeServiceAreaResponse = {
  employeeId: number
  employeeName: string
}
export type InvitationDetailsResponse = {
  invitationId: number
  email: string
  role: PlatformRole
  status: InvitationStatus
  expireAt: string
  invitedBy: string
  tenantId: string
  location: LocationResponse
}
export type InvitationResponse = {
  message: string
}
export type LocationResponse = {
  type: LocationType
  id: number
  name: string
}
export type LoginResponseTokens = {
  accessToken: string
  refreshToken: string
}
export type LogoutResponse = {
  message: string
}
export type MeterInstallationResponse = {
  connectionId: number
  customerResponse: CustomerResponse
  meterTypeResponse: MeterTypeResponse
  connectionStatus: MeterConnectionStatus
  customerAddressResponse: CustomerAddressResponse
}
export type MeterReadingPhotoResponse = {
  photoId: number
  capturedAt: string
}
export type MeterReadingResponseForBiller = {
  meterReadingId: number
  meterNo: string
  customerName: string
  customerEmail: string
  previousReading: number
  currentReading: number
  billingMonth: string
  readingDate: string
  capturedBy: number
  latitude: number
  longitude: number
  billed: boolean
}
export type MeterResponseForBill = {
  customerMeterNo: string
  meterType: string
  meterStatus: CustomerMeterStatus
  initialReading: number
  installationDate: string
  ratePerUnit: number
  fixedCharge: number
  photosRequired: number
  photosInterval: number
}
export type MeterTypeResponse = {
  meterTypeId: number
  meterTypeName: string
  description: string
  ratePerUnit: number
  fixedCharge: number
  photosRequired: number
  photosInterval: number
}
export type PortfolioResponse = {
  portfolioId: number
  active: boolean
  tenantResponse: TenantResponse
  salesPersonEmail: string
}
export type ProviderResponse = {
  tenantId: string
  providerName: string
}
export type RegisterResponse = {
  message: string
}
export type ServiceAreaResponse = {
  serviceAreaId: number
  areaId: number
  areaName: string
  employeeId: number
  employeeEmail: string
  serviceType: ServiceType
}
export type SingleResponse = {
  message: string
  id: number
}
export type StaffDetailsResponse = {
  staffId: number
  fullName: string
  email: string
  role: PlatformRole
  enabled: boolean
  locations: LocationResponse[]
}
export type StaffResponse = {
  staffId: number
  fullName: string
  email: string
  role: PlatformRole
  enabled: boolean
}
export type StateDistrictCityAreaResponse = {
  stateId: number
  stateName: string
  districts: DistrictCityAreaResponse[]
}
export type StateDistrictCityResponse = {
  stateId: number
  stateName: string
  districtCityResponse: DistrictCityResponseItem[]
}
export type StateDistrictCityServiceAreaResponse = {
  stateId: number
  stateName: string
  districts: DistrictCityServiceAreaResponse[]
}
export type StateResponse = {
  stateId: number
  stateName: string
  stateHeadEmail: string
}
export type TechnicianResponse = {
  technicianId: number
  fullName: string
  email: string
}
export type TenantAreaResponse = {
  areaId: number
  areaName: string
  pincode: string
}
export type TenantBillResponse = {
  tenantBillingId: number
  amount: number
  dueDate: string
  billingDate: string
  billingStatus: BillingStatus
}
export type TenantBillingResponse = {
  tenantBillingId: number
  tenant: TenantResponseForBill
  amount: number
  dueDate: string
  billingDate: string
  billingStatus: BillingStatus
}
export type TenantCityAreaResponse = {
  cityId: number
  cityName: string
  areas: TenantAreaResponse[]
}
export type TenantCityResponse = {
  cityId: number
  cityName: string
}
export type TenantDistrictCityAreaResponse = {
  districtId: number
  districtName: string
  cities: TenantCityAreaResponse[]
}
export type TenantDistrictCityResponse = {
  districtId: number
  districtName: string
  cities: TenantCityResponse[]
}
export type TenantDistrictResponse = {
  districtId: number
  districtName: string
}
export type TenantInvitationDetailsResponse = {
  invitationId: number
  email: string
  role: TenantRole
  status: InvitationStatus
  expireAt: string
  invitedBy: string
}
export type TenantLocationResponse = {
  stateId: number
  stateName: string
  districtId: number
  districtName: string
  cityId: number
  cityName: string
  areaId: number
  areaName: string
  pincode: string
}
export type TenantRegisterResponse = {
  message: string
}
export type TenantResponse = {
  tenantId: string
  providerName: string
  schemaName: string
  invitedBy: string
  active: boolean
}
export type TenantResponseForBill = {
  tenantId: string
  providerName: string
  isActive: boolean
}
export type TenantStaffResponse = {
  staffId: number
  fullName: string
  email: string
  role: TenantRole
  enabled: boolean
}
export type TenantStateDistrictCityAreaResponse = {
  stateId: number
  stateName: string
  districts: TenantDistrictCityAreaResponse[]
}
export type TenantStateDistrictCityResponse = {
  stateId: number
  stateName: string
  districts: TenantDistrictCityResponse[]
}
export type TenantStateDistrictResponse = {
  stateId: number
  stateName: string
  districts: TenantDistrictResponse[]
}
export type TenantStateResponse = {
  stateId: number
  stateName: string
}
export type UpdateResponse = {
  message: string
}
