package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TenantGeographyTest extends IntegrationTest {
    private String token;
    private Long stateId;

    @BeforeEach
    void createState() throws Exception {
        Tenant tenant=onboardTenant(createPlatformUser(RoleType.SALES));
        token=loginTenant(tenant,createTenantUser(tenant));
        stateId=readId(postAs(token,"/tenant/state","{\"stateName\":\"Maharashtra\"}").andExpect(status().isCreated()));
    }

    @Test
    void emptyListsReturn200() throws Exception {
        getAs(token,"/tenant/district/state/"+stateId+"/page/0").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.stateName").value("Maharashtra")).andExpect(jsonPath("$.data.districts").isEmpty());
        getAs(token,"/tenant/city/state/"+stateId+"/page/0").andExpect(status().isOk()).andExpect(jsonPath("$.data.districts").isEmpty());
        getAs(token,"/tenant/area/state/"+stateId+"/page/0").andExpect(status().isOk()).andExpect(jsonPath("$.data.districts").isEmpty());
        Long districtId=addDistrict("Pune");
        getAs(token,"/tenant/city/district/"+districtId+"/page/0").andExpect(status().isOk()).andExpect(jsonPath("$.data.cities").isEmpty());
        getAs(token,"/tenant/area/district/"+districtId+"/page/0").andExpect(status().isOk()).andExpect(jsonPath("$.data.cities").isEmpty());
        getAs(token,"/tenant/area/city/"+addCity("Pune",districtId)+"/page/0").andExpect(status().isOk()).andExpect(jsonPath("$.data.areas").isEmpty());
        for(String url:new String[]{"/tenant/area/page/0","/tenant/meter-type/page/0","/tenant/customer","/tenant/complaint","/tenant/invite"}){
            getAs(token,url).andExpect(status().isOk());
        }
        getAs(token,"/tenant/district/state/999/page/0").andExpect(status().isNotFound());
        getAs(token,"/tenant/state/page/-1").andExpect(status().isBadRequest());
        getAs(token,"/tenant/state/page/0").andExpect(jsonPath("$.data[0].stateId").value(stateId));
    }

    @Test
    void namesAreUniqueInsideTheirParentOnly() throws Exception {
        Long pune=addCity("Pune",addDistrict("Pune"));
        Long mumbai=addCity("Mumbai",addDistrict("Mumbai"));
        addArea("Shivaji Nagar",pune).andExpect(status().isCreated());
        addArea("Shivaji Nagar",mumbai).andExpect(status().isCreated());
        addArea("shivaji nagar",pune).andExpect(status().isConflict());
        addArea("Kothrud",999L).andExpect(status().isNotFound());
        postAs(token,"/tenant/state","{\"stateName\":\"MAHARASHTRA\"}").andExpect(status().isConflict());
    }

    @Test
    void allCitiesOfAStateAreListed() throws Exception {
        for(int i=1;i<=7;i++){
            addCity("City"+i,addDistrict("District"+i));
        }
        getAs(token,"/tenant/city/state/"+stateId+"/page/0?size=10").andExpect(status().isOk()).andExpect(jsonPath("$.data.districts.length()").value(7));
        getAs(token,"/tenant/city/state/"+stateId+"/page/1").andExpect(status().isOk()).andExpect(jsonPath("$.data.districts.length()").value(2));
    }

    private Long addDistrict(String name) throws Exception {
        return readId(postAs(token,"/tenant/district","{\"districtName\":\"%s\",\"stateId\":%d}".formatted(name,stateId)).andExpect(status().isCreated()));
    }

    private Long addCity(String name,Long districtId) throws Exception {
        return readId(postAs(token,"/tenant/city","{\"cityName\":\"%s\",\"districtId\":%d}".formatted(name,districtId)).andExpect(status().isCreated()));
    }

    private ResultActions addArea(String name,Long cityId) throws Exception {
        return postAs(token,"/tenant/area","{\"areaName\":\"%s\",\"pincode\":\"411001\",\"cityId\":%d}".formatted(name,cityId));
    }
}
