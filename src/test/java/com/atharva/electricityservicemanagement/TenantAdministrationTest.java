package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tenants, invitations, portfolios and tenant invoices. */
class TenantAdministrationTest extends IntegrationTest {
    private PlatformUsers sales;
    private Tenant tenant;
    private String salesToken;
    private String management;

    @BeforeEach
    void createTenant() throws Exception {
        sales=createPlatformUser(RoleType.SALES);
        tenant=onboardTenant(sales);
        salesToken=loginPlatform(sales);
        management=loginPlatform(createPlatformUser(RoleType.MANAGEMENT));
    }

    @Test
    void tenantListIsPagedAndShowsWhoOnboardedTheTenant() throws Exception {
        getAs(salesToken,"/platform/tenant/page/0").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.data[0].tenantId").value(tenant.getId()));
        getAs(management,"/platform/tenant/"+tenant.getId()).andExpect(status().isOk())
                .andExpect(jsonPath("$.data.invitedBy").value(sales.getUsername()))
                .andExpect(jsonPath("$.data.active").value(true));
        getAs(management,"/platform/tenant/unknown").andExpect(status().isNotFound());

        String newSales=loginPlatform(createPlatformUser(RoleType.SALES));
        getAs(newSales,"/platform/tenant/page/0").andExpect(status().isOk()).andExpect(jsonPath("$.data.data").isEmpty());
        getAs(newSales,"/platform/tenant/"+tenant.getId()).andExpect(status().isForbidden());
        patchAs(newSales,"/platform/tenant/"+tenant.getId(),"{\"providerName\":\"Stolen\"}").andExpect(status().isForbidden());
    }

    @Test
    void renamingATenantKeepsTheSchemaAndRejectsAUsedName() throws Exception {
        Tenant other=onboardTenant(sales);
        String url="/platform/tenant/"+tenant.getId();

        patchAs(salesToken,url,"{\"providerName\":\"%s\"}".formatted(unique("Renamed"))).andExpect(status().isOk());
        getAs(salesToken,url).andExpect(jsonPath("$.data.schemaName").value(tenant.getSchemaName()));
        patchAs(salesToken,url,"{\"providerName\":\"%s\"}".formatted(other.getProviderName().toUpperCase())).andExpect(status().isConflict());
    }

