package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

//a role alone is not enough: the record must also belong to the user
class OwnershipTest extends IntegrationTest {
    private PlatformUsers stateHead;
    private PlatformUsers cityHead;
    private Long stateId;
    private Long districtId;
    private Long cityId;
    private Long areaId;
    private String areaName;

    //state -> district -> city -> area, each with its own head
    @BeforeEach
    void createLocation(){
        stateHead=createPlatformUser(RoleType.STATE_HEAD);
        cityHead=createPlatformUser(RoleType.CITY_HEAD);
        stateId=insert("INSERT INTO state(state_name,state_head_id) VALUES (?,?) RETURNING id",unique("State"),stateHead.getId());
        districtId=insert("INSERT INTO district(district_name,state_id,district_head_id) VALUES (?,?,?) RETURNING id",
                unique("District"),stateId,createPlatformUser(RoleType.DISTRICT_HEAD).getId());
        cityId=insert("INSERT INTO city(city_name,district_id,city_head_id) VALUES (?,?,?) RETURNING id",unique("City"),districtId,cityHead.getId());
        areaName=unique("Area");
        areaId=insert("INSERT INTO area(area_name,city_id,pincode) VALUES (?,?,'411001') RETURNING id",areaName,cityId);
    }

    @Test
    void headsCanOpenOnlyTheirOwnLocations() throws Exception {
        getAs(loginPlatform(stateHead),"/platform/state/"+stateId).andExpect(status().is2xxSuccessful());
        getAs(loginPlatform(stateHead),"/platform/district/"+districtId).andExpect(status().is2xxSuccessful());
        getAs(loginPlatform(cityHead),"/platform/area/"+areaId).andExpect(status().is2xxSuccessful());

        String otherStateHead=loginPlatform(createPlatformUser(RoleType.STATE_HEAD));
        getAs(otherStateHead,"/platform/state/"+stateId).andExpect(status().isForbidden());
        getAs(otherStateHead,"/platform/district/"+districtId).andExpect(status().isForbidden());
        getAs(loginPlatform(createPlatformUser(RoleType.CITY_HEAD)),"/platform/area/"+areaId).andExpect(status().isForbidden());
    }

    @Test
    void aHeadOfTwoStatesCanOpenBoth() throws Exception {
        Long secondState=insert("INSERT INTO state(state_name,state_head_id) VALUES (?,?) RETURNING id",unique("State"),stateHead.getId());
        String token=loginPlatform(stateHead);

        getAs(token,"/platform/state/"+stateId).andExpect(status().is2xxSuccessful());
        getAs(token,"/platform/state/"+secondState).andExpect(status().is2xxSuccessful());
    }

    @Test
    void listsContainOnlyTheLocationsOfTheHead() throws Exception {
        String other=loginPlatform(createPlatformUser(RoleType.CITY_HEAD));

        getAs(loginPlatform(cityHead),"/platform/area?name=id").andExpect(status().is2xxSuccessful()).andExpect(content().string(containsString(areaName)));
        getAs(other,"/platform/area?name=id").andExpect(status().is2xxSuccessful()).andExpect(content().string(not(containsString(areaName))));
    }

    @Test
    void serviceAreaNeedsTheRightCityHeadAndTheRightEmployee() throws Exception {
        PlatformUsers technician=createPlatformUser(RoleType.TECHNICIAN);
        PlatformUsers customer=createPlatformUser(RoleType.CUSTOMER);
        String token=loginPlatform(cityHead);
        String other=loginPlatform(createPlatformUser(RoleType.CITY_HEAD));

        postAs(other,"/platform/service-area",serviceAreaBody(technician)).andExpect(status().isForbidden());
        postAs(token,"/platform/service-area",serviceAreaBody(customer)).andExpect(status().isForbidden());
        postAs(token,"/platform/service-area",serviceAreaBody(technician)).andExpect(status().is2xxSuccessful());
        postAs(token,"/platform/service-area",serviceAreaBody(technician)).andExpect(status().isConflict());
        getAs(other,"/platform/service-area/employee/TECHNICIAN/area/"+areaId).andExpect(status().isForbidden());
    }

