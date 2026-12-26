package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.platform.dto.request.TenantOnBoardRequest;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import com.atharva.electricityservicemanagement.platform.service.TenantService;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.ConnectException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

//starts the whole application several times with the same database, like a real update
class StartupTest {
    private static final String TENANT_VERSIONS="SELECT count(*) FROM %s.flyway_schema_history WHERE success AND version IS NOT NULL";

    @Test
    void tenantSchemasAreUpdatedBeforeTheApplicationAcceptsRequests() throws Exception {
        try(EmbeddedPostgres postgres=EmbeddedPostgres.start(); ServerSocket freePort=new ServerSocket(0)){
            int port=freePort.getLocalPort();
            freePort.close();
            JdbcTemplate jdbc=new JdbcTemplate(postgres.getPostgresDatabase());

            //1. an empty database
            List<String> schemas;
            try(ConfigurableApplicationContext context=start(postgres,port)){
                assertDoesNotThrow(()->new Socket("localhost",port).close());
                for(String name:List.of("Healthy","Broken")){
                    context.getBean(TenantService.class).onBoardTenant(new TenantOnBoardRequest(name,name+"@electrohub.com"),
                            context.getBean(PlatformUserRepository.class).findAll().getFirst());
                }
                schemas=context.getBean(TenantRepository.class).findAll().stream().map(Tenant::getSchemaName).sorted().toList();
            }
            assertEquals(List.of("tenant_broken","tenant_healthy"),schemas);

            //2. both tenants are of an older version, and one has two states with the same name
            for(String schema:schemas){
                jdbc.execute("DROP SCHEMA "+schema+" CASCADE");
                jdbc.execute("CREATE SCHEMA "+schema);
                Flyway.configure().dataSource(postgres.getPostgresDatabase()).schemas(schema).locations("classpath:db/migration/tenant").target("7").load().migrate();
            }
            jdbc.update("INSERT INTO tenant_broken.tenant_state(state_name) VALUES ('Goa'),('goa')");
            Exception error=assertThrows(IllegalStateException.class,()->start(postgres,port));
            assertTrue(error.getMessage().contains("[tenant_broken]"),error.getMessage());
            assertThrows(ConnectException.class,()->new Socket("localhost",port).close());
            assertEquals(2,jdbc.queryForObject("SELECT count(*) FROM tenant_broken.tenant_state",Integer.class));

            //3. after the correction it starts, and the data is still there
            jdbc.update("DELETE FROM tenant_broken.tenant_state WHERE state_name='goa'");
            try(ConfigurableApplicationContext context=start(postgres,port)){
                assertDoesNotThrow(()->new Socket("localhost",port).close());
                for(String schema:schemas){
                    assertEquals(13,jdbc.queryForObject(TENANT_VERSIONS.formatted(schema),Integer.class));
                }
                assertEquals(1,context.getBean(PlatformUserRepository.class).count());
            }
            assertEquals(1,jdbc.queryForObject("SELECT count(*) FROM tenant_broken.tenant_state",Integer.class));
        }
    }

    private ConfigurableApplicationContext start(EmbeddedPostgres postgres,int port){
        return new SpringApplicationBuilder(ElectricityservicemanagementApplication.class).profiles("test")
                .run("--spring.datasource.url="+postgres.getJdbcUrl("postgres","postgres"),"--spring.datasource.username=postgres","--spring.datasource.password=postgres",
                        "--server.port="+port,"--app.mail.enabled=false","--app.admin.email=admin@electrohub.com","--app.admin.password=secret123");
    }
}
