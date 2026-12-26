package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.helper.BillerHelper;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponseForBill;
import com.atharva.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.atharva.electricityservicemanagement.platform.entity.Area;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.ServiceArea;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.repository.ServiceAreaRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import com.atharva.electricityservicemanagement.tenant.dto.request.CustomerMeterBillRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterReadingRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingResponseForBiller;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.UNAUTHORIZED;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.TENANT;
import static com.atharva.electricityservicemanagement.platform.enums.RoleType.getHighestPriorityRole;

@Service
@RequiredArgsConstructor
public class BillerService {
    private final TenantRepository tenantRepository;
    private final ServiceAreaRepository serviceAreaRepository;
    private final TenantSchemaResolver tenantSchemaResolver;
    private final BillerHelper billerHelper;
    public PageResponse<CustomerMeterResponseForBill> getAllCustomerMeterForBilling(String tenantId, String areaName, PlatformUsers biller,int page,int size,String name,String sortDirection) {
        verifyTenant(tenantId);

        ServiceArea serviceArea=serviceAreaRepository.findByArea_NameAndEmployee_Id(areaName,biller.getId())
                .orElseThrow(()->new NotFoundException(SERVICE_AREA+NOT_FOUND));

        RoleType higherRole=getHighestPriorityRole(biller.getRoles());

        if(higherRole==RoleType.BILLER && !Objects.equals(serviceArea.getEmployee().getUsername(),biller.getUsername())){
            throw new AuthorizationException(UNAUTHORIZED);
        }

        changeSchema(tenantId);
        return billerHelper.getAllCustomerMeterForBilling(areaName,page,size,name,sortDirection);

    }

    public SingleResponse generateMeterReadings(String tenantId, MeterReadingRequest meterReadingRequest, PlatformUsers biller) {
        verifyTenant(tenantId);
        changeSchema(tenantId);
        return billerHelper.generateMeterReadings(meterReadingRequest,biller);

    }

    public SingleResponse generateMeterBill(String tenantId, CustomerMeterBillRequest customerMeterBillRequest, PlatformUsers biller) {
        verifyTenant(tenantId);
        changeSchema(tenantId);

        return billerHelper.generateMeterBill(customerMeterBillRequest,biller);
    }

    public PageResponse<MeterReadingResponseForBiller> getMeterReadings(String tenantId, String areaName, PlatformUsers biller, Long billerId, int page, int size, String name, String sortDirection) {
        verifyTenant(tenantId);
        changeSchema(tenantId);
        return billerHelper.getMeterReadings(areaName,biller,billerId,page,size,name,sortDirection);
    }

    private void verifyTenant(String tenantId){
        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));
    }

    private void changeSchema(String tenantId){
        TenantContext.setCurrentTenant(tenantId);
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));
    }


}
