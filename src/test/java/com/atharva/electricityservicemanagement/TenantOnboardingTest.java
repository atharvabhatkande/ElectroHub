package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.service.TenantMigrationService;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.MailSendException;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TenantOnboardingTest extends IntegrationTest {
    @Autowired
    private TenantMigrationService tenantMigrationService;


    @Test
    void onboardingCreatesASchemaWithAllTablesAndAnInvitation() throws Exception {
        String name=unique("Tata Power ");
        onboard(name).andExpect(status().is2xxSuccessful());

        Tenant tenant=tenantRepository.findByProviderName(name).orElseThrow();
        assertEquals("tenant_"+name.toLowerCase().replace(" ","_"),tenant.getSchemaName());
        assertEquals(1,count("SELECT count(*) FROM information_schema.tables WHERE table_schema=? AND table_name='tenant_users'",tenant.getSchemaName()));
        assertEquals(13,count("SELECT count(*) FROM "+tenant.getSchemaName()+".flyway_schema_history WHERE success AND version IS NOT NULL"));
        assertEquals(1,count("SELECT count(*) FROM invitation WHERE tenant_id=? AND role='POC'",tenant.getId()));
    }

    @Test
    void failedOnboardingLeavesNothingBehindAndCanBeRepeated() throws Exception {
        String name=unique("Failing");
        doThrow(new MailSendException("mail server is down")).when(emailService).sendEmail(any(),any(),any());

        onboard(name).andExpect(status().isServiceUnavailable());

        assertTrue(tenantRepository.findByProviderName(name).isEmpty());
        assertEquals(0,countSchemas("tenant_"+name.toLowerCase()));
        assertEquals(0,count("SELECT count(*) FROM invitation WHERE email=?",name+"@electrohub.com"));

        org.mockito.Mockito.reset(emailService);
        onboard(name).andExpect(status().is2xxSuccessful());
    }

    @Test
    void duplicateProviderIsRejectedAndTheFirstOneKeepsItsData() throws Exception {
        String name=unique("Original");
        onboard(name).andExpect(status().is2xxSuccessful());
        Tenant tenant=tenantRepository.findByProviderName(name).orElseThrow();
        String username=createTenantUser(tenant);

        onboard(name).andExpect(status().isConflict());
        onboard(name.toUpperCase()).andExpect(status().isConflict());

        assertEquals(1,count("SELECT count(*) FROM "+tenant.getSchemaName()+".tenant_users WHERE username=?",username));
    }

    @Test
    void anExistingSchemaWithoutATenantIsNeverDropped() throws Exception {
        String name=unique("Leftover");
        String schemaName="tenant_"+name.toLowerCase();
        jdbcTemplate.execute("CREATE SCHEMA "+schemaName);

        onboard(name).andExpect(status().isConflict());

        assertEquals(1,countSchemas(schemaName));
    }

    @ParameterizedTest
    @ValueSource(strings = {"x; DROP SCHEMA public CASCADE","a-b","1Power","name_with_underscore","A"})
    void unsafeProviderNamesAreRejected(String name) throws Exception {
        onboard(name).andExpect(status().isBadRequest());
    }

    @Test
    void migratingAgainChangesNothing() {
        Tenant tenant=onboardTenant(createPlatformUser(RoleType.SALES));
        tenantMigrationService.migrateAllTenants();
        assertEquals(13,count("SELECT count(*) FROM "+tenant.getSchemaName()+".flyway_schema_history WHERE version IS NOT NULL"));
    }

    //old databases contain schema names as typed (tenant_MSEB), although PostgreSQL created tenant_mseb
    @Test
    void platformMigrationRepairsOldSchemaNames() {
        jdbcTemplate.execute("CREATE DATABASE old_version");
        DataSource oldDatabase=POSTGRES.getDatabase("postgres","old_version");
        FluentConfiguration flyway=Flyway.configure().dataSource(oldDatabase).locations("classpath:db/migration/platform");
        JdbcTemplate oldJdbc=new JdbcTemplate(oldDatabase);

        flyway.target("4").load().migrate();
        oldJdbc.update("INSERT INTO tenant(id,provider_name,schema_name,is_active) VALUES ('1','MSEB','tenant_MSEB',true)");
        flyway.target("latest").load().migrate();

        assertEquals("tenant_mseb",oldJdbc.queryForObject("SELECT schema_name FROM tenant",String.class));
    }

    //a tenant of an older version with duplicate states: the other tenants are updated and its data is kept
    @Test
    void aTenantWithInvalidDataDoesNotStopTheOthersAndIsReported() throws Exception {
        PlatformUsers sales=createPlatformUser(RoleType.SALES);
        Tenant broken=onboardTenant(sales);
        Tenant healthy=onboardTenant(sales);
        for(Tenant tenant:new Tenant[]{broken,healthy}){
            String schema=tenant.getSchemaName();
            jdbcTemplate.execute("DROP SCHEMA "+schema+" CASCADE");
            jdbcTemplate.execute("CREATE SCHEMA "+schema);
            Flyway.configure().dataSource(jdbcTemplate.getDataSource()).schemas(schema).locations("classpath:db/migration/tenant")
                    .baselineOnMigrate(true).target("7").load().migrate();
            jdbcTemplate.update("INSERT INTO "+schema+".tenant_users(username,is_enabled) VALUES ('old@electrohub.com',true)");
        }
        jdbcTemplate.update("INSERT INTO "+broken.getSchemaName()+".tenant_state(state_name) VALUES ('Goa'),('goa')");
        String versions="SELECT count(*) FROM %s.flyway_schema_history WHERE success AND version IN ('8','9')";
        try{
            IllegalStateException error=assertThrows(IllegalStateException.class,()->tenantMigrationService.migrateAllTenants());
            assertTrue(error.getMessage().contains(broken.getSchemaName()) && !error.getMessage().contains(healthy.getSchemaName()));

            assertEquals(2,count(versions.formatted(healthy.getSchemaName())));
            assertEquals(1,count(versions.formatted(broken.getSchemaName())));
            assertEquals(2,count("SELECT count(*) FROM "+broken.getSchemaName()+".tenant_state"));
            //existing users stay as they are, without an invented name
            assertEquals(1,count("SELECT count(*) FROM "+healthy.getSchemaName()+".tenant_users WHERE username='old@electrohub.com' AND full_name IS NULL"));
        }finally {
            jdbcTemplate.update("DELETE FROM "+broken.getSchemaName()+".tenant_state WHERE state_name='goa'");
        }
        tenantMigrationService.migrateAllTenants();
        assertEquals(2,count(versions.formatted(broken.getSchemaName())));
    }

    private org.springframework.test.web.servlet.ResultActions onboard(String name) throws Exception {
        String token=loginPlatform(createPlatformUser(RoleType.SALES));
        return postAs(token,"/platform/tenant/onboard","""
                {"providerName":"%s","tenantPocEmail":"%s@electrohub.com"}""".formatted(name,name.replace(" ","")));
    }

    private int countSchemas(String schemaName){
        return count("SELECT count(*) FROM information_schema.schemata WHERE schema_name=?",schemaName);
    }
}
