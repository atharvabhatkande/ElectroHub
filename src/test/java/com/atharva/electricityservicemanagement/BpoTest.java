package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

//the call centres of a provider. What the staff may do with complaints is tested in ComplaintTest
class BpoTest extends WorkflowTest {
    private TenantLocation tenantLocation;
    private String personnel;

    @BeforeEach
    void createLocation() throws Exception {
        tenantLocation=createTenantLocation(operationalHeadToken,location);
        personnel=createTenantUser(tenant,RoleType.PERSONNEL);
    }

    @Test
    void aStateHasOneCallCentre() throws Exception {
        Long bpoId=createBpo(operationalHeadToken,tenantLocation.stateId());

        postAs(operationalHeadToken,"/tenant/bpo","{\"bpoName\":\"Second\",\"stateId\":%d}".formatted(tenantLocation.stateId())).andExpect(status().isConflict());
        postAs(operationalHeadToken,"/tenant/bpo","{\"bpoName\":\"Second\",\"stateId\":99}").andExpect(status().isNotFound());
        postAs(operationalHeadToken,"/tenant/bpo","{\"bpoName\":\" \"}").andExpect(status().isBadRequest());
        patchAs(operationalHeadToken,"/tenant/bpo/"+bpoId,"{\"bpoName\":\"Pune centre\"}").andExpect(status().isOk());
        getAs(operationalHeadToken,"/tenant/bpo").andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.data[0].bpoName").value("Pune centre")).andExpect(jsonPath("$.data.data[0].active").value(true))
                .andExpect(jsonPath("$.data.data[0].stateName").value(location.state()));
        getAs(loginTenant(tenant,personnel),"/tenant/bpo").andExpect(status().isForbidden());
    }

    @Test
    void staffGetAreasOfTheStateOnly() throws Exception {
        Long bpoId=createBpo(operationalHeadToken,tenantLocation.stateId());
        TenantLocation otherState=createTenantLocation(operationalHeadToken,createPlatformLocation(unique("City"),unique("Area"),cityHead));

        assignAreas(operationalHeadToken,bpoId,tenant,personnel,otherState.areaId()).andExpect(status().isBadRequest());
        assignAreas(operationalHeadToken,bpoId,tenant,personnel,999L).andExpect(status().isNotFound());
        assignAreas(operationalHeadToken,bpoId,tenant,createTenantUser(tenant),tenantLocation.areaId()).andExpect(status().isForbidden());

        //the same list twice, then an empty one
        assignAreas(operationalHeadToken,bpoId,tenant,personnel,tenantLocation.areaId()).andExpect(status().isOk());
        assignAreas(operationalHeadToken,bpoId,tenant,personnel,tenantLocation.areaId()).andExpect(status().isOk());
        getAs(operationalHeadToken,"/tenant/bpo/"+bpoId+"/staff").andExpect(status().isOk()).andExpect(jsonPath("$.data.length()").value(1))
                .andExpect(jsonPath("$.data[0].staff.email").value(personnel)).andExpect(jsonPath("$.data[0].areas[0].areaName").value(location.area()));
        assignAreas(operationalHeadToken,bpoId,tenant,personnel).andExpect(status().isOk());
        getAs(operationalHeadToken,"/tenant/bpo/"+bpoId+"/staff").andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void callCentresOfTwoProvidersAreSeparate() throws Exception {
        Long bpoId=createBpo(operationalHeadToken,tenantLocation.stateId());
        Tenant otherTenant=onboardTenant(sales);
        String otherHead=loginTenant(otherTenant,createTenantUser(otherTenant));

        getAs(otherHead,"/tenant/bpo").andExpect(jsonPath("$.data.totalElements").value(0));
        getAs(otherHead,"/tenant/bpo/"+bpoId+"/staff").andExpect(status().isNotFound());
    }
}
