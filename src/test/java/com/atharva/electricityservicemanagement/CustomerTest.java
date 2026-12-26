package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CustomerTest extends WorkflowTest {
    private TenantLocation tenantLocation;
    private PlatformUsers customer;
    private Long customerId;
    private String query;

    @BeforeEach
    void createCustomer() throws Exception {
        tenantLocation=createTenantLocation(operationalHeadToken,location);
        customer=createPlatformUser(RoleType.CUSTOMER);
        customerId=onboardCustomer(crmToken,customer,"Atharva Bhatkande",tenant,tenantLocation);
        query="?tenantId="+tenant.getId();
    }

    @Test
    void anAgentFindsLocationIdsAndRegistersACustomer() throws Exception {
        getAs(crmToken,"/platform/providers?size=100").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.data[?(@.tenantId=='"+tenant.getId()+"')].providerName").value(tenant.getProviderName()));
        getAs(crmToken,"/platform/crm/tenant/locations"+query+"&search="+location.area().toLowerCase()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.data[0].areaId").value(tenantLocation.areaId()))
                .andExpect(jsonPath("$.data.data[0].stateId").value(tenantLocation.stateId()));

        getAs(crmToken,"/platform/crm/customer/"+customerId+query).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.customerName").value("Atharva Bhatkande"))
                .andExpect(jsonPath("$.data.mobileNo").value("9876543210"))
                .andExpect(jsonPath("$.data.active").value(true))
                .andExpect(jsonPath("$.data.addresses[0].city").value(location.city()))
                .andExpect(jsonPath("$.data.connections").isEmpty());
        assertEquals(1,count("SELECT count(*) FROM master_customer WHERE customer_id=? AND tenant_id=? AND added_by=?",customer.getId(),tenant.getId(),crmAgent.getId()));
    }

    @Test
    void registrationIsRefusedForInvalidData() throws Exception {
        String url="/platform/crm/customer/on-board";
        PlatformUsers other=createPlatformUser(RoleType.CUSTOMER);

        postAs(crmToken,url,customerBody(customer,"Again",tenant,tenantLocation)).andExpect(status().isConflict());
        postAs(crmToken,url,customerBody(createPlatformUser(RoleType.BILLER),"Name",tenant,tenantLocation)).andExpect(status().isForbidden());
        postAs(crmToken,url,customerBody(other,"Name",tenant,tenantLocation).replace("9876543210","12ab")).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorResponseList[0].field").value("mobileNo"));
        TenantLocation wrongState=new TenantLocation(999L,tenantLocation.districtId(),tenantLocation.cityId(),tenantLocation.areaId());
        postAs(crmToken,url,customerBody(other,"Name",tenant,wrongState)).andExpect(status().isBadRequest());
        TenantLocation unknownArea=new TenantLocation(tenantLocation.stateId(),tenantLocation.districtId(),tenantLocation.cityId(),999L);
        postAs(crmToken,url,customerBody(other,"Name",tenant,unknownArea)).andExpect(status().isNotFound());
        assertEquals(1,count("SELECT count(*) FROM "+tenant.getSchemaName()+".customer"));
    }

    //the link in the public schema is saved last. Here it fails, because it already exists
    @Test
    void aFailedRegistrationLeavesNothingBehind() throws Exception {
        PlatformUsers other=createPlatformUser(RoleType.CUSTOMER);
        jdbcTemplate.update("INSERT INTO master_customer(customer_id,tenant_id) VALUES (?,?)",other.getId(),tenant.getId());

        postAs(crmToken,"/platform/crm/customer/on-board",customerBody(other,"Name",tenant,tenantLocation)).andExpect(status().isConflict());

        assertEquals(0,count("SELECT count(*) FROM "+tenant.getSchemaName()+".customer WHERE username=?",other.getUsername()));
        assertEquals(1,count("SELECT count(*) FROM "+tenant.getSchemaName()+".customer_address"));
    }

    @Test
    void customersCanBeSearchedFilteredAndPaged() throws Exception {
        onboardCustomer(crmToken,createPlatformUser(RoleType.CUSTOMER),"Swapnil Patil",tenant,tenantLocation);
        String url="/platform/crm/customer"+query;

        getAs(crmToken,url+"&size=1&name=name&sortDirection=asc").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(2)).andExpect(jsonPath("$.data.data.length()").value(1))
                .andExpect(jsonPath("$.data.data[0].customerName").value("Atharva Bhatkande"));
        getAs(crmToken,url+"&search=SWAPNIL").andExpect(jsonPath("$.data.totalElements").value(1));
        getAs(crmToken,url+"&areaId="+tenantLocation.areaId()).andExpect(jsonPath("$.data.totalElements").value(2));
        getAs(crmToken,url+"&cityId=999").andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
        getAs(crmToken,url+"&size=0").andExpect(status().isBadRequest());
        getAs(crmToken,url+"&name=mobileNo").andExpect(status().isBadRequest());
        getAs(operationalHeadToken,"/tenant/customer?search=atharva").andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1));
    }

    @Test
    void eachPlatformUserSeesOnlyPermittedCustomers() throws Exception {
        String list="/platform/crm/customer"+query;
        String details="/platform/crm/customer/"+customerId+query;
        String change="{\"customerName\":\"Changed\",\"mobileNo\":\"9000000000\"}";

        //the head of the city and management
        for(String token:new String[]{cityHeadToken,loginPlatform(createPlatformUser(RoleType.MANAGEMENT)),loginPlatform(sales)}){
            getAs(token,list).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1));
            getAs(token,details).andExpect(status().isOk());
        }
        //another agent and the head of another city with the same name
        PlatformUsers otherHead=createPlatformUser(RoleType.CITY_HEAD);
        createPlatformLocation(location.city(),location.area(),otherHead);
        for(PlatformUsers other:new PlatformUsers[]{createPlatformUser(RoleType.CRM_AGENT),otherHead}){
            String token=loginPlatform(other);
            getAs(token,list).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
            getAs(token,details).andExpect(status().isForbidden());
            patchAs(token,details,change).andExpect(status().isForbidden());
            postAs(token,"/platform/crm/meter-connection","""
                    {"tenantId":"%s","customerEmail":"%s","meterTypeId":1,"addressId":1}""".formatted(tenant.getId(),customer.getUsername())).andExpect(status().isForbidden());
        }
        //a sales person without this provider, and a technician
        getAs(loginPlatform(createPlatformUser(RoleType.SALES)),list).andExpect(status().isForbidden());
        getAs(technicianToken,list).andExpect(status().isForbidden());

        patchAs(crmToken,details,change).andExpect(status().isOk());
        getAs(crmToken,details).andExpect(jsonPath("$.data.customerName").value("Changed")).andExpect(jsonPath("$.data.mobileNo").value("9000000000"));
    }

    //both tenants have a customer with id 1
    @Test
    void customersOfAnotherProviderStayHidden() throws Exception {
        Tenant otherTenant=onboardTenant(sales);
        String otherTenantToken=loginTenant(otherTenant,createTenantUser(otherTenant));
        PlatformUsers otherCustomer=createPlatformUser(RoleType.CUSTOMER);
        Long otherId=onboardCustomer(crmToken,otherCustomer,"Other Person",otherTenant,createTenantLocation(otherTenantToken,location));
        assertEquals(customerId,otherId);

        getAs(otherTenantToken,"/tenant/customer/"+customerId+query).andExpect(status().isOk()).andExpect(jsonPath("$.data.customerName").value("Other Person"));
        getAs(otherTenantToken,"/tenant/customer?search=atharva").andExpect(jsonPath("$.data.totalElements").value(0));

        String customerToken=loginPlatform(customer);
        getAs(customerToken,"/platform/customer/profile"+query).andExpect(status().isOk()).andExpect(jsonPath("$.data.customerName").value("Atharva Bhatkande"));
        getAs(customerToken,"/platform/customer/profile?tenantId="+otherTenant.getId()).andExpect(status().isForbidden());
        getAs(customerToken,"/platform/crm/customer"+query).andExpect(status().isForbidden());
        getAs(customerToken,"/tenant/customer").andExpect(status().isForbidden());
        getAs(customerToken,"/platform/providers").andExpect(jsonPath("$.data.totalElements").value(1)).andExpect(jsonPath("$.data.data[0].tenantId").value(tenant.getId()));
    }

    @Test
    void theInstallationIsAssignedReassignedAndCompleted() throws Exception {
        Long connectionId=createConnection(crmToken,tenant,operationalHeadToken,customer,customerId);
        PlatformUsers second=createPlatformUser(RoleType.TECHNICIAN);
        PlatformUsers elsewhere=createPlatformUser(RoleType.TECHNICIAN);
        addServiceArea(second,location);
        String url="/platform/city-head/assign/technician";

        postAs(cityHeadToken,url,connectionRequestBody(tenant,customer,connectionId,elsewhere)).andExpect(status().isForbidden());
        Long requestId=readId(postAs(cityHeadToken,url,connectionRequestBody(tenant,customer,connectionId,technician)).andExpect(status().isCreated()));
        postAs(cityHeadToken,url,connectionRequestBody(tenant,customer,connectionId,technician)).andExpect(status().isConflict());
        patchAs(cityHeadToken,url,connectionRequestBody(tenant,customer,connectionId,technician)).andExpect(status().isConflict());
        patchAs(cityHeadToken,url,connectionRequestBody(tenant,customer,connectionId,second)).andExpect(status().isOk());

        String install="/platform/technician/install-meter/connection/"+requestId+query;
        postAs(technicianToken,install,installationBody(125)).andExpect(status().isForbidden());
        postAs(loginPlatform(second),install,"{}").andExpect(status().isBadRequest());
        postAs(loginPlatform(second),install,"{\"initialReading\":-1}").andExpect(status().isBadRequest());
        postAs(loginPlatform(second),install,installationBody(125)).andExpect(status().isCreated()).andExpect(jsonPath("$.data.id").isNumber());
        postAs(loginPlatform(second),install,installationBody(125)).andExpect(status().isConflict());

        getAs(cityHeadToken,"/platform/city-head/assigned"+query).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.data[0].requestStatus").value("COMPLETED")).andExpect(jsonPath("$.data.data[0].completedAt").isNotEmpty());
        patchAs(cityHeadToken,url,connectionRequestBody(tenant,customer,connectionId,technician)).andExpect(status().isConflict());
        getAs(loginPlatform(customer),"/platform/customer/profile"+query)
                .andExpect(jsonPath("$.data.connections[0].connectionStatus").value("INSTALLED")).andExpect(jsonPath("$.data.connections[0].meterNo").isNotEmpty());
        //a head sees the work of their own technicians only
        getAs(cityHeadToken,"/platform/technician/"+second.getId()+query).andExpect(status().isOk());
        getAs(cityHeadToken,"/platform/technician/"+elsewhere.getId()+query).andExpect(status().isForbidden());
    }

    @Test
    void wrongConnectionStatusIsABadRequest() throws Exception {
        getAs(cityHeadToken,"/platform/city-head/area"+query+"&pageNo=0&connectionStatus=WRONG&areaName="+location.area()).andExpect(status().isBadRequest());
    }
}
