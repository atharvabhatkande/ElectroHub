package com.coditas.electricityservicemanagement.platform.service;

import com.coditas.electricityservicemanagement.common.config.TenantContext;
import com.coditas.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.AuthorizationException;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.helper.BillerHelper;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterResponseForBill;
import com.coditas.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.coditas.electricityservicemanagement.platform.entity.Area;
import com.coditas.electricityservicemanagement.platform.entity.PlatformUsers;
import com.coditas.electricityservicemanagement.platform.entity.ServiceArea;
import com.coditas.electricityservicemanagement.platform.entity.Tenant;
import com.coditas.electricityservicemanagement.platform.enums.RoleType;
import com.coditas.electricityservicemanagement.platform.repository.ServiceAreaRepository;
import com.coditas.electricityservicemanagement.platform.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.coditas.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.coditas.electricityservicemanagement.platform.constants.AuthConstants.UNAUTHORIZED;
import static com.coditas.electricityservicemanagement.platform.constants.TenantConstants.TENANT;
import static com.coditas.electricityservicemanagement.platform.enums.RoleType.getHighestPriorityRole;

@Service
@RequiredArgsConstructor
public class BillerService {
    private final TenantRepository tenantRepository;
    private final ServiceAreaRepository serviceAreaRepository;
    private final TenantSchemaResolver tenantSchemaResolver;
    private final BillerHelper billerHelper;
    public List<CustomerMeterResponseForBill> getAllCustomerMeterForBilling(String tenantId, String areaName, PlatformUsers biller) {
        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));

        ServiceArea serviceArea=serviceAreaRepository.findByArea_NameAndEmployee_Id(areaName,biller.getId())
                .orElseThrow(()->new NotFoundException(SERVICE_AREA+NOT_FOUND));

        RoleType higherRole=getHighestPriorityRole(biller.getRoles());

        if(higherRole==RoleType.BILLER && !Objects.equals(serviceArea.getEmployee().getUsername(),biller.getUsername())){
            throw new AuthorizationException(UNAUTHORIZED);
        }

        TenantContext.setCurrentTenant(tenantId);
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));


        return billerHelper.getAllCustomerMeterForBilling(areaName);

    }

    public SingleResponse generateMeterReadings(String tenantId, String customerMeterNo, PlatformUsers biller) {
        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));
        TenantContext.setCurrentTenant(tenantId);
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));

        return billerHelper.generateMeterReadings(customerMeterNo,biller);

    }
}
