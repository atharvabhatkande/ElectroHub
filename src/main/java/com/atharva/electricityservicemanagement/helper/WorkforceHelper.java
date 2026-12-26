package com.atharva.electricityservicemanagement.helper;

import com.atharva.electricityservicemanagement.common.exception.ForbiddenException;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.enums.ServiceType;
import com.atharva.electricityservicemanagement.platform.repository.ServiceAreaRepository;
import com.atharva.electricityservicemanagement.tenant.entity.TenantArea;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.TECHNICIAN_NOT_AVAILABLE;

//Finds technicians for work in a tenant area. Call after switching to the tenant
@Component
@RequiredArgsConstructor
public class WorkforceHelper {
    private final ServiceAreaRepository serviceAreaRepository;

    public List<PlatformUsers> getTechnicians(TenantArea tenantArea){
        return serviceAreaRepository.findActiveEmployeesOfTenantArea(tenantArea.getId(),ServiceType.TECHNICIAN);
    }

    //one check for all rules: the person exists, is a technician, is enabled and works in this area
    public PlatformUsers getTechnician(Long technicianId,TenantArea tenantArea){
        return getTechnicians(tenantArea).stream()
                .filter(technician->technician.getId().equals(technicianId))
                .findFirst()
                .orElseThrow(()->new ForbiddenException(TECHNICIAN_NOT_AVAILABLE));
    }
}