    @Test
    void thePocOfANewTenantCanRegisterAndLogIn() throws Exception {
        String email=jdbcTemplate.queryForObject("SELECT email FROM invitation WHERE tenant_id=?",String.class,tenant.getId());
        String code=jdbcTemplate.queryForObject("SELECT code FROM invitation WHERE tenant_id=?",String.class,tenant.getId());
        String body=registerBody(email,code);

        send(post("/tenant/auth/register/poc").header("X-TENANT-NAME",tenant.getId()),null,body).andExpect(status().isCreated());
        getAs(loginTenant(tenant,email),"/tenant/me").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("POC")).andExpect(jsonPath("$.data.tenantId").value(tenant.getId()));
        send(post("/tenant/auth/register/poc").header("X-TENANT-NAME",tenant.getId()),null,body).andExpect(status().isConflict());
    }

    @Test
    void invitationsAreListedWithStatusAndWithoutTheCode() throws Exception {
        PlatformUsers cityHead=createPlatformUser(RoleType.CITY_HEAD);
        String token=loginPlatform(cityHead);
        String email=unique("biller")+"@electrohub.com";
        String body="{\"email\":\"%s\",\"role\":\"BILLER\"}".formatted(email);
        postAs(token,"/platform/invite",body).andExpect(status().isCreated());
        String code=jdbcTemplate.queryForObject("SELECT code FROM invitation WHERE email=?",String.class,email);

        getAs(token,"/platform/invite").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.data[0].status").value("PENDING"))
                .andExpect(content().string(not(containsString(code))));
        jdbcTemplate.update("UPDATE invitation SET expire_at=now() - interval '2 days' WHERE email=?",email);
        getAs(token,"/platform/invite").andExpect(jsonPath("$.data.data[0].status").value("EXPIRED"));

        getAs(salesToken,"/platform/invite").andExpect(jsonPath("$.data.data[*].invitedBy",everyItem(is(sales.getUsername()))));
        getAs(management,"/platform/invite?size=100").andExpect(jsonPath("$.data.data[*].email",hasItem(email)));
        getAs(loginPlatform(createPlatformUser(RoleType.TECHNICIAN)),"/platform/invite").andExpect(status().isForbidden());

        //somebody who already has an account cannot be invited again
        postAs(token,"/platform/invite","{\"email\":\"%s\",\"role\":\"BILLER\"}".formatted(sales.getUsername())).andExpect(status().isConflict());
    }

    @Test
    void portfolioEntriesHaveAnIdAndCannotBeRepeated() throws Exception {
        PlatformUsers firstSales=createPlatformUser(RoleType.SALES);
        PlatformUsers secondSales=createPlatformUser(RoleType.SALES);
        postAs(management,"/platform/portfolio",portfolioBody(firstSales)).andExpect(status().isCreated());
        postAs(management,"/platform/portfolio",portfolioBody(firstSales)).andExpect(status().isConflict());
        postAs(management,"/platform/portfolio",portfolioBody(secondSales)).andExpect(status().isCreated());
        postAs(management,"/platform/portfolio",portfolioBody(createPlatformUser(RoleType.CRM_AGENT))).andExpect(status().isForbidden());
        postAs(management,"/platform/portfolio","{\"tenantId\":\"%s\",\"salesPersonEmail\":\"nobody@electrohub.com\"}".formatted(tenant.getId())).andExpect(status().isNotFound());

        Long portfolioId=insert("SELECT id FROM portfolio WHERE sales_user_id=?",secondSales.getId());
        String url="/platform/portfolio/"+portfolioId;
        patchAs(management,url,"{\"salesPersonEmail\":\"%s\"}".formatted(firstSales.getUsername())).andExpect(status().isConflict());
        assertEquals(1,count("SELECT count(*) FROM portfolio WHERE id=? AND sales_user_id=?",portfolioId,secondSales.getId()));
        patchAs(management,url,"{\"isActive\":false}").andExpect(status().isOk());

        getAs(loginPlatform(secondSales),"/platform/portfolio").andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalElements").value(1))
                .andExpect(jsonPath("$.data.data[0].portfolioId").value(portfolioId))
                .andExpect(jsonPath("$.data.data[0].active").value(false));
        getAs(loginPlatform(firstSales),url).andExpect(status().isForbidden());
    }

    @Test
    void invoicesAreValidatedListedAndUpdated() throws Exception {
        String url="/platform/tenant-billing";
        String body="{\"tenantId\":\"%s\",\"amount\":%s,\"dueDate\":\"%s\"}";
        String list=url+"/tenant/"+tenant.getId()+"/page/0";
        getAs(management,list).andExpect(status().isOk()).andExpect(jsonPath("$.data.data").isEmpty());

        postAs(management,url,body.formatted(tenant.getId(),"-5","2099-01-31T00:00:00")).andExpect(status().isBadRequest());
        postAs(management,url,body.formatted(tenant.getId(),"500","2020-01-31T00:00:00")).andExpect(status().isBadRequest());
        postAs(management,url,body.formatted("unknown","500","2099-01-31T00:00:00")).andExpect(status().isNotFound());
        postAs(management,url,body.formatted(tenant.getId(),"500","2099-01-31T00:00:00")).andExpect(status().isCreated());

        Long billId=insert("SELECT id FROM tenant_billing WHERE tenant_id=?",tenant.getId());
        patchAs(management,url+"/status/"+billId,"{\"billingStatus\":\"PAID\"}").andExpect(status().isOk());
        patchAs(management,url+"/status/"+billId,"{\"billingStatus\":\"LOST\"}").andExpect(status().isBadRequest());
        getAs(management,list).andExpect(jsonPath("$.data.totalElements").value(1)).andExpect(jsonPath("$.data.data[0].billingStatus").value("PAID"));
        getAs(management,url+"/page/0").andExpect(status().isOk()).andExpect(jsonPath("$.data.data[0].bills").isNotEmpty());
        getAs(management,url+"/tenant/unknown/page/0").andExpect(status().isNotFound());
        getAs(salesToken,list).andExpect(status().isForbidden());
    }

    @Test
    void validationErrorsLookLikeAllOtherErrorsAndNameTheField() throws Exception {
        postAs(salesToken,"/platform/tenant/onboard","{\"providerName\":\"Good Name\",\"tenantPocEmail\":\"not-an-email\"}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorResponseList[0].field").value("tenantPocEmail"))
                .andExpect(jsonPath("$.errorResponseList[0].statusCode").value(400));
    }

    //V7 must stop instead of changing data that breaks the new rules, and work after the owner corrected it
    @Test
    void migrationStopsAtDuplicatesAndKeepsTheData() {
        jdbcTemplate.execute("CREATE DATABASE with_duplicates");
        DataSource database=POSTGRES.getDatabase("postgres","with_duplicates");
        FluentConfiguration flyway=Flyway.configure().dataSource(database).locations("classpath:db/migration/platform");
        JdbcTemplate oldJdbc=new JdbcTemplate(database);
        flyway.target("5").load().migrate();
        oldJdbc.update("INSERT INTO state(state_name) VALUES ('Goa'),('goa')");

        assertThrows(FlywayException.class,()->flyway.target("latest").load().migrate());
        assertEquals(2,oldJdbc.queryForObject("SELECT count(*) FROM state",Integer.class));

        oldJdbc.update("UPDATE state SET state_name='Goa 2' WHERE state_name='goa'");
        flyway.target("latest").load().migrate();
        assertEquals(11,oldJdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE success",Integer.class));
    }

    private String portfolioBody(PlatformUsers salesPerson){
        return "{\"tenantId\":\"%s\",\"salesPersonEmail\":\"%s\"}".formatted(tenant.getId(),salesPerson.getUsername());
    }
}
