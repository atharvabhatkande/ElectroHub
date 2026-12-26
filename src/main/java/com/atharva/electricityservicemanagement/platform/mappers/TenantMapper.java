package com.atharva.electricityservicemanagement.platform.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.TenantResponse;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import org.springframework.stereotype.Component;

@Component
public class TenantMapper {

    public TenantResponse getALlToDto(Tenant tenant){
        return TenantResponse.builder()
                .tenantId(tenant.getId())
                .providerName(tenant.getProviderName())
                .schemaName(tenant.getSchemaName())
                .isActive(tenant.isActive())
                //the person who onboarded the tenant
                .invitedBy(tenant.getOnboardedBy()==null ? null : tenant.getOnboardedBy().getUsername())
                .build();
    }
}
