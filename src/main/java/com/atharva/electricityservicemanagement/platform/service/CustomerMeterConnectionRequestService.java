package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.helper.CityHeadHelper;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterConnectionRequestDto;
import com.atharva.electricityservicemanagement.platform.entity.CustomerMeterConnectionRequest;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.ConnectionRequestStatus;
import com.atharva.electricityservicemanagement.platform.repository.CustomerMeterConnectionRequestRepository;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.TENANT;


@Service
@RequiredArgsConstructor
public class CustomerMeterConnectionRequestService {
    private final CustomerMeterConnectionRequestRepository customerMeterConnectionRequestRepository;
    private CityHeadHelper cityHeadHelper;
    private final PlatformUserRepository platformUserRepository;
    private final TenantRepository tenantRepository;
    public SingleResponse createCustomerMeterConnectionRequest(CustomerMeterConnectionRequestDto customerMeterConnectionRequestDto,PlatformUsers cityHead) {
        PlatformUsers customer=platformUserRepository.findByUsername(customerMeterConnectionRequestDto.getCustomerEmail())
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));

        PlatformUsers technician=platformUserRepository.findById(customerMeterConnectionRequestDto.getTechnicianId())
                .orElseThrow(()->new NotFoundException(TECHNICIAN_NOT_FOUND));

        Tenant tenant=tenantRepository.findById(customerMeterConnectionRequestDto.getTenantId())
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));

        CustomerMeterConnectionRequest customerMeterConnectionRequest=customerMeterConnectionRequestRepository.findByTenantIdAndCustomerMeterConnectionId(
                customerMeterConnectionRequestDto.getTenantId(),customerMeterConnectionRequestDto.getCustomerMeterConnectionId()).orElse(null);

        if(!Objects.isNull(customerMeterConnectionRequest)){
            throw new AlreadyExistException(METER_CONNECTION_REQUEST_EXIST);
        }


        CustomerMeterConnectionRequest newCustomerMeterConnectionRequest=CustomerMeterConnectionRequest.builder()
                .customerUser(customer)
                .technician(technician)
                .tenantId(tenant.getId())
                .assignedBy(cityHead)
                .customerMeterConnectionId(customerMeterConnectionRequestDto.getCustomerMeterConnectionId())
                .requestStatus(ConnectionRequestStatus.ASSIGNED)
                .createdAt(LocalDateTime.now())
                .assignedAt(LocalDateTime.now())
                .build();

        customerMeterConnectionRequestRepository.save(newCustomerMeterConnectionRequest);

        return SingleResponse.builder()
                .message(METER_CONNECTION_REQUEST_CREATED)
                .build();

    }
}
