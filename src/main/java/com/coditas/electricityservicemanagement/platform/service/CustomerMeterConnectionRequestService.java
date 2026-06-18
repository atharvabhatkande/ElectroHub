package com.coditas.electricityservicemanagement.platform.service;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.AlreadyExistException;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.helper.CityHeadHelper;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterConnectionRequestDto;
import com.coditas.electricityservicemanagement.platform.entity.CustomerMeterConnectionRequest;
import com.coditas.electricityservicemanagement.platform.entity.PlatformUsers;
import com.coditas.electricityservicemanagement.platform.entity.Tenant;
import com.coditas.electricityservicemanagement.platform.enums.ConnectionRequestStatus;
import com.coditas.electricityservicemanagement.platform.repository.CustomerMeterConnectionRequestRepository;
import com.coditas.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.coditas.electricityservicemanagement.platform.repository.TenantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;

import static com.coditas.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.coditas.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.coditas.electricityservicemanagement.platform.constants.TenantConstants.TENANT;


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
