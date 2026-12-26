package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthorizationTest extends IntegrationTest {

    @ParameterizedTest(name = "{0} must not open {1}")
    @CsvSource({
            "CUSTOMER, /platform/tenant-billing/page/0",
            "CRM_AGENT, /platform/tenant-billing/page/0",
            "CUSTOMER, /platform/tenant/page/0",
            "CUSTOMER, /platform/state",
            "CUSTOMER, /platform/area/1",
            "CUSTOMER, /platform/service-area",
            "TECHNICIAN, /platform/crm/tenant/meter-details?tenantId=x",
            "MANAGEMENT, /tenant/state/page/0",
            "MANAGEMENT, /tenant/area/page/0",
            "SUPER_ADMIN, /url/without/any/rule"
    })
    void wrongRoleGets403(RoleType role,String url) throws Exception {
        getAs(loginPlatform(createPlatformUser(role)),url).andExpect(status().isForbidden());
    }

    @ParameterizedTest(name = "{0} invites {1} -> allowed: {2}")
    @CsvSource({
            "CRM_AGENT, CUSTOMER, true",
            "CRM_AGENT, TECHNICIAN, false",
            "CRM_AGENT, BILLER, false",
            "CRM_AGENT, MANAGEMENT, false",
            "CRM_AGENT, CRM_AGENT, false",
            "CITY_HEAD, TECHNICIAN, true",
            "CITY_HEAD, DISTRICT_HEAD, false",
            "MANAGEMENT, SALES, true",
            "MANAGEMENT, SUPER_ADMIN, false",
            "CUSTOMER, CUSTOMER, false"
    })
    void onlyLowerRolesCanBeInvited(RoleType inviter,RoleType invited,boolean allowed) throws Exception {
        String email=unique("new")+"@electrohub.com";

        postAs(loginPlatform(createPlatformUser(inviter)),"/platform/invite",inviteBody(email,invited,null))
                .andExpect(allowed ? status().is2xxSuccessful() : status().isForbidden());

        assertEquals(allowed ? 1 : 0,count("SELECT count(*) FROM invitation WHERE email=?",email));
    }

    @Test
    void salesCanInviteAPocOnlyForTheirOwnTenant() throws Exception {
        PlatformUsers sales=createPlatformUser(RoleType.SALES);
        Tenant ownTenant=onboardTenant(sales);
        Tenant otherTenant=onboardTenant(createPlatformUser(RoleType.SALES));
        String token=loginPlatform(sales);

        postAs(token,"/platform/invite",inviteBody("poc@electrohub.com",RoleType.POC,ownTenant.getId())).andExpect(status().is2xxSuccessful());
        postAs(token,"/platform/invite",inviteBody("poc@electrohub.com",RoleType.POC,otherTenant.getId())).andExpect(status().isForbidden());
        postAs(token,"/platform/invite",inviteBody("poc@electrohub.com",RoleType.POC,null)).andExpect(status().isForbidden());

        String cityHead=loginPlatform(createPlatformUser(RoleType.CITY_HEAD));
        postAs(cityHead,"/platform/invite",inviteBody("poc@electrohub.com",RoleType.POC,ownTenant.getId())).andExpect(status().isForbidden());
    }

    @Test
    void salesCanOpenATenantOfTheirPortfolioOnly() throws Exception {
        PlatformUsers sales=createPlatformUser(RoleType.SALES);
        Tenant tenant=onboardTenant(createPlatformUser(RoleType.MANAGEMENT));
        String token=loginPlatform(sales);
        String url="/platform/tenant/"+tenant.getId();

        getAs(token,url).andExpect(status().isForbidden());
        patchAs(token,url,"{\"isActive\":false}").andExpect(status().isForbidden());

        jdbcTemplate.update("INSERT INTO portfolio(tenant_id,sales_user_id,is_active) VALUES (?,?,true)",tenant.getId(),sales.getId());
        getAs(token,url).andExpect(status().is2xxSuccessful());
    }

    @Test
    void invitationCanBeUsedOnlyOnceAndGivesTheInvitedRole() throws Exception {
        String email=unique("customer")+"@electrohub.com";
        postAs(loginPlatform(createPlatformUser(RoleType.CRM_AGENT)),"/platform/invite",inviteBody(email,RoleType.CUSTOMER,null));
        String code=jdbcTemplate.queryForObject("SELECT code FROM invitation WHERE email=?",String.class,email);

        postAs(null,"/platform/auth/register",registerBody(email,"wrong-code")).andExpect(status().isUnauthorized());
        postAs(null,"/platform/auth/register",registerBody("someone.else@electrohub.com",code)).andExpect(status().isUnauthorized());
        postAs(null,"/platform/auth/register",registerBody(email,code)).andExpect(status().is2xxSuccessful());

        assertEquals(0,count("SELECT count(*) FROM invitation WHERE email=?",email));
        assertEquals("CUSTOMER",jdbcTemplate.queryForObject(
                "SELECT string_agg(r.roles,',') FROM platform_users_roles r JOIN platform_users u ON u.id=r.platform_users_id WHERE u.username=?",String.class,email));
    }

    @Test
    void expiredInvitationIsRejected() throws Exception {
        String email=unique("late")+"@electrohub.com";
        jdbcTemplate.update("INSERT INTO invitation(email,code,role,expire_at) VALUES (?,'code','CUSTOMER',now() - interval '2 days')",email);

        postAs(null,"/platform/auth/register",registerBody(email,"code")).andExpect(status().isUnauthorized());
    }

    @Test
    void pocInvitationWorksOnlyInItsOwnTenant() throws Exception {
        PlatformUsers sales=createPlatformUser(RoleType.SALES);
        Tenant tenant=onboardTenant(sales);
        Tenant otherTenant=onboardTenant(sales);
        String email=jdbcTemplate.queryForObject("SELECT email FROM invitation WHERE tenant_id=?",String.class,tenant.getId());
        String code=jdbcTemplate.queryForObject("SELECT code FROM invitation WHERE tenant_id=?",String.class,tenant.getId());
        String body=registerBody(email,code);

        postAs(null,"/platform/auth/register",body).andExpect(status().isUnauthorized());
        send(post("/tenant/auth/register/poc").header("X-TENANT-NAME",otherTenant.getId()),null,body).andExpect(status().isUnauthorized());
        send(post("/tenant/auth/register/poc").header("X-TENANT-NAME",tenant.getId()),null,body).andExpect(status().is2xxSuccessful());

        send(post("/tenant/auth/login").header("X-TENANT-NAME",tenant.getId()),null,loginBody(email,PASSWORD)).andExpect(status().isOk());
        assertEquals(0,count("SELECT count(*) FROM "+otherTenant.getSchemaName()+".tenant_users"));
    }

    @Test
    void aPlatformInvitationCannotCreateATenantUser() throws Exception {
        Tenant tenant=onboardTenant(createPlatformUser(RoleType.SALES));
        String email=unique("tech")+"@electrohub.com";
        jdbcTemplate.update("INSERT INTO invitation(email,code,role,tenant_id,expire_at) VALUES (?,'code','TECHNICIAN',?,now() + interval '2 days')",email,tenant.getId());

        send(post("/tenant/auth/register/poc").header("X-TENANT-NAME",tenant.getId()),null,registerBody(email,"code"))
                .andExpect(status().isUnauthorized());
    }

    private String inviteBody(String email,RoleType role,String tenantId){
        String tenant=tenantId==null ? "null" : "\""+tenantId+"\"";
        return """
                {"email":"%s","role":"%s","tenantId":%s}""".formatted(email,role,tenant);
    }
}
