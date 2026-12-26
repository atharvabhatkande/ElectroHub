package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base class for tests of daily work: one provider with one area, its city head, a CRM agent and a technician.
 * The same area exists on the platform and in the tenant, with different ids.
 */
abstract class WorkflowTest extends IntegrationTest {
    protected PlatformUsers sales;
    protected PlatformUsers cityHead;
    protected PlatformUsers crmAgent;
    protected PlatformUsers technician;
    protected Tenant tenant;
    protected String cityHeadToken;
    protected String crmToken;
    protected String technicianToken;
    protected String operationalHeadToken;
    protected Location location;

    protected record Location(String state,String district,String city,String area,Long platformCityId,Long platformAreaId){
    }

    protected record TenantLocation(Long stateId,Long districtId,Long cityId,Long areaId){
    }

    @BeforeEach
    void createProvider() throws Exception {
        sales=createPlatformUser(RoleType.SALES);
        cityHead=createPlatformUser(RoleType.CITY_HEAD);
        crmAgent=createPlatformUser(RoleType.CRM_AGENT);
        technician=createPlatformUser(RoleType.TECHNICIAN);
        tenant=onboardTenant(sales);
        location=createPlatformLocation(unique("City"),unique("Area"),cityHead);
        addServiceArea(technician,location);
        cityHeadToken=loginPlatform(cityHead);
        crmToken=loginPlatform(crmAgent);
        technicianToken=loginPlatform(technician);
        operationalHeadToken=loginTenant(tenant,createTenantUser(tenant));
    }

    protected Location createPlatformLocation(String city,String area,PlatformUsers head){
        String state=unique("State");
        String district=unique("District");
        Long stateId=insert("INSERT INTO state(state_name,state_head_id) VALUES (?,?) RETURNING id",state,createPlatformUser(RoleType.STATE_HEAD).getId());
        Long districtId=insert("INSERT INTO district(district_name,state_id,district_head_id) VALUES (?,?,?) RETURNING id",
                district,stateId,createPlatformUser(RoleType.DISTRICT_HEAD).getId());
        Long cityId=insert("INSERT INTO city(city_name,district_id,city_head_id) VALUES (?,?,?) RETURNING id",city,districtId,head.getId());
        Long areaId=insert("INSERT INTO area(area_name,city_id,pincode) VALUES (?,?,'411001') RETURNING id",area,cityId);
        return new Location(state,district,city,area,cityId,areaId);
    }

    protected void addServiceArea(PlatformUsers employee,Location location){
        String serviceType=employee.getRoles().contains(RoleType.BILLER) ? "BILLER" : "TECHNICIAN";
        jdbcTemplate.update("INSERT INTO service_area(employee_id,area_id,service_type) VALUES (?,?,?)",employee.getId(),location.platformAreaId(),serviceType);
    }

    protected TenantLocation createTenantLocation(String token,Location location) throws Exception {
        Long stateId=readId(postAs(token,"/tenant/state","{\"stateName\":\"%s\"}".formatted(location.state())).andExpect(status().isCreated()));
        Long districtId=readId(postAs(token,"/tenant/district","{\"districtName\":\"%s\",\"stateId\":%d}".formatted(location.district(),stateId)).andExpect(status().isCreated()));
        Long cityId=readId(postAs(token,"/tenant/city","{\"cityName\":\"%s\",\"districtId\":%d}".formatted(location.city(),districtId)).andExpect(status().isCreated()));
        Long areaId=readId(postAs(token,"/tenant/area","{\"areaName\":\"%s\",\"pincode\":\"411001\",\"cityId\":%d}".formatted(location.area(),cityId)).andExpect(status().isCreated()));
        return new TenantLocation(stateId,districtId,cityId,areaId);
    }

    protected String customerBody(PlatformUsers customer,String name,Tenant tenant,TenantLocation location){
        return """
                {"username":"%s","tenantId":"%s","customerName":"%s","mobileNo":"9876543210","stateId":%d,"districtId":%d,"cityId":%d,"areaId":%d,"addressLine":"Street 1"}"""
                .formatted(customer.getUsername(),tenant.getId(),name,location.stateId(),location.districtId(),location.cityId(),location.areaId());
    }

    protected Long onboardCustomer(String token,PlatformUsers customer,String name,Tenant tenant,TenantLocation location) throws Exception {
        return readId(postAs(token,"/platform/crm/customer/on-board",customerBody(customer,name,tenant,location)).andExpect(status().isCreated()));
    }

