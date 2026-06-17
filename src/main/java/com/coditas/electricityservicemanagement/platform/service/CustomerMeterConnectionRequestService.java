package com.coditas.electricityservicemanagement.platform.service;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.helper.CityHeadHelper;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterConnectionRequestDto;
import com.coditas.electricityservicemanagement.platform.entity.PlatformUsers;
import com.coditas.electricityservicemanagement.platform.repository.CustomerMeterConnectionRequestRepository;
import com.coditas.electricityservicemanagement.platform.repository.PlatformUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import static com.coditas.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;


@Service
@RequiredArgsConstructor
public class CustomerMeterConnectionRequestService {
    private final CustomerMeterConnectionRequestRepository customerMeterConnectionRequestRepository;
    private CityHeadHelper cityHeadHelper;
    private final PlatformUserRepository platformUserRepository;
    public SingleResponse createCustomerMeterConnectionRequest(CustomerMeterConnectionRequestDto customerMeterConnectionRequestDto, String tenantId) {
        PlatformUsers customer=platformUserRepository.findByUsername(customerMeterConnectionRequestDto.getCustomerEmail())
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));

    }
}