    @Test
    void onlyAUserWithTheRoleCanBecomeHead() throws Exception {
        String management=loginPlatform(createPlatformUser(RoleType.MANAGEMENT));
        String body="{\"stateHeadEmail\":\"%s\"}";
        String url="/platform/state/"+stateId+"/assign/state-head";

        patchAs(management,url,body.formatted(createPlatformUser(RoleType.CUSTOMER).getUsername())).andExpect(status().isForbidden());
        patchAs(management,url,body.formatted(createPlatformUser(RoleType.STATE_HEAD).getUsername())).andExpect(status().is2xxSuccessful());
    }

    @Test
    void aCustomerSeesOnlyTheirOwnMetersAndOnlyOfTheirOwnProvider() throws Exception {
        PlatformUsers sales=createPlatformUser(RoleType.SALES);
        Tenant provider=onboardTenant(sales);
        Tenant otherProvider=onboardTenant(sales);
        PlatformUsers customer=createPlatformUser(RoleType.CUSTOMER);
        PlatformUsers neighbour=createPlatformUser(RoleType.CUSTOMER);
        Long ownConnection=addCustomerWithMeter(provider,customer,"M-1");
        addCustomerWithMeter(provider,neighbour,"M-2");
        String token=loginPlatform(customer);

        //the username parameter was trusted before, now it is ignored
        getAs(token,"/platform/customer/meters?tenantId="+provider.getId()+"&username="+neighbour.getUsername())
                .andExpect(status().is2xxSuccessful())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.data[0].customerMeterConnectionId").value(ownConnection));
        getAs(token,"/platform/customer/meters?tenantId="+otherProvider.getId()).andExpect(status().isForbidden());
        getAs(token,"/platform/customer/bills?tenantId="+otherProvider.getId()).andExpect(status().isForbidden());
    }

    @Test
    void technicianCannotUseARequestOfOneTenantInAnother() throws Exception {
        PlatformUsers sales=createPlatformUser(RoleType.SALES);
        Tenant tenantA=onboardTenant(sales);
        Tenant tenantB=onboardTenant(sales);
        PlatformUsers technician=createPlatformUser(RoleType.TECHNICIAN);
        PlatformUsers customer=createPlatformUser(RoleType.CUSTOMER);
        Long connectionInA=addConnection(tenantA,customer);
        Long connectionInB=addConnection(tenantB,customer);
        assertEquals(connectionInA,connectionInB);
        Long requestId=insert("INSERT INTO customer_meter_connection_request(customer_user_id,technician_id,tenant_id,customer_meter_connection_id,request_status) VALUES (?,?,?,?,'ASSIGNED') RETURNING id",
                customer.getId(),technician.getId(),tenantA.getId(),connectionInA);
        String url="/platform/technician/install-meter/connection/"+requestId+"?tenantId=";
        String token=loginPlatform(technician);

        postAs(token,url+tenantB.getId(),"{\"initialReading\":0}").andExpect(status().isForbidden());
        assertEquals(0,count("SELECT count(*) FROM "+tenantB.getSchemaName()+".customer_meter"));

        postAs(token,url+tenantA.getId(),"{\"initialReading\":0}").andExpect(status().is2xxSuccessful());
        assertEquals(1,count("SELECT count(*) FROM "+tenantA.getSchemaName()+".customer_meter"));
    }

    @Test
    void technicianIsAssignedOnlyByTheCityHeadOfTheConnection() throws Exception {
        Tenant tenant=onboardTenant(createPlatformUser(RoleType.SALES));
        PlatformUsers customer=createPlatformUser(RoleType.CUSTOMER);
        Long connectionId=addConnection(tenant,customer);
        PlatformUsers technician=createPlatformUser(RoleType.TECHNICIAN);
        jdbcTemplate.update("INSERT INTO service_area(employee_id,area_id,service_type) VALUES (?,?,'TECHNICIAN')",technician.getId(),areaId);
        String body="""
                {"customerEmail":"%s","customerMeterConnectionId":%d,"technicianId":%d,"tenantId":"%s"}"""
                .formatted(customer.getUsername(),connectionId,technician.getId(),tenant.getId());
        String url="/platform/city-head/assign/technician";

        postAs(loginPlatform(createPlatformUser(RoleType.CITY_HEAD)),url,body).andExpect(status().isForbidden());
        postAs(loginPlatform(cityHead),url,body).andExpect(status().is2xxSuccessful());
    }

