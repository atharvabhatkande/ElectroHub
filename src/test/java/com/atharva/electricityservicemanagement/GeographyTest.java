package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.mail.MailSendException;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** States, districts, cities and areas, and the heads who are responsible for them. */
class GeographyTest extends IntegrationTest {
    private String management;
    private PlatformUsers stateHead;
    private PlatformUsers districtHead;
    private PlatformUsers cityHead;
    private String stateHeadToken;
    private String districtHeadToken;
    private String cityHeadToken;

    @BeforeEach
    void createHeads() throws Exception {
        management=loginPlatform(createPlatformUser(RoleType.MANAGEMENT));
        stateHead=createPlatformUser(RoleType.STATE_HEAD);
        districtHead=createPlatformUser(RoleType.DISTRICT_HEAD);
        cityHead=createPlatformUser(RoleType.CITY_HEAD);
        stateHeadToken=loginPlatform(stateHead);
        districtHeadToken=loginPlatform(districtHead);
        cityHeadToken=loginPlatform(cityHead);
    }

    @Test
    void theWholeHierarchyCanBeCreatedWithRegisteredHeads() throws Exception {
        Long stateId=createState(unique("State"));
        Long districtId=createDistrict(stateId,unique("District"));
        Long cityId=createCity(districtId,unique("City"));
        Long areaId=createArea(cityId,unique("Area"));

        getAs(stateHeadToken,"/platform/state/"+stateId).andExpect(status().isOk()).andExpect(jsonPath("$.data.stateHeadEmail").value(stateHead.getUsername()));
        getAs(districtHeadToken,"/platform/district/"+districtId).andExpect(status().isOk()).andExpect(jsonPath("$.data.state.stateId").value(stateId));
        getAs(cityHeadToken,"/platform/city/"+cityId).andExpect(status().isOk()).andExpect(jsonPath("$.data.cityHeadEmail").value(cityHead.getUsername()));
        getAs(cityHeadToken,"/platform/area/"+areaId).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.areaId").value(areaId))
                .andExpect(jsonPath("$.data.city.cityId").value(cityId));
        //a registered person needs no invitation
        assertEquals(0,count("SELECT count(*) FROM invitation WHERE email=?",stateHead.getUsername()));
    }

    @Test
    void anInvitedHeadIsLinkedToTheLocationWhenTheyRegister() throws Exception {
        String stateEmail=unique("statehead")+"@electrohub.com";
        String stateName=unique("State");
        postAs(management,"/platform/state",stateBody(stateName,stateEmail)).andExpect(status().isCreated());
        registerInvited(stateEmail);
        PlatformUsers newStateHead=findUser(stateEmail);
        assertEquals(1,count("SELECT count(*) FROM state WHERE state_name=? AND state_head_id=?",stateName,newStateHead.getId()));

        String districtEmail=unique("districthead")+"@electrohub.com";
        String districtName=unique("District");
        Long stateId=insert("SELECT id FROM state WHERE state_name=?",stateName);
        postAs(loginPlatform(newStateHead),"/platform/district",districtBody(stateId,districtName,districtEmail)).andExpect(status().isCreated());
        registerInvited(districtEmail);
        PlatformUsers newDistrictHead=findUser(districtEmail);
        assertEquals(1,count("SELECT count(*) FROM district WHERE district_name=? AND district_head_id=?",districtName,newDistrictHead.getId()));

        String cityEmail=unique("cityhead")+"@electrohub.com";
        String cityName=unique("City");
        Long districtId=insert("SELECT id FROM district WHERE district_name=?",districtName);
        postAs(loginPlatform(newDistrictHead),"/platform/city",cityBody(districtId,cityName,cityEmail)).andExpect(status().isCreated());
        registerInvited(cityEmail);
        assertEquals(1,count("SELECT count(*) FROM city WHERE city_name=? AND city_head_id=?",cityName,findUser(cityEmail).getId()));
    }

