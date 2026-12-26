package com.atharva.electricityservicemanagement.tenant.mappers;

import com.atharva.electricityservicemanagement.tenant.dto.response.BpoResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.BpoStaffResponse;
import com.atharva.electricityservicemanagement.tenant.entity.BPO;
import com.atharva.electricityservicemanagement.tenant.entity.BpoArea;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class BpoMapper {
    private final TenantStaffMapper tenantStaffMapper;
    private final TenantGeographyMapper tenantGeographyMapper;

    public BpoResponse bpoResponse(BPO bpo){
        return BpoResponse.builder()
                .bpoId(bpo.getId())
                .bpoName(bpo.getName())
                .stateId(bpo.getTenantState().getId())
                .stateName(bpo.getTenantState().getName())
                .active(bpo.isActive())
                .build();
    }

    //all rows belong to the same staff member
    public BpoStaffResponse bpoStaffResponse(List<BpoArea> areasOfStaff){
        return BpoStaffResponse.builder()
                .staff(tenantStaffMapper.staffResponse(areasOfStaff.getFirst().getStaff()))
                .areas(areasOfStaff.stream().map(bpoArea->tenantGeographyMapper.tenantLocationResponse(bpoArea.getTenantArea())).toList())
                .build();
    }
}
