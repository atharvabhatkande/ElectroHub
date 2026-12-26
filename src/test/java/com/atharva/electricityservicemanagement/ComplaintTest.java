package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ComplaintTest extends WorkflowTest {
    private PlatformUsers customer;
    private String customerToken;
    private String personnelToken;
    private String managerToken;
    private String higherManagerToken;
    private Long meterId;
    private Long complaintId;
    private Long bpoId;
    private String query;

    //a customer with an installed meter and one new complaint
    @BeforeEach
    void createComplaint() throws Exception {
        customer=createPlatformUser(RoleType.CUSTOMER);
        customerToken=loginPlatform(customer);
        query="?tenantId="+tenant.getId();
        meterId=installMeter(tenant,operationalHeadToken,customer);
        complaintId=complain(tenant,customerToken,meterId);
        bpoId=createBpo(operationalHeadToken,1L);
        personnelToken=loginAs(com.atharva.electricityservicemanagement.tenant.enums.RoleType.PERSONNEL);
        managerToken=loginAs(com.atharva.electricityservicemanagement.tenant.enums.RoleType.MANAGER);
        higherManagerToken=loginAs(com.atharva.electricityservicemanagement.tenant.enums.RoleType.HIGHER_MANAGER);
    }

    @Test
    void aComplaintIsAssignedFixedAndResolved() throws Exception {
        getAs(customerToken,"/platform/customer/complaints/"+complaintId+query).andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PENDING"));
        getAs(personnelToken,"/tenant/complaint?status=PENDING").andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1));
        getAs(personnelToken,"/tenant/complaint/"+complaintId+"/technicians").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(1)).andExpect(jsonPath("$.data[0].technicianId").value(technician.getId()));

        assign(personnelToken,technician).andExpect(status().isCreated());
        getAs(technicianToken,"/platform/technician/complaints"+query+"&status=ASSIGNED").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1)).andExpect(jsonPath("$.data.data[0].address.area").value(location.area()));
        work(technicianToken,"IN_PROGRESS").andExpect(status().isOk());
        work(technicianToken,"FIXED").andExpect(status().isOk());
        resolve(personnelToken).andExpect(status().isOk());

        getAs(customerToken,"/platform/customer/complaints/"+complaintId+query).andExpect(jsonPath("$.data.status").value("RESOLVED"))
                .andExpect(jsonPath("$.data.resolvedAt").isNotEmpty()).andExpect(jsonPath("$.data.resolutionNote").value("Customer confirmed"));
        getAs(personnelToken,"/tenant/complaint/"+complaintId).andExpect(jsonPath("$.data.assignments.length()").value(1))
                .andExpect(jsonPath("$.data.assignments[0].completedAt").isNotEmpty()).andExpect(jsonPath("$.data.assignments[0].note").value("Done"));
    }

    @Test
    void wrongStatusChangesAreRefused() throws Exception {
        resolve(personnelToken).andExpect(status().isConflict());
        assign(personnelToken,technician).andExpect(status().isCreated());
        assign(personnelToken,technician).andExpect(status().isConflict());
        escalate(personnelToken).andExpect(status().isConflict());
        resolve(personnelToken).andExpect(status().isConflict());
        work(technicianToken,"RESOLVED").andExpect(status().isBadRequest());
        work(technicianToken,"UNKNOWN").andExpect(status().isBadRequest());
        work(technicianToken,"IN_PROGRESS").andExpect(status().isOk());
        work(technicianToken,"IN_PROGRESS").andExpect(status().isConflict());
        work(technicianToken,"FIXED").andExpect(status().isOk());
        work(technicianToken,"IN_PROGRESS").andExpect(status().isConflict());
        resolve(personnelToken).andExpect(status().isOk());

        //a resolved complaint never changes again
        assign(higherManagerToken,technician).andExpect(status().isConflict());
        escalate(higherManagerToken).andExpect(status().isConflict());
        resolve(higherManagerToken).andExpect(status().isConflict());
        work(technicianToken,"FIXED").andExpect(status().isConflict());
    }

    @Test
    void anEscalatedComplaintIsHandledByTheNextLevel() throws Exception {
        assign(personnelToken,technician).andExpect(status().isCreated());
        work(technicianToken,"FIXED").andExpect(status().isOk());
        escalate(personnelToken).andExpect(status().isOk());

        getAs(managerToken,"/tenant/complaint?handlerRole=MANAGER&status=ESCALATED").andExpect(jsonPath("$.data.totalElements").value(1));
        assign(personnelToken,technician).andExpect(status().isForbidden());
        assign(managerToken,technician).andExpect(status().isCreated());
        work(technicianToken,"FIXED").andExpect(status().isOk());
        resolve(personnelToken).andExpect(status().isForbidden());
        escalate(managerToken).andExpect(status().isOk());

        assign(managerToken,technician).andExpect(status().isForbidden());
        assign(higherManagerToken,technician).andExpect(status().isCreated());
        work(technicianToken,"FIXED").andExpect(status().isOk());
        escalate(higherManagerToken).andExpect(status().isConflict());
        resolve(higherManagerToken).andExpect(status().isOk());
        getAs(managerToken,"/tenant/complaint/"+complaintId).andExpect(jsonPath("$.data.assignments.length()").value(3));
    }

    @Test
    void reassigningTakesTheWorkAwayFromTheFirstTechnician() throws Exception {
        PlatformUsers second=createPlatformUser(RoleType.TECHNICIAN);
        addServiceArea(second,location);
        assign(personnelToken,technician).andExpect(status().isCreated());
        work(technicianToken,"IN_PROGRESS").andExpect(status().isOk());
        assign(personnelToken,second).andExpect(status().isCreated());

        work(technicianToken,"FIXED").andExpect(status().isForbidden());
        getAs(technicianToken,"/platform/technician/complaints"+query).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
        work(loginPlatform(second),"FIXED").andExpect(status().isOk());
        getAs(personnelToken,"/tenant/complaint/"+complaintId).andExpect(jsonPath("$.data.assignments.length()").value(2))
                .andExpect(jsonPath("$.data.assignments[0].completedAt").isEmpty()).andExpect(jsonPath("$.data.assignments[1].completedAt").isNotEmpty());
    }

    @Test
    void onlyAnActiveTechnicianOfTheAreaCanBeAssigned() throws Exception {
        //an area with the same name in another city is a different area
        PlatformUsers otherCity=createPlatformUser(RoleType.TECHNICIAN);
        addServiceArea(otherCity,createPlatformLocation(location.city(),location.area(),createPlatformUser(RoleType.CITY_HEAD)));
        PlatformUsers disabled=createPlatformUser(RoleType.TECHNICIAN);
        addServiceArea(disabled,location);
        jdbcTemplate.update("UPDATE platform_users SET is_enabled=false WHERE id=?",disabled.getId());
        PlatformUsers biller=createPlatformUser(RoleType.BILLER);
        jdbcTemplate.update("INSERT INTO service_area(employee_id,area_id,service_type) VALUES (?,?,'BILLER')",biller.getId(),location.platformAreaId());

        for(PlatformUsers person:List.of(otherCity,disabled,biller,customer)){
            assign(personnelToken,person).andExpect(status().isForbidden());
        }
        getAs(personnelToken,"/tenant/complaint/"+complaintId+"/technicians").andExpect(jsonPath("$.data.length()").value(1));
        assertEquals(0,count("SELECT count(*) FROM "+tenant.getSchemaName()+".complaint_assignment"));
    }

    @Test
    void customersUseOnlyTheirOwnMetersAndComplaints() throws Exception {
        PlatformUsers neighbour=createPlatformUser(RoleType.CUSTOMER);
        String neighbourToken=loginPlatform(neighbour);
        TenantLocation tenantLocation=new TenantLocation(1L,1L,1L,1L);
        onboardCustomer(crmToken,neighbour,"Neighbour",tenant,tenantLocation);
        String url="/platform/customer/complaints";

        postAs(neighbourToken,url+query,complaintBody(meterId)).andExpect(status().isNotFound());
        getAs(neighbourToken,url+"/"+complaintId+query).andExpect(status().isForbidden());
        getAs(neighbourToken,url+query).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
        getAs(customerToken,url+query).andExpect(jsonPath("$.data.totalElements").value(1));
        postAs(customerToken,url+query,"{\"customerMeterId\":"+meterId+",\"description\":\" \"}").andExpect(status().isBadRequest());
        getAs(customerToken,url+"/999"+query).andExpect(status().isNotFound());
        //only staff of the provider may handle complaints
        assign(customerToken,technician).andExpect(status().isForbidden());
        assign(crmToken,technician).andExpect(status().isForbidden());
        getAs(null,"/tenant/complaint").andExpect(status().isUnauthorized());
    }

    @Test
    void callCentreStaffHandleOnlyTheirAreas() throws Exception {
        Location second=new Location(location.state(),location.district(),location.city(),unique("Second"),location.platformCityId(),null);
        Long secondArea=readId(postAs(operationalHeadToken,"/tenant/area","{\"areaName\":\"%s\",\"pincode\":\"411002\",\"cityId\":1}".formatted(second.area())).andExpect(status().isCreated()));
        String username=createTenantUser(tenant,com.atharva.electricityservicemanagement.tenant.enums.RoleType.PERSONNEL);
        String token=loginTenant(tenant,username);
        String url="/tenant/complaint";

        //nobody assigned this person yet, then only another area
        getAs(token,url).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
        assignAreas(operationalHeadToken,bpoId,tenant,username,secondArea).andExpect(status().isOk());
        getAs(token,url).andExpect(jsonPath("$.data.totalElements").value(0));
        getAs(token,url+"/"+complaintId).andExpect(status().isForbidden());
        getAs(token,url+"/"+complaintId+"/technicians").andExpect(status().isForbidden());
        assign(token,technician).andExpect(status().isForbidden());
        escalate(token).andExpect(status().isForbidden());
        getAs(token,"/tenant/me").andExpect(jsonPath("$.data.locations[0].name").value(second.area()));

        //the area of the complaint
        assignAreas(operationalHeadToken,bpoId,tenant,username,1L,secondArea).andExpect(status().isOk());
        getAs(token,url).andExpect(jsonPath("$.data.totalElements").value(1));
        getAs(token,url+"/"+complaintId).andExpect(status().isOk());

        //a closed call centre handles nothing, but the operational head still sees everything
        patchAs(operationalHeadToken,"/tenant/bpo/"+bpoId,"{\"active\":false}").andExpect(status().isOk());
        getAs(token,url).andExpect(jsonPath("$.data.totalElements").value(0));
        getAs(token,url+"/"+complaintId).andExpect(status().isForbidden());
        getAs(operationalHeadToken,url).andExpect(jsonPath("$.data.totalElements").value(1));
        assign(operationalHeadToken,technician).andExpect(status().isCreated());
    }

    //both tenants have a complaint with id 1, and the technician works for both
    @Test
    void complaintsOfTwoProvidersNeverMix() throws Exception {
        Tenant otherTenant=onboardTenant(sales);
        String otherHeadToken=loginTenant(otherTenant,createTenantUser(otherTenant));
        PlatformUsers otherCustomer=createPlatformUser(RoleType.CUSTOMER);
        Long otherMeter=installMeter(otherTenant,otherHeadToken,otherCustomer);
        assertEquals(complaintId,complain(otherTenant,loginPlatform(otherCustomer),otherMeter));

        assign(personnelToken,technician).andExpect(status().isCreated());
        patchAs(technicianToken,"/platform/technician/complaints/"+complaintId+"?tenantId="+otherTenant.getId(),"{\"status\":\"FIXED\"}").andExpect(status().isForbidden());
        getAs(otherHeadToken,"/tenant/complaint/"+complaintId+query).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.complaint.status").value("PENDING")).andExpect(jsonPath("$.data.assignments").isEmpty());
        getAs(customerToken,"/platform/customer/complaints/"+complaintId+"?tenantId="+otherTenant.getId()).andExpect(status().isForbidden());
        postAs(customerToken,"/platform/customer/complaints?tenantId="+otherTenant.getId(),complaintBody(otherMeter)).andExpect(status().isForbidden());
    }

    @Test
    void twoStaffMembersCannotAssignAtTheSameMoment() throws Exception {
        try(ExecutorService threads=Executors.newFixedThreadPool(8)){
            Callable<Integer> request=()->assign(personnelToken,technician).andReturn().getResponse().getStatus();
            List<Integer> results=threads.invokeAll(Collections.nCopies(8,request)).stream().map(future->{
                try{
                    return future.get();
                }catch (Exception e){
                    throw new IllegalStateException(e);
                }
            }).sorted().toList();
            assertEquals(List.of(201,409,409,409,409,409,409,409),results);
        }
        assertEquals(1,count("SELECT count(*) FROM "+tenant.getSchemaName()+".complaint_assignment"));
    }

    //---------- steps

    private String loginAs(com.atharva.electricityservicemanagement.tenant.enums.RoleType role) throws Exception {
        String username=createTenantUser(tenant,role);
        assignAreas(operationalHeadToken,bpoId,tenant,username,1L).andExpect(status().isOk());
        return loginTenant(tenant,username);
    }

    private Long installMeter(Tenant provider,String headToken,PlatformUsers customer) throws Exception {
        Long customerId=onboardCustomer(crmToken,customer,"Atharva Bhatkande",provider,createTenantLocation(headToken,location));
        return installMeter(provider,customer,createConnection(crmToken,provider,headToken,customer,customerId),0);
    }

    private Long complain(Tenant provider,String token,Long customerMeterId) throws Exception {
        return readId(postAs(token,"/platform/customer/complaints?tenantId="+provider.getId(),complaintBody(customerMeterId)).andExpect(status().isCreated()));
    }

    private String complaintBody(Long customerMeterId){
        return "{\"customerMeterId\":%d,\"description\":\"No power since morning\"}".formatted(customerMeterId);
    }

    private ResultActions assign(String token,PlatformUsers person) throws Exception {
        return postAs(token,"/tenant/complaint/"+complaintId+"/assign","{\"technicianId\":"+person.getId()+"}");
    }

    private ResultActions escalate(String token) throws Exception {
        return patchAs(token,"/tenant/complaint/"+complaintId+"/escalate",null);
    }

    private ResultActions resolve(String token) throws Exception {
        return patchAs(token,"/tenant/complaint/"+complaintId+"/resolve","{\"resolutionNote\":\"Customer confirmed\"}");
    }

    private ResultActions work(String token,String status) throws Exception {
        return patchAs(token,"/platform/technician/complaints/"+complaintId+query,"{\"status\":\"%s\",\"note\":\"Done\"}".formatted(status));
    }
}
