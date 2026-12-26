package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

//both tenants have a state with id 1, so a mix-up of schemas shows the wrong name
class TenantIsolationTest extends IntegrationTest {
    private Tenant tenantA;
    private Tenant tenantB;
    private String tokenA;
    private String tokenB;

    @BeforeEach
    void createTwoTenants() throws Exception {
        PlatformUsers sales=createPlatformUser(RoleType.SALES);
        tenantA=onboardTenant(sales);
        tenantB=onboardTenant(sales);
        addState(tenantA,"StateOfA");
        addState(tenantB,"StateOfB");
        tokenA=loginTenant(tenantA,createTenantUser(tenantA));
        tokenB=loginTenant(tenantB,createTenantUser(tenantB));
    }

    private void addState(Tenant tenant,String name){
        jdbcTemplate.update("INSERT INTO "+tenant.getSchemaName()+".tenant_state(state_name) VALUES (?)",name);
    }

    private String readState(String token) throws Exception {
        return getAs(token,"/tenant/state/1").andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
    }

    @Test
    void eachTenantSeesOnlyItsOwnData() throws Exception {
        assertTrue(readState(tokenA).contains("StateOfA"));
        assertTrue(readState(tokenB).contains("StateOfB"));
    }

    @Test
    void theHeaderCannotMoveALoggedInUserToAnotherTenant() throws Exception {
        String response=send(get("/tenant/state/1").header("X-TENANT-NAME",tenantB.getId()),tokenA,null)
                .andReturn().getResponse().getContentAsString();

        assertTrue(response.contains("StateOfA"));
        assertFalse(response.contains("StateOfB"));
    }

    @Test
    void aUserOfOneTenantCannotLogInToAnother() throws Exception {
        String userOfA=createTenantUser(tenantA);

        send(post("/tenant/auth/login").header("X-TENANT-NAME",tenantB.getId()),null,loginBody(userOfA,PASSWORD))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void aTenantUserCannotOpenPlatformEndpoints() throws Exception {
        getAs(tokenA,"/platform/tenant/page/0").andExpect(status().isForbidden());
    }

    @Test
    void unknownTenantIsRejected() throws Exception {
        for(String tenantId:List.of("unknown","public",tenantA.getSchemaName())){
            send(post("/tenant/auth/login").header("X-TENANT-NAME",tenantId),null,loginBody("a@electrohub.com",PASSWORD))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void inactiveTenantIsRejectedEvenWithAnOldToken() throws Exception {
        String user=createTenantUser(tenantA);
        jdbcTemplate.update("UPDATE tenant SET is_active=false WHERE id=?",tenantA.getId());

        getAs(tokenA,"/tenant/state/1").andExpect(status().isUnauthorized());
        send(post("/tenant/auth/login").header("X-TENANT-NAME",tenantA.getId()),null,loginBody(user,PASSWORD)).andExpect(status().isUnauthorized());
        getAs(tokenB,"/tenant/state/1").andExpect(status().isOk());
    }

    @Test
    void renamingAProviderKeepsItsData() throws Exception {
        String management=loginPlatform(createPlatformUser(RoleType.MANAGEMENT));
        patchAs(management,"/platform/tenant/"+tenantA.getId(),"{\"providerName\":\"%s\"}".formatted(unique("Renamed")))
                .andExpect(status().is2xxSuccessful());

        assertTrue(readState(tokenA).contains("StateOfA"));
    }

    @Test
    void tenantContextIsEmptyAfterEveryRequest() throws Exception {
        //MockMvc handles the request in the thread of this test, so we can look at its ThreadLocal
        readState(tokenA);
        assertNull(TenantContext.getCurrentTenant());
        assertNull(TenantContext.getCurrentSchema());

        getAs(tokenA,"/tenant/state/999999").andExpect(status().isNotFound());
        assertNull(TenantContext.getCurrentSchema());

        getAs("bad-token","/tenant/state/1").andExpect(status().isUnauthorized());
        assertNull(TenantContext.getCurrentSchema());
    }

    @Test
    void parallelRequestsOfTwoTenantsNeverMix() throws Exception {
        try(ExecutorService threads=Executors.newFixedThreadPool(16)){
            List<Future<String>> responses=new ArrayList<>();
            for(int i=0;i<200;i++){
                String token=i%2==0 ? tokenA : tokenB;
                responses.add(threads.submit(()->readState(token)));
            }
            for(int i=0;i<200;i++){
                String expected=i%2==0 ? "StateOfA" : "StateOfB";
                assertTrue(responses.get(i).get().contains(expected),"request "+i+" saw the data of another tenant");
            }
        }
    }
}
