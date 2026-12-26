package com.atharva.electricityservicemanagement.common.config;

import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.*;

@Component
@RequiredArgsConstructor
public class TenantSchemaResolver {
    private static final String SCHEMA_NAME_PATTERN="tenant_[a-z0-9_]+";

    private final TenantRepository tenantRepository;

    //returns the schema of an existing and active tenant, never falls back to public
    public String getTenantSchema(String tenantId){
        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+" "+NOT_FOUND));
        if(!tenant.isActive()){
            throw new AuthorizationException(TENANT_INACTIVE);
        }
        if(!isValidSchemaName(tenant.getSchemaName())){
            throw new AuthorizationException(TENANT_SCHEMA_INVALID);
        }
        return tenant.getSchemaName();
    }

    //the schema name becomes part of a SQL statement, so only safe characters are allowed
    public static boolean isValidSchemaName(String schemaName){
        return schemaName!=null && schemaName.matches(SCHEMA_NAME_PATTERN);
    }
}
