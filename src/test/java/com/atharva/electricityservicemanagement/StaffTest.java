package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The current user, the staff list and who may see whom. */
class StaffTest extends IntegrationTest {
    private PlatformUsers stateHead;
    private PlatformUsers districtHead;
    private PlatformUsers cityHead;
    private PlatformUsers technician;
    private PlatformUsers otherCityHead;
    private Long stateId;
    private Long cityId;

    //one state with a complete team, and a city head who works somewhere else
    @BeforeEach
    void createTeam(){
        stateHead=createPlatformUser(RoleType.STATE_HEAD);
        districtHead=createPlatformUser(RoleType.DISTRICT_HEAD);
        cityHead=createPlatformUser(RoleType.CITY_HEAD);
        technician=createPlatformUser(RoleType.TECHNICIAN);
        otherCityHead=createPlatformUser(RoleType.CITY_HEAD);
        stateId=insert("INSERT INTO state(state_name,state_head_id) VALUES (?,?) RETURNING id",unique("State"),stateHead.getId());
        Long districtId=insert("INSERT INTO district(district_name,state_id,district_head_id) VALUES (?,?,?) RETURNING id",unique("District"),stateId,districtHead.getId());
        cityId=insert("INSERT INTO city(city_name,district_id,city_head_id) VALUES (?,?,?) RETURNING id",unique("City"),districtId,cityHead.getId());
        Long areaId=insert("INSERT INTO area(area_name,city_id) VALUES (?,?) RETURNING id",unique("Area"),cityId);
        insert("INSERT INTO service_area(employee_id,area_id,service_type) VALUES (?,?,'TECHNICIAN') RETURNING id",technician.getId(),areaId);
    }

    @Test
    void currentPlatformUserHasRoleAndLocationsButNoSecrets() throws Exception {
        getAs(loginPlatform(cityHead),"/platform/me").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.id").value(cityHead.getId()))
                .andExpect(jsonPath("$.data.email").value(cityHead.getUsername()))
                .andExpect(jsonPath("$.data.role").value("CITY_HEAD"))
                .andExpect(jsonPath("$.data.enabled").value(true))
                .andExpect(jsonPath("$.data.locations.length()").value(1))
                .andExpect(jsonPath("$.data.locations[0].type").value("CITY"))
                .andExpect(jsonPath("$.data.locations[0].id").value(cityId))
                .andExpect(content().string(not(containsString("password"))))
                .andExpect(content().string(not(containsString("oken"))));
        getAs(loginPlatform(technician),"/platform/me").andExpect(status().isOk()).andExpect(jsonPath("$.data.locations[0].type").value("AREA"));
        getAs(loginPlatform(createPlatformUser(RoleType.SUPER_ADMIN)),"/platform/me").andExpect(status().isOk());
        getAs(loginPlatform(createPlatformUser(RoleType.CUSTOMER)),"/platform/me").andExpect(status().isOk()).andExpect(jsonPath("$.data.role").value("CUSTOMER"));
        getAs(null,"/platform/me").andExpect(status().isUnauthorized());
    }

    @Test
    void currentTenantUserHasTheProviderOfTheToken() throws Exception {
        Tenant tenant=onboardTenant(createPlatformUser(RoleType.SALES));
        String username=createTenantUser(tenant);
        String token=loginTenant(tenant,username);

        getAs(token,"/tenant/me").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.email").value(username))
                .andExpect(jsonPath("$.data.role").value("OPERATIONAL_HEAD"))
                .andExpect(jsonPath("$.data.tenantId").value(tenant.getId()))
                .andExpect(jsonPath("$.data.providerName").value(tenant.getProviderName()))
                .andExpect(content().string(not(containsString("password"))));
        getAs(token,"/platform/me").andExpect(status().isForbidden());
        getAs(loginPlatform(stateHead),"/tenant/me").andExpect(status().isForbidden());
    }

