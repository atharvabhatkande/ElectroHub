package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TenantStaffTest extends IntegrationTest {
    private Tenant tenant;
    private Tenant otherTenant;
    private String head;
    private String headToken;

    @BeforeEach
    void createTenants() throws Exception {
        PlatformUsers sales=createPlatformUser(RoleType.SALES);
        tenant=onboardTenant(sales);
        otherTenant=onboardTenant(sales);
        head=createTenantUser(tenant);
        headToken=loginTenant(tenant,head);
    }

    @Test
    void anInvitedPersonRegistersWithANameAndIsListed() throws Exception {
        String email=unique("asha")+"@electrohub.com";
        String invite="{\"email\":\"%s\",\"role\":\"MANAGER\"}".formatted(email);
        postAs(headToken,"/tenant/invite",invite).andExpect(status().isCreated());
        String code=jdbcTemplate.queryForObject("SELECT code FROM "+tenant.getSchemaName()+".tenant_invitation WHERE email=?",String.class,email);
        getAs(headToken,"/tenant/invite").andExpect(status().isOk()).andExpect(jsonPath("$.data.data[0].status").value("PENDING")).andExpect(jsonPath("$.data.data[0].code").doesNotExist());

        for(String invalidName:new String[]{""," ","A","1234","<b>Asha</b>"}){
            register(registerBody(email,code).replace("Test Person",invalidName)).andExpect(status().isBadRequest());
        }
        register(registerBody(email,code).replace("Test Person","Asha D'Souza-Rao")).andExpect(status().isCreated());
        postAs(headToken,"/tenant/invite",invite).andExpect(status().isConflict());

        getAs(headToken,"/tenant/invite").andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
        getAs(headToken,"/tenant/staff?role=MANAGER&search=d'souza").andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.data[0].fullName").value("Asha D'Souza-Rao")).andExpect(jsonPath("$.data.data[0].enabled").value(true));
        getAs(loginTenant(tenant,email),"/tenant/me").andExpect(jsonPath("$.data.fullName").value("Asha D'Souza-Rao"));
    }

    @Test
    void staffCanBeFilteredAndOnlyByTheOperationalHead() throws Exception {
        String personnel=createTenantUser(tenant,tenantRole("PERSONNEL"));
        createTenantUser(tenant,tenantRole("MANAGER"));
        createTenantUser(otherTenant,tenantRole("PERSONNEL"));

        getAs(headToken,"/tenant/staff").andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(3));
        //a manager also contains the role PERSONNEL, but counts as manager
        getAs(headToken,"/tenant/staff?role=PERSONNEL").andExpect(jsonPath("$.data.totalElements").value(1)).andExpect(jsonPath("$.data.data[0].email").value(personnel));
        getAs(headToken,"/tenant/staff?enabled=false").andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
        getAs(headToken,"/tenant/staff?role=WRONG").andExpect(status().isBadRequest());
        getAs(headToken,"/tenant/staff?name=password").andExpect(status().isBadRequest());
        getAs(headToken,"/tenant/staff/999").andExpect(status().isNotFound());
        getAs(loginTenant(tenant,personnel),"/tenant/staff").andExpect(status().isForbidden());
        getAs(loginPlatform(createPlatformUser(RoleType.MANAGEMENT)),"/tenant/staff").andExpect(status().isForbidden());
    }

    @Test
    void aDisabledAccountStopsWorkingAtOnce() throws Exception {
        String manager=createTenantUser(tenant,tenantRole("MANAGER"));
        String tokens=send(post("/tenant/auth/login").header("X-TENANT-NAME",tenant.getId()),null,loginBody(manager,PASSWORD)).andReturn().getResponse().getContentAsString();
        String accessToken=objectMapper.readTree(tokens).get("data").get("accessToken").asText();
        String refreshBody="{\"refreshToken\":\"%s\"}".formatted(objectMapper.readTree(tokens).get("data").get("refreshToken").asText());
        String url="/tenant/staff/"+idOf(tenant,manager)+"/status";

        patchAs(headToken,url,"{}").andExpect(status().isBadRequest());
        patchAs(headToken,url,"{\"enabled\":false}").andExpect(status().isOk()).andExpect(jsonPath("$.data.enabled").value(false));
        getAs(accessToken,"/tenant/me").andExpect(status().isUnauthorized());
        send(post("/tenant/auth/refresh").header("X-TENANT-NAME",tenant.getId()),null,refreshBody).andExpect(status().isUnauthorized());
        send(post("/tenant/auth/login").header("X-TENANT-NAME",tenant.getId()),null,loginBody(manager,PASSWORD)).andExpect(status().isUnauthorized());

        patchAs(headToken,url,"{\"enabled\":true}").andExpect(status().isOk());
        //the old refresh token stays removed
        send(post("/tenant/auth/refresh").header("X-TENANT-NAME",tenant.getId()),null,refreshBody).andExpect(status().isUnauthorized());
        loginTenant(tenant,manager);
    }

    @Test
    void nobodyCanDisableThemselvesTheirEqualsOrTheirSeniors() throws Exception {
        String poc=createTenantUser(tenant,tenantRole("POC"));
        String manager=createTenantUser(tenant,tenantRole("MANAGER"));
        String body="{\"enabled\":false}";
        for(String person:new String[]{head,createTenantUser(tenant),poc}){
            patchAs(headToken,"/tenant/staff/"+idOf(tenant,person)+"/status",body).andExpect(status().isForbidden());
        }
        patchAs(loginTenant(tenant,manager),"/tenant/staff/"+idOf(tenant,head)+"/status",body).andExpect(status().isForbidden());
        String pocToken=loginTenant(tenant,poc);
        patchAs(pocToken,"/tenant/staff/"+idOf(tenant,poc)+"/status",body).andExpect(status().isForbidden());
        patchAs(pocToken,"/tenant/staff/"+idOf(tenant,head)+"/status",body).andExpect(status().isOk());
    }

    //the ids are equal in both tenants, only the tenant of the token is changed
    @Test
    void anotherTenantIsNeverTouched() throws Exception {
        String manager=createTenantUser(tenant,tenantRole("MANAGER"));
        createTenantUser(otherTenant);
        String otherManager=createTenantUser(otherTenant,tenantRole("MANAGER"));
        Long id=idOf(tenant,manager);
        assertEquals(id,idOf(otherTenant,otherManager));

        getAs(headToken,"/tenant/staff/"+id).andExpect(jsonPath("$.data.email").value(manager));
        patchAs(headToken,"/tenant/staff/"+id+"/status?tenantId="+otherTenant.getId(),"{\"enabled\":false}").andExpect(status().isOk());
        loginTenant(otherTenant,otherManager);
    }

    @Test
    void managementChangesPlatformAccountsButNotAdministrators() throws Exception {
        PlatformUsers manager=createPlatformUser(RoleType.MANAGEMENT);
        PlatformUsers technician=createPlatformUser(RoleType.TECHNICIAN);
        String token=loginPlatform(manager);
        String technicianToken=loginPlatform(technician);
        String body="{\"enabled\":false}";

        for(PlatformUsers person:new PlatformUsers[]{manager,createPlatformUser(RoleType.MANAGEMENT),createPlatformUser(RoleType.SUPER_ADMIN)}){
            patchAs(token,"/platform/staff/"+person.getId()+"/status",body).andExpect(status().isForbidden());
        }
        patchAs(token,"/platform/staff/"+createPlatformUser(RoleType.CUSTOMER).getId()+"/status",body).andExpect(status().isNotFound());
        patchAs(loginPlatform(createPlatformUser(RoleType.CITY_HEAD)),"/platform/staff/"+technician.getId()+"/status",body).andExpect(status().isForbidden());

        patchAs(token,"/platform/staff/"+technician.getId()+"/status",body).andExpect(status().isOk());
        getAs(technicianToken,"/platform/me").andExpect(status().isUnauthorized());
        patchAs(token,"/platform/staff/"+technician.getId()+"/status","{\"enabled\":true}").andExpect(status().isOk());
        getAs(technicianToken,"/platform/me").andExpect(status().isOk());
    }

    @Test
    void existingUsersCanAddTheirName() throws Exception {
        PlatformUsers technician=createPlatformUser(RoleType.TECHNICIAN);
        String token=loginPlatform(technician);
        getAs(token,"/platform/me").andExpect(status().isOk()).andExpect(jsonPath("$.data.fullName").isEmpty());
        patchAs(token,"/platform/me","{\"fullName\":\"Deep Patil\"}").andExpect(status().isOk()).andExpect(jsonPath("$.data.fullName").value("Deep Patil"));
        patchAs(token,"/platform/me","{\"fullName\":\"\"}").andExpect(status().isBadRequest());
        getAs(loginPlatform(createPlatformUser(RoleType.MANAGEMENT)),"/platform/staff/"+technician.getId()).andExpect(jsonPath("$.data.fullName").value("Deep Patil"));

        patchAs(headToken,"/tenant/me","{\"fullName\":\"Siddhi Jaiswal\"}").andExpect(status().isOk());
        getAs(headToken,"/tenant/me").andExpect(jsonPath("$.data.fullName").value("Siddhi Jaiswal")).andExpect(jsonPath("$.data.role").value("OPERATIONAL_HEAD"));
    }

    private ResultActions register(String body) throws Exception {
        return send(post("/tenant/auth/register").header("X-TENANT-NAME",tenant.getId()),null,body);
    }

    private Long idOf(Tenant tenant,String username){
        return insert("SELECT id FROM "+tenant.getSchemaName()+".tenant_users WHERE username=?",username);
    }

    private com.atharva.electricityservicemanagement.tenant.enums.RoleType tenantRole(String role){
        return com.atharva.electricityservicemanagement.tenant.enums.RoleType.valueOf(role);
    }
}
