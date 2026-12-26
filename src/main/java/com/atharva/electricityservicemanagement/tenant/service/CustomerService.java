package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.ForbiddenException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.platform.dto.request.CustomerOnBoardRequest;
import com.atharva.electricityservicemanagement.tenant.entity.*;
import com.atharva.electricityservicemanagement.tenant.repository.*;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.Objects;

import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.NOT_FOUND;
import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private final CustomerRepository customerRepository;

    private final TenantStateRepository tenantStateRepository;
    private final TenantDistrictRepository tenantDistrictRepository;
    private final TenantCityRepository tenantCityRepository;
    private final TenantAreaRepository tenantAreaRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private static final Logger logger = LoggerFactory.getLogger(CustomerService.class);

    public String addCustomer(CustomerOnBoardRequest customerOnBoardRequest) {
       logger.info(TenantContext.getCurrentTenant());
       logger.info(TenantContext.getCurrentSchema());

        Customer customer=customerRepository.findByUsername(customerOnBoardRequest.getUsername())
                .orElse(null);
        if(!Objects.isNull(customer)){
            throw new AlreadyExistException(CUSTOMER+ALREADY_EXIST);
        }
        TenantState tenantState=tenantStateRepository.findById(customerOnBoardRequest.getStateId())
                .orElseThrow(()->new NotFoundException(TENANT_STATE+NOT_FOUND));
        TenantDistrict tenantDistrict=tenantDistrictRepository.findById(customerOnBoardRequest.getDistrictId())
                .orElseThrow(()->new NotFoundException(TENANT_DISTRICT+NOT_FOUND));
        TenantCity tenantCity=tenantCityRepository.findById(customerOnBoardRequest.getCityId())
                .orElseThrow(()->new NotFoundException(TENANT_CITY+NOT_FOUND));
        TenantArea tenantArea=tenantAreaRepository.findById(customerOnBoardRequest.getAreaId())
                .orElseThrow(()->new NotFoundException(TENANT_AREA+NOT_FOUND));

        if(!Objects.equals(tenantArea.getCity().getId(),customerOnBoardRequest.getCityId())){
            throw new ForbiddenException(TENANT_CITY+INVALID);
        }
        if(!Objects.equals(tenantArea.getCity().getDistrict().getId(),customerOnBoardRequest.getDistrictId())){
            throw new ForbiddenException(TENANT_DISTRICT+INVALID);
        }
        if(!Objects.equals(tenantArea.getCity().getDistrict().getState().getId(),customerOnBoardRequest.getStateId())){
            throw new ForbiddenException(TENANT_STATE+INVALID);
        }

        Customer newCustomer=Customer.builder()
                .username(customerOnBoardRequest.getUsername())
                .name(customerOnBoardRequest.getCustomerName())
                .mobileNo(customerOnBoardRequest.getMobileNo())
                .isActive(true)
                .build();
        customerRepository.save(newCustomer);

        CustomerAddress customerAddress=CustomerAddress.builder()
                .customer(newCustomer)
                .tenantState(tenantState)
                .tenantDistrict(tenantDistrict)
                .tenantCity(tenantCity)
                .tenantArea(tenantArea)
                .addressLine(customerOnBoardRequest.getAddressLine())
                .landMark(customerOnBoardRequest.getLandMark())
                .build();

      customerAddressRepository.save(customerAddress);

        return CUSTOMER_ONBOARDED;
    }
}