    @Test
    void everyHeadSeesOnlyTheStaffOfTheirOwnLocations() throws Exception {
        String url="/platform/staff?size=50";
        getAs(loginPlatform(stateHead),url).andExpect(status().isOk()).andExpect(jsonPath("$.data.data[*].email",
                containsInAnyOrder(stateHead.getUsername(),districtHead.getUsername(),cityHead.getUsername(),technician.getUsername())));
        getAs(loginPlatform(districtHead),url).andExpect(jsonPath("$.data.data[*].email",
                containsInAnyOrder(districtHead.getUsername(),cityHead.getUsername(),technician.getUsername())));
        getAs(loginPlatform(cityHead),url).andExpect(jsonPath("$.data.data[*].email",
                containsInAnyOrder(cityHead.getUsername(),technician.getUsername())));
        getAs(loginPlatform(otherCityHead),url).andExpect(jsonPath("$.data.data[*].email",containsInAnyOrder(otherCityHead.getUsername())));
        //a filter cannot open a foreign location
        getAs(loginPlatform(otherCityHead),url+"&cityId="+cityId).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
    }

    @Test
    void salesAndFieldStaffCannotSeeStaff() throws Exception {
        for(RoleType role:new RoleType[]{RoleType.SALES,RoleType.CRM_AGENT,RoleType.TECHNICIAN,RoleType.CUSTOMER}){
            String token=loginPlatform(createPlatformUser(role));
            getAs(token,"/platform/staff").andExpect(status().isForbidden());
            getAs(token,"/platform/staff/"+technician.getId()).andExpect(status().isForbidden());
        }
    }

    @Test
    void managementCanFilterByRoleAndLocation() throws Exception {
        String management=loginPlatform(createPlatformUser(RoleType.MANAGEMENT));
        PlatformUsers customer=createPlatformUser(RoleType.CUSTOMER);

        getAs(management,"/platform/staff?size=50&stateId="+stateId).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(4));
        getAs(management,"/platform/staff?size=50&cityId="+cityId).andExpect(jsonPath("$.data.totalElements").value(2));
        //the state head also contains the role CITY_HEAD, but is not listed as one
        getAs(management,"/platform/staff?role=CITY_HEAD&stateId="+stateId).andExpect(jsonPath("$.data.data[*].email",containsInAnyOrder(cityHead.getUsername())));
        getAs(management,"/platform/staff?role=SUPER_ADMIN").andExpect(status().isOk());
        getAs(management,"/platform/staff?size=100").andExpect(jsonPath("$.data.data[*].email",not(hasItem(customer.getUsername()))));
        getAs(management,"/platform/staff?size=2&name=username&sortDirection=asc").andExpect(jsonPath("$.data.data.length()").value(2)).andExpect(jsonPath("$.data.last").value(false));
        getAs(management,"/platform/staff?name=password").andExpect(status().isBadRequest());
        getAs(management,"/platform/staff?role=PLUMBER").andExpect(status().isBadRequest());
    }

    @Test
    void staffDetailsShowStatusAndLocations() throws Exception {
        jdbcTemplate.update("UPDATE platform_users SET is_enabled=false WHERE id=?",technician.getId());
        String url="/platform/staff/"+technician.getId();

        getAs(loginPlatform(cityHead),url).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("TECHNICIAN"))
                .andExpect(jsonPath("$.data.enabled").value(false))
                .andExpect(jsonPath("$.data.locations.length()").value(1));
        getAs(loginPlatform(otherCityHead),url).andExpect(status().isForbidden());

        String management=loginPlatform(createPlatformUser(RoleType.MANAGEMENT));
        getAs(management,"/platform/staff/999999").andExpect(status().isNotFound());
        getAs(management,"/platform/staff/"+createPlatformUser(RoleType.CUSTOMER).getId()).andExpect(status().isNotFound());
    }

    @Test
    void aCityHeadSeesATechnicianTheyInvitedBeforeAnAreaIsAssigned() throws Exception {
        String email=unique("technician")+"@electrohub.com";
        String token=loginPlatform(cityHead);
        postAs(token,"/platform/invite","{\"email\":\"%s\",\"role\":\"TECHNICIAN\"}".formatted(email)).andExpect(status().isCreated());
        registerInvited(email);

        getAs(token,"/platform/staff?role=TECHNICIAN").andExpect(status().isOk()).andExpect(jsonPath("$.data.data[*].email",hasItem(email)));
        getAs(token,"/platform/staff/"+findUser(email).getId()).andExpect(status().isOk()).andExpect(jsonPath("$.data.locations").isEmpty());
        getAs(loginPlatform(otherCityHead),"/platform/staff/"+findUser(email).getId()).andExpect(status().isForbidden());
    }
}