    //platform area ids and tenant area ids are unrelated numbers
    @Test
    void cityHeadFindsConnectionsByAreaNameAndNotByAnIdOfAnotherSchema() throws Exception {
        Tenant tenant=onboardTenant(createPlatformUser(RoleType.SALES));
        PlatformUsers customer=createPlatformUser(RoleType.CUSTOMER);
        addConnection(tenant,customer);
        String token=loginPlatform(cityHead);
        String url="/platform/city-head?connectionStatus=PENDING&username="+customer.getUsername()+"&areaId="+areaId+"&tenantId="+tenant.getId();

        getAs(token,url).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1));

        //move the connection to a foreign area that has the same id as the platform area of this city head
        String schema=tenant.getSchemaName();
        jdbcTemplate.update("INSERT INTO "+schema+".tenant_area(id,area_name,city_id) SELECT ?,'Foreign area',max(id) FROM "+schema+".tenant_city ON CONFLICT (id) DO UPDATE SET area_name='Foreign area'",areaId);
        jdbcTemplate.update("UPDATE "+schema+".customer_address SET area_id=?",areaId);

        getAs(token,url).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void billerCannotBillAReadingOfAnotherMeter() throws Exception {
        Tenant tenant=onboardTenant(createPlatformUser(RoleType.SALES));
        PlatformUsers biller=createPlatformUser(RoleType.BILLER);
        jdbcTemplate.update("INSERT INTO service_area(employee_id,area_id,service_type) VALUES (?,?,'BILLER')",biller.getId(),areaId);
        addCustomerWithMeter(tenant,createPlatformUser(RoleType.CUSTOMER),"M-1");
        addCustomerWithMeter(tenant,createPlatformUser(RoleType.CUSTOMER),"M-2");
        Long readingOfSecondMeter=insert("INSERT INTO %1$s.meter_reading(customer_meter_id,previous_reading,current_reading) SELECT id,0,100 FROM %1$s.customer_meter WHERE meter_no='M-2' RETURNING id"
                .formatted(tenant.getSchemaName()));
        String token=loginPlatform(biller);
        String url="/platform/biller/meter/generate-bill?tenantId="+tenant.getId();
        String body="{\"meterNo\":\"%s\",\"meterReadingId\":"+readingOfSecondMeter+"}";

        postAs(token,url,body.formatted("M-1")).andExpect(status().isNotFound());
        postAs(token,url,body.formatted("M-2")).andExpect(status().is2xxSuccessful());
    }

    @Test
    void managementCanCreateATenantInvoice() throws Exception {
        Tenant tenant=onboardTenant(createPlatformUser(RoleType.SALES));
        String token=loginPlatform(createPlatformUser(RoleType.MANAGEMENT));

        postAs(token,"/platform/tenant-billing","{\"tenantId\":\"%s\"}".formatted(tenant.getId())).andExpect(status().isBadRequest());
        postAs(token,"/platform/tenant-billing","""
                {"tenantId":"%s","amount":5000,"dueDate":"2030-01-31T00:00:00"}""".formatted(tenant.getId())).andExpect(status().is2xxSuccessful());
    }

    private String serviceAreaBody(PlatformUsers employee){
        return """
                {"areaId":%d,"employeeEmail":"%s","serviceType":"TECHNICIAN"}""".formatted(areaId,employee.getUsername());
    }

    private Long addCustomerWithMeter(Tenant tenant,PlatformUsers customer,String meterNo){
        Long connectionId=addConnection(tenant,customer);
        jdbcTemplate.update("INSERT INTO master_customer(customer_id,tenant_id) VALUES (?,?)",customer.getId(),tenant.getId());
        jdbcTemplate.update("INSERT INTO %1$s.customer_meter(meter_no,customer_meter_connection_id,customer_id,meter_status,initial_reading) SELECT ?,id,customer_id,'ACTIVE',0 FROM %1$s.customer_meter_connection WHERE id=?"
                .formatted(tenant.getSchemaName()),meterNo,connectionId);
        return connectionId;
    }

    //a connection of the customer in the area that was created in createLocation(). Locations of an earlier call are reused
    private Long addConnection(Tenant tenant,PlatformUsers customer){
        String schema=tenant.getSchemaName();
        Long state=insert("INSERT INTO "+schema+".tenant_state(state_name) VALUES (?) ON CONFLICT (lower(state_name)) DO UPDATE SET state_name=excluded.state_name RETURNING id",nameOf("state",stateId));
        Long district=insert("INSERT INTO "+schema+".tenant_district(district_name,state_id) VALUES (?,?) ON CONFLICT (state_id,lower(district_name)) DO UPDATE SET district_name=excluded.district_name RETURNING id",nameOf("district",districtId),state);
        Long city=insert("INSERT INTO "+schema+".tenant_city(city_name,district_id) VALUES (?,?) ON CONFLICT (district_id,lower(city_name)) DO UPDATE SET city_name=excluded.city_name RETURNING id",nameOf("city",cityId),district);
        Long area=insert("INSERT INTO "+schema+".tenant_area(area_name,city_id) VALUES (?,?) ON CONFLICT (city_id,lower(area_name)) DO UPDATE SET area_name=excluded.area_name RETURNING id",areaName,city);
        Long customerId=insert("INSERT INTO "+schema+".customer(username,customer_name,is_active) VALUES (?,'Name',true) RETURNING id",customer.getUsername());
        Long address=insert("INSERT INTO "+schema+".customer_address(customer_id,state_id,district_id,city_id,area_id,address_line) VALUES (?,?,?,?,?,'Street 1') RETURNING id",
                customerId,state,district,city,area);
        Long meterType=insert("INSERT INTO "+schema+".meter_type(meter_name,fixed_charge,rate_per_unit,photos_interval,photos_required) VALUES ('Single phase',50,8,5,0) ON CONFLICT (lower(meter_name)) DO UPDATE SET meter_name=excluded.meter_name RETURNING id");
        return insert("INSERT INTO "+schema+".customer_meter_connection(customer_id,meter_type_id,customer_address,connection_status) VALUES (?,?,?,'PENDING') RETURNING id",
                customerId,meterType,address);
    }

    private String nameOf(String table,Long id){
        return jdbcTemplate.queryForObject("SELECT "+table+"_name FROM "+table+" WHERE id=?",String.class,id);
    }

    //the city head of another city with the same area name must not get the customers of this one
    @Test
    void anAreaWithTheSameNameInAnotherCityIsADifferentArea() throws Exception {
        PlatformUsers otherCityHead=createPlatformUser(RoleType.CITY_HEAD);
        PlatformUsers otherBiller=createPlatformUser(RoleType.BILLER);
        String cityName=nameOf("city",cityId);
        Long otherDistrict=insert("INSERT INTO district(district_name,state_id,district_head_id) VALUES (?,?,?) RETURNING id",unique("District"),stateId,stateHead.getId());
        Long otherCity=insert("INSERT INTO city(city_name,district_id,city_head_id) VALUES (?,?,?) RETURNING id",cityName,otherDistrict,otherCityHead.getId());
        Long otherArea=insert("INSERT INTO area(area_name,city_id,pincode) VALUES (?,?,'400001') RETURNING id",areaName,otherCity);
        insert("INSERT INTO service_area(employee_id,area_id,service_type) VALUES (?,?,'BILLER') RETURNING id",otherBiller.getId(),otherArea);

        Tenant tenant=onboardTenant(createPlatformUser(RoleType.SALES));
        PlatformUsers customer=createPlatformUser(RoleType.CUSTOMER);
        addCustomerWithMeter(tenant,customer,"M-1");
        String areaUrl="/platform/city-head/area?pageNo=0&connectionStatus=PENDING&areaName="+areaName+"&tenantId="+tenant.getId();
        String cityUrl="/platform/city-head/all?pageNo=0&connectionStatus=PENDING&cityName="+cityName+"&tenantId="+tenant.getId();

        String token=loginPlatform(cityHead);
        getAs(token,areaUrl).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1));
        getAs(token,cityUrl).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1));

        String other=loginPlatform(otherCityHead);
        getAs(other,areaUrl).andExpect(status().isNotFound());
        getAs(other,cityUrl).andExpect(status().isNotFound());

        String biller=loginPlatform(otherBiller);
        getAs(biller,"/platform/biller?areaName="+areaName+"&tenantId="+tenant.getId()).andExpect(status().isNotFound());
        postAs(biller,"/platform/biller/meter/generate-reading?tenantId="+tenant.getId(),"{\"meterNo\":\"M-1\",\"currentReading\":10}").andExpect(status().isNotFound());
    }
}
