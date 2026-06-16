package com.coditas.electricityservicemanagement.platform.service;

import com.coditas.electricityservicemanagement.common.config.TenantContext;
import com.coditas.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.AuthenticationException;
import com.coditas.electricityservicemanagement.common.exception.AuthorizationException;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.helper.CrmHelper;
import com.coditas.electricityservicemanagement.platform.dto.request.CustomerOnBoardRequest;
import com.coditas.electricityservicemanagement.platform.dto.response.CrmMeterDetailsResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.coditas.electricityservicemanagement.platform.entity.MasterCustomer;
import com.coditas.electricityservicemanagement.platform.entity.PlatformUsers;
import com.coditas.electricityservicemanagement.platform.entity.Tenant;
import com.coditas.electricityservicemanagement.platform.enums.RoleType;
import com.coditas.electricityservicemanagement.platform.repository.MasterCustomerRepository;
import com.coditas.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.coditas.electricityservicemanagement.platform.repository.TenantRepository;
import com.coditas.electricityservicemanagement.tenant.dto.request.MeterConnectionRequest;
import com.coditas.electricityservicemanagement.tenant.repository.MeterBillingPlanRepository;
import com.coditas.electricityservicemanagement.tenant.service.CustomerService;
import com.coditas.electricityservicemanagement.tenant.service.MeterBillingPlanService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

import static com.coditas.electricityservicemanagement.common.constants.ValidationConstants.NOT_FOUND;
import static com.coditas.electricityservicemanagement.platform.constants.AuthConstants.UNAUTHORIZED;
import static com.coditas.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.coditas.electricityservicemanagement.platform.constants.TenantConstants.TENANT;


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

    public List<CrmMeterDetailsResponse> getMeterDetails(String tenantId) {
        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));
        TenantContext.setCurrentTenant(tenantId);
        String tenantSchema=tenantSchemaResolver.getTenantSchema(tenantId);
        TenantContext.setCurrentSchema(tenantSchema);

        return crmHelper.getMeterDetailsForCrm();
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