    //requests a connection for the only address of the customer
    protected Long createConnection(String token,Tenant tenant,String tenantToken,PlatformUsers customer,Long customerId) throws Exception {
        return createConnection(token,tenant,customer,customerId,createMeterType(tenantToken,"8.55","50",0,0));
    }

    protected Long createConnection(String token,Tenant tenant,PlatformUsers customer,Long customerId,Long meterTypeId) throws Exception {
        Long addressId=readTokens(getAs(token,"/platform/crm/customer/"+customerId+"?tenantId="+tenant.getId()).andExpect(status().isOk()))
                .get("addresses").get(0).get("addressId").asLong();
        return readId(postAs(token,"/platform/crm/meter-connection","""
                {"tenantId":"%s","customerEmail":"%s","meterTypeId":%d,"addressId":%d}""".formatted(tenant.getId(),customer.getUsername(),meterTypeId,addressId))
                .andExpect(status().isCreated()));
    }

    protected String connectionRequestBody(Tenant tenant,PlatformUsers customer,Long connectionId,PlatformUsers technician){
        return """
                {"customerEmail":"%s","customerMeterConnectionId":%d,"technicianId":%d,"tenantId":"%s"}"""
                .formatted(customer.getUsername(),connectionId,technician.getId(),tenant.getId());
    }

    protected Long createMeterType(String tenantToken,String rate,String fixedCharge,int photosRequired,int photosInterval) throws Exception {
        return readId(postAs(tenantToken,"/tenant/meter-type",meterTypeBody(unique("Household"),rate,fixedCharge,photosRequired,photosInterval)).andExpect(status().isCreated()));
    }

    protected String meterTypeBody(String name,String rate,String fixedCharge,int photosRequired,int photosInterval){
        return """
                {"meterName":"%s","description":"Home","ratePerUnit":%s,"fixedCharge":%s,"photosRequired":%d,"photosInterval":%d}"""
                .formatted(name,rate,fixedCharge,photosRequired,photosInterval);
    }

    //assigns the technician and installs the meter. Returns the id of the meter
    protected Long installMeter(Tenant tenant,PlatformUsers customer,Long connectionId,long initialReading) throws Exception {
        Long requestId=readId(postAs(cityHeadToken,"/platform/city-head/assign/technician",connectionRequestBody(tenant,customer,connectionId,technician)).andExpect(status().isCreated()));
        return readId(postAs(technicianToken,"/platform/technician/install-meter/connection/"+requestId+"?tenantId="+tenant.getId(),installationBody(initialReading))
                .andExpect(status().isCreated()));
    }

    protected String installationBody(long initialReading){
        return "{\"initialReading\":%d}".formatted(initialReading);
    }

    protected String meterNo(Tenant tenant,Long meterId){
        return jdbcTemplate.queryForObject("SELECT meter_no FROM "+tenant.getSchemaName()+".customer_meter WHERE id=?",String.class,meterId);
    }

    //---------- call centre

    protected Long createBpo(String headToken,Long stateId) throws Exception {
        return readId(postAs(headToken,"/tenant/bpo","{\"bpoName\":\"Call centre\",\"stateId\":%d}".formatted(stateId)).andExpect(status().isCreated()));
    }

    protected ResultActions assignAreas(String headToken,Long bpoId,Tenant provider,String username,Long... areaIds) throws Exception {
        Long staffId=insert("SELECT id FROM "+provider.getSchemaName()+".tenant_users WHERE username=?",username);
        return send(put("/tenant/bpo/"+bpoId+"/staff/"+staffId),headToken,"{\"areaIds\":%s}".formatted(List.of(areaIds)));
    }

    //---------- work of the biller

    protected ResultActions enterReading(String token,Tenant tenant,String meterNo,Object currentReading) throws Exception {
        return postAs(token,"/platform/biller/meter/generate-reading?tenantId="+tenant.getId(),"{\"meterNo\":\"%s\",\"currentReading\":%s}".formatted(meterNo,currentReading));
    }

    protected ResultActions generateBill(String token,Tenant tenant,String meterNo,Object readingId) throws Exception {
        return postAs(token,"/platform/biller/meter/generate-bill?tenantId="+tenant.getId(),"{\"meterNo\":\"%s\",\"meterReadingId\":%s}".formatted(meterNo,readingId));
    }

    //a meter has one reading per month, so a test makes the existing readings one month older before it enters the next one
    protected void moveReadingsToPreviousMonth(Tenant tenant){
        jdbcTemplate.update("UPDATE "+tenant.getSchemaName()+".meter_reading SET reading_date=reading_date-INTERVAL '1 month',billing_month=billing_month-INTERVAL '1 month'");
    }
}
