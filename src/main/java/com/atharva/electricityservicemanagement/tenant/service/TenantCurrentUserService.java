package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.dto.request.NameUpdateRequest;
import com.atharva.electricityservicemanagement.common.dto.response.CurrentUserResponse;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.platform.dto.response.LocationResponse;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.LocationType;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import com.atharva.electricityservicemanagement.tenant.entity.TenantUsers;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import com.atharva.electricityservicemanagement.tenant.repository.BpoAreaRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantUserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.TENANT;

@Service
@RequiredArgsConstructor
public class TenantCurrentUserService {
    private final TenantRepository tenantRepository;
    private final TenantUserRepository tenantUserRepository;
    private final BpoAreaRepository bpoAreaRepository;

    @Transactional
    public CurrentUserResponse updateName(NameUpdateRequest nameUpdateRequest,TenantUsers tenantUser) {
        TenantUsers user=tenantUserRepository.findById(tenantUser.getId())
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        user.setFullName(nameUpdateRequest.getFullName().trim());
        return getCurrentUser(user);
    }

    public CurrentUserResponse getCurrentUser(TenantUsers tenantUser) {
        //JwtFilter took the tenant from the token
        Tenant tenant=tenantRepository.findById(TenantContext.getCurrentTenant())
                .orElseThrow(()->new NotFoundException(TENANT+" "+NOT_FOUND));
        return CurrentUserResponse.builder()
                .id(tenantUser.getId())
                .fullName(tenantUser.getFullName())
                .email(tenantUser.getUsername())
                .role(RoleType.getHighestPriorityRoleTenant(tenantUser.getRoles()).name())
                .enabled(tenantUser.isEnabled())
                .tenantId(tenant.getId())
                .providerName(tenant.getProviderName())
                .locations(findAssignedAreas(tenantUser))
                .build();
    }

    private List<LocationResponse> findAssignedAreas(TenantUsers tenantUser) {
        return bpoAreaRepository.findActiveAreasOfStaff(tenantUser.getId()).stream()
                .map(bpoArea->new LocationResponse(LocationType.AREA,bpoArea.getTenantArea().getId(),bpoArea.getTenantArea().getName()))
                .toList();
    }
}