    @Test
    void aHeadWhoWasAssignedInTheMeantimeIsNotReplacedByTheInvitation() throws Exception {
        String email=unique("late")+"@electrohub.com";
        String stateName=unique("State");
        postAs(management,"/platform/state",stateBody(stateName,email)).andExpect(status().isCreated());
        Long stateId=insert("SELECT id FROM state WHERE state_name=?",stateName);
        patchAs(management,"/platform/state/"+stateId+"/assign/state-head","{\"stateHeadEmail\":\"%s\"}".formatted(stateHead.getUsername())).andExpect(status().isOk());

        registerInvited(email);

        assertEquals(1,count("SELECT count(*) FROM state WHERE id=? AND state_head_id=?",stateId,stateHead.getId()));
    }

    @Test
    void aFailedInvitationLeavesNoStateBehind() throws Exception {
        String stateName=unique("State");
        doThrow(new MailSendException("mail server is down")).when(emailService).sendEmail(any(),any(),any());

        postAs(management,"/platform/state",stateBody(stateName,unique("new")+"@electrohub.com")).andExpect(status().isServiceUnavailable());

        assertEquals(0,count("SELECT count(*) FROM state WHERE state_name=?",stateName));
    }

    @Test
    void unknownParentsAndForeignParentsAreRejected() throws Exception {
        Long stateId=createState(unique("State"));
        Long districtId=createDistrict(stateId,unique("District"));
        Long cityId=createCity(districtId,unique("City"));

        postAs(stateHeadToken,"/platform/district",districtBody(999999L,"X",districtHead.getUsername())).andExpect(status().isNotFound());
        postAs(districtHeadToken,"/platform/city",cityBody(999999L,"X",cityHead.getUsername())).andExpect(status().isNotFound());
        postAs(cityHeadToken,"/platform/area",areaBody(999999L,"X")).andExpect(status().isNotFound());

        String otherStateHead=loginPlatform(createPlatformUser(RoleType.STATE_HEAD));
        String otherDistrictHead=loginPlatform(createPlatformUser(RoleType.DISTRICT_HEAD));
        String otherCityHead=loginPlatform(createPlatformUser(RoleType.CITY_HEAD));
        postAs(otherStateHead,"/platform/district",districtBody(stateId,"X",districtHead.getUsername())).andExpect(status().isForbidden());
        postAs(otherDistrictHead,"/platform/city",cityBody(districtId,"X",cityHead.getUsername())).andExpect(status().isForbidden());
        postAs(otherCityHead,"/platform/area",areaBody(cityId,"X")).andExpect(status().isForbidden());
        getAs(otherStateHead,"/platform/city/state/"+stateId+"/page/0").andExpect(status().isForbidden());
        getAs(otherCityHead,"/platform/area/city/"+cityId+"/page/0").andExpect(status().isForbidden());
    }

    @Test
    void namesAreUniqueInsideTheirParentOnly() throws Exception {
        String stateName=unique("State");
        String name=unique("Same");
        Long firstState=createState(stateName);
        Long secondState=createState(unique("State"));
        postAs(management,"/platform/state",stateBody(stateName.toUpperCase(),stateHead.getUsername())).andExpect(status().isConflict());

        Long firstDistrict=createDistrict(firstState,name);
        Long secondDistrict=createDistrict(secondState,name);
        postAs(stateHeadToken,"/platform/district",districtBody(firstState," "+name.toUpperCase(),districtHead.getUsername())).andExpect(status().isConflict());

        Long firstCity=createCity(firstDistrict,name);
        Long secondCity=createCity(secondDistrict,name);
        postAs(districtHeadToken,"/platform/city",cityBody(firstDistrict,name.toLowerCase(),cityHead.getUsername())).andExpect(status().isConflict());

        createArea(firstCity,name);
        createArea(secondCity,name);
        postAs(cityHeadToken,"/platform/area",areaBody(firstCity,name)).andExpect(status().isConflict());

        //the database enforces the same rule
        assertThrows(DuplicateKeyException.class,()->insert("INSERT INTO area(area_name,city_id) VALUES (?,?) RETURNING id",name.toUpperCase(),firstCity));
    }

