package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.request.AccountStatusRequest;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.repository.TenantRefreshTokenRepository;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantStaffResponse;
import com.atharva.electricityservicemanagement.tenant.entity.TenantUsers;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import com.atharva.electricityservicemanagement.tenant.mappers.TenantStaffMapper;
import com.atharva.electricityservicemanagement.tenant.repository.TenantUserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.ACCESS_DENIED;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;

//JwtFilter selected the schema of the tenant in the token, so only staff of the own tenant can be found here
@Service
@RequiredArgsConstructor
public class TenantStaffService {
    private static final List<String> SORT_FIELDS=List.of("id","username","fullName");

    private final TenantUserRepository tenantUserRepository;
    private final TenantRefreshTokenRepository tenantRefreshTokenRepository;
    private final TenantStaffMapper tenantStaffMapper;

    public PageResponse<TenantStaffResponse> getStaff(RoleType role,Boolean enabled,String search,int page,int size,String name,String sortDirection) {
        Pageable pageable=PageRequests.of(page,size,name,sortDirection,SORT_FIELDS);
        Page<TenantUsers> staff=tenantUserRepository.findStaff(role,getHigherRoles(role),enabled,search,pageable);
        List<TenantStaffResponse> staffResponses=staff.getContent().stream()
                .map(tenantStaffMapper::staffResponse)
                .toList();
        return new PageResponse<>(staffResponses,page,size,staff.getTotalElements(),staff.getTotalPages(),staff.isLast());
    }

    public TenantStaffResponse getStaffMember(Long staffId) {
        return tenantStaffMapper.staffResponse(findStaffMember(staffId));
    }

    /**
     * Only a more senior user may change an account. So nobody can disable themselves or the POC,
     * and the tenant always keeps an administrator.
     */
    @Transactional
    public TenantStaffResponse changeAccountStatus(Long staffId,AccountStatusRequest accountStatusRequest,TenantUsers tenantUser) {
        TenantUsers staffMember=findStaffMember(staffId);
        RoleType staffRole=RoleType.getHighestPriorityRoleTenant(staffMember.getRoles());
        if(RoleType.getHighestPriorityRoleTenant(tenantUser.getRoles()).getValue()>=staffRole.getValue()){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        staffMember.setEnabled(accountStatusRequest.getEnabled());
        if(!staffMember.isEnabled()){
            //JwtFilter refuses the access token, this removes the refresh token
            tenantRefreshTokenRepository.findByUsername(staffMember.getUsername()).ifPresent(token->token.setTokenHash(null));
        }
        return tenantStaffMapper.staffResponse(staffMember);
    }

    private TenantUsers findStaffMember(Long staffId) {
        return tenantUserRepository.findById(staffId)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
    }

    private List<RoleType> getHigherRoles(RoleType role) {
        if(role==null){
            return List.of();
        }
        return Arrays.stream(RoleType.values())
                .filter(otherRole->otherRole.getValue()<role.getValue())
                .toList();
    }
}
