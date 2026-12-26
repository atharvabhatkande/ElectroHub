package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import javax.sql.DataSource;
import lombok.RequiredArgsConstructor;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.FlywayException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the tables of every tenant up to date.
 * Order at startup: 1. Spring Boot migrates the public schema, 2. this class migrates every tenant schema,
 * 3. the web server starts to accept requests. So nobody can use a tenant with old tables.
 */
@Service
@RequiredArgsConstructor
public class TenantMigrationService implements SmartInitializingSingleton {
    private static final Logger logger = LoggerFactory.getLogger(TenantMigrationService.class);

    private final TenantRepository tenantRepository;
    private final DataSource dataSource;

    //Spring calls this once, when all objects are created and before the web server accepts requests
    @Override
    public void afterSingletonsInstantiated() {
        migrateAllTenants();
    }

    //Every tenant is tried, so one start shows all problems. Flyway undoes a failed migration, the data stays as it was
    public void migrateAllTenants() {
        List<Tenant> tenants=tenantRepository.findAll();
        List<String> failedSchemas=new ArrayList<>();
        for(Tenant tenant:tenants){
            if(!TenantSchemaResolver.isValidSchemaName(tenant.getSchemaName())){
                //TenantSchemaResolver refuses every request for this tenant
                logger.warn("Skipping tenant {} because its schema name is not valid",tenant.getId());
                continue;
            }
            try{
                migrateSchema(tenant.getSchemaName());
            }catch (FlywayException e){
                logger.error("Migration of schema {} failed",tenant.getSchemaName(),e);
                failedSchemas.add(tenant.getSchemaName());
            }
        }
        if(!failedSchemas.isEmpty()){
            throw new IllegalStateException("The application was not started, because these tenant schemas could not be updated: "+failedSchemas
                    +". The errors above show the reason. Correct the data and start again, see PROJECT_STATUS.md, section 9");
        }
        logger.info("The schemas of {} tenants are up to date",tenants.size());
    }

    //Flyway remembers in flyway_schema_history which files it already ran in this schema
    public void migrateSchema(String schemaName) {
        Flyway.configure()
                .dataSource(dataSource)
                .schemas(schemaName)
                .createSchemas(false)
                .locations("classpath:db/migration/tenant")
                .baselineOnMigrate(true)
                .table("flyway_schema_history")
                .validateOnMigrate(true)
                .cleanDisabled(true)
                .load()
                .migrate();
    }
}