    @Test
    void equalRequestsAtTheSameMomentCreateOneStateAndNever500() throws Exception {
        String body=stateBody(unique("State"),stateHead.getUsername());
        Callable<Integer> request=()->postAs(management,"/platform/state",body).andReturn().getResponse().getStatus();
        int created=0;
        try(ExecutorService executor=Executors.newFixedThreadPool(8)){
            for(Future<Integer> future:executor.invokeAll(List.of(request,request,request,request,request,request,request,request))){
                int status=future.get();
                assertEquals(true,status==201 || status==409,"unexpected status "+status);
                created+=status==201 ? 1 : 0;
            }
        }
        assertEquals(1,created);
    }

    @Test
    void onlyAnActiveUserWithTheRightRoleCanBeAssigned() throws Exception {
        Long stateId=createState(unique("State"));
        Long districtId=createDistrict(stateId,unique("District"));
        Long cityId=createCity(districtId,unique("City"));
        String districtUrl="/platform/district/"+districtId+"/assign/district-head";
        String districtBody="{\"districtHeadEmail\":\"%s\"}";

        PlatformUsers newHead=createPlatformUser(RoleType.DISTRICT_HEAD);
        patchAs(loginPlatform(createPlatformUser(RoleType.STATE_HEAD)),districtUrl,districtBody.formatted(newHead.getUsername())).andExpect(status().isForbidden());
        patchAs(stateHeadToken,districtUrl,districtBody.formatted(cityHead.getUsername())).andExpect(status().isForbidden());
        patchAs(stateHeadToken,districtUrl,districtBody.formatted("nobody@electrohub.com")).andExpect(status().isNotFound());
        patchAs(stateHeadToken,districtUrl,districtBody.formatted(newHead.getUsername())).andExpect(status().isOk());
        //the old district head lost the access
        getAs(districtHeadToken,"/platform/district/"+districtId).andExpect(status().isForbidden());

        PlatformUsers disabled=createPlatformUser(RoleType.CITY_HEAD);
        jdbcTemplate.update("UPDATE platform_users SET is_enabled=false WHERE id=?",disabled.getId());
        patchAs(loginPlatform(newHead),"/platform/city/"+cityId+"/assign/city-head","{\"cityHeadEmail\":\"%s\"}".formatted(disabled.getUsername())).andExpect(status().isForbidden());
    }

    @Test
    void emptyListsReturn200AndTheParent() throws Exception {
        Long stateId=createState(unique("State"));
        Long districtId=createDistrict(stateId,unique("District"));
        Long cityId=createCity(districtId,unique("City"));

        getAs(cityHeadToken,"/platform/area/city/"+cityId+"/page/0").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cityId").value(cityId)).andExpect(jsonPath("$.data.areas").isEmpty());
        for(String resource:List.of("area","service-area")){
            getAs(districtHeadToken,"/platform/"+resource+"/district/"+districtId+"/page/0").andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.districtId").value(districtId)).andExpect(jsonPath("$.data.cities").isEmpty());
            getAs(stateHeadToken,"/platform/"+resource+"/state/"+stateId+"/page/0").andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.stateId").value(stateId)).andExpect(jsonPath("$.data.districts").isEmpty());
        }
        getAs(cityHeadToken,"/platform/service-area/city/"+cityId+"/page/0").andExpect(status().isOk()).andExpect(jsonPath("$.data.serviceAreas").isEmpty());

        Long emptyState=createState(unique("State"));
        getAs(stateHeadToken,"/platform/district/state/"+emptyState).andExpect(status().isOk()).andExpect(jsonPath("$.data.totalElements").value(0));
        getAs(stateHeadToken,"/platform/city/state/"+emptyState+"/page/0").andExpect(status().isOk()).andExpect(jsonPath("$.data.districtCityResponse").isEmpty());
    }

