package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthenticationException;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.helper.CrmHelper;
import com.atharva.electricityservicemanagement.platform.dto.request.CustomerOnBoardRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.CrmMeterDetailsResponse;
import com.atharva.electricityservicemanagement.platform.entity.MasterCustomer;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.repository.MasterCustomerRepository;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterConnectionRequest;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.UNAUTHORIZED;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.TENANT;


@Service
@RequiredArgsConstructor
public class CrmService {
    private final PlatformUserRepository platformUserRepository;
    private static final Logger logger = LoggerFactory.getLogger(CrmService.class);
    private final TenantSchemaResolver tenantSchemaResolver;
    private final TenantRepository tenantRepository;
    private final MasterCustomerRepository masterCustomerRepository;
    private final CrmHelper crmHelper;

    public SingleResponse addCustomer(CustomerOnBoardRequest customerOnBoardRequest) {
        logger.info(TenantContext.getCurrentTenant());
        logger.info(TenantContext.getCurrentSchema());
        PlatformUsers customer=platformUserRepository.findByUsername(customerOnBoardRequest.getUsername())
                .orElseThrow(()->new AuthenticationException(USER_NOT_FOUND));

        Tenant tenant=tenantRepository.findById(customerOnBoardRequest.getTenantId())
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));

        if(!customer.getRoles().contains(RoleType.CUSTOMER)){
            throw new AuthorizationException(UNAUTHORIZED);
        }

        logger.info("Before Changing the Tenant Context");
        logger.info(TenantContext.getCurrentTenant());
        logger.info(TenantContext.getCurrentSchema());

        TenantContext.setCurrentTenant(customerOnBoardRequest.getTenantId());
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(customerOnBoardRequest.getTenantId()));

        logger.info("After Changing the Tenant Context");
        logger.info(TenantContext.getCurrentTenant());
        logger.info(TenantContext.getCurrentSchema());

        String message=crmHelper.addCustomer(customerOnBoardRequest);
        logger.info(TenantContext.getCurrentTenant());
        logger.info(TenantContext.getCurrentSchema());
        MasterCustomer masterCustomer=MasterCustomer.builder()
                .customer(customer)
                .tenant(tenant)
                .build();
        masterCustomerRepository.save(masterCustomer);
        return SingleResponse.builder()
                .message(message)
                .build();
    }

    public PageResponse<CrmMeterDetailsResponse> getMeterDetails(String tenantId,int page,int size,String name,String sortDirection) {
        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));
        TenantContext.setCurrentTenant(tenantId);
        String tenantSchema=tenantSchemaResolver.getTenantSchema(tenantId);
        TenantContext.setCurrentSchema(tenantSchema);

        return crmHelper.getMeterDetailsForCrm(page,size,name,sortDirection);
    }

    public SingleResponse createMeterConnection(MeterConnectionRequest meterConnectionRequest) {
        Tenant tenant=tenantRepository.findById(meterConnectionRequest.getTenantId())
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));
        TenantContext.setCurrentTenant(tenant.getId());
        String tenantSchema=tenantSchemaResolver.getTenantSchema(tenant.getId());
        TenantContext.setCurrentSchema(tenantSchema);
        return crmHelper.createMeterConnection(meterConnectionRequest);
    }
}