    @Test
    void listsUseTheRequestedPageSize() throws Exception {
        Long districtId=createDistrict(createState(unique("State")),unique("District"));
        Long cityId=createCity(districtId,unique("City"));
        for(int i=0;i<7;i++){
            createArea(cityId,unique("Area"));
        }

        getAs(cityHeadToken,"/platform/area?size=7").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalPages").value(1))
                .andExpect(jsonPath("$.data.data[0].districts[0].cities[0].areas.length()").value(7));
        getAs(cityHeadToken,"/platform/area/city/"+cityId+"/page/0?size=6").andExpect(jsonPath("$.data.areas.length()").value(6));
        getAs(cityHeadToken,"/platform/area?size=0").andExpect(status().isBadRequest());
        getAs(cityHeadToken,"/platform/area?page=-1").andExpect(status().isBadRequest());
        getAs(cityHeadToken,"/platform/area?name=unknown").andExpect(status().isBadRequest());
    }

    @Test
    void serviceAreasAreGroupedByCityAndDistrict() throws Exception {
        Long stateId=createState(unique("State"));
        PlatformUsers biller=createPlatformUser(RoleType.BILLER);
        for(int i=0;i<2;i++){
            Long cityId=createCity(createDistrict(stateId,unique("District")),unique("City"));
            for(int j=0;j<2;j++){
                postAs(cityHeadToken,"/platform/service-area","{\"areaId\":%d,\"employeeEmail\":\"%s\",\"serviceType\":\"BILLER\"}"
                        .formatted(createArea(cityId,unique("Area")),biller.getUsername())).andExpect(status().isCreated());
            }
        }

        getAs(stateHeadToken,"/platform/service-area/state/"+stateId+"/page/0").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.districts.length()").value(2))
                .andExpect(jsonPath("$.data.districts[0].cities.length()").value(1))
                .andExpect(jsonPath("$.data.districts[0].cities[0].serviceAreas.length()").value(2))
                .andExpect(jsonPath("$.data.districts[0].cities[0].serviceAreas[0].employeeId").value(biller.getId()));
        getAs(cityHeadToken,"/platform/service-area/employee/PLUMBER/area/1").andExpect(status().isBadRequest());
    }

    //---------- requests that create one location and return its id

    private Long createState(String name) throws Exception {
        postAs(management,"/platform/state",stateBody(name,stateHead.getUsername())).andExpect(status().isCreated());
        return insert("SELECT id FROM state WHERE state_name=?",name);
    }

    private Long createDistrict(Long stateId,String name) throws Exception {
        postAs(stateHeadToken,"/platform/district",districtBody(stateId,name,districtHead.getUsername())).andExpect(status().isCreated());
        return insert("SELECT id FROM district WHERE district_name=? AND state_id=?",name,stateId);
    }

    private Long createCity(Long districtId,String name) throws Exception {
        postAs(districtHeadToken,"/platform/city",cityBody(districtId,name,cityHead.getUsername())).andExpect(status().isCreated());
        return insert("SELECT id FROM city WHERE city_name=? AND district_id=?",name,districtId);
    }

    private Long createArea(Long cityId,String name) throws Exception {
        postAs(cityHeadToken,"/platform/area",areaBody(cityId,name)).andExpect(status().isCreated());
        return insert("SELECT id FROM area WHERE area_name=? AND city_id=?",name,cityId);
    }

    private String stateBody(String name,String email){
        return "{\"name\":\"%s\",\"stateHeadEmail\":\"%s\"}".formatted(name,email);
    }

    private String districtBody(Long stateId,String name,String email){
        return "{\"stateId\":%d,\"districtName\":\"%s\",\"districtHeadEmail\":\"%s\"}".formatted(stateId,name,email);
    }

    private String cityBody(Long districtId,String name,String email){
        return "{\"districtId\":%d,\"cityName\":\"%s\",\"cityHeadEmail\":\"%s\"}".formatted(districtId,name,email);
    }

    private String areaBody(Long cityId,String name){
        return "{\"cityId\":%d,\"areaName\":\"%s\",\"pincode\":\"411001\"}".formatted(cityId,name);
    }
}
