package com.coditas.electricityservicemanagement.tenant.service;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.AlreadyExistException;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.coditas.electricityservicemanagement.tenant.dto.request.MeterConnectionRequest;
import com.coditas.electricityservicemanagement.tenant.dto.response.MeterInstallationResponse;
import com.coditas.electricityservicemanagement.tenant.entity.*;
import com.coditas.electricityservicemanagement.tenant.enums.MeterConnectionStatus;
import com.coditas.electricityservicemanagement.tenant.mappers.MeterMapper;
import com.coditas.electricityservicemanagement.tenant.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.coditas.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.coditas.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class MeterConnectionService {

    private final MeterConnectionRepository meterConnectionRepository;
    private final CustomerRepository customerRepository;
    private final MeterTypeRepository meterTypeRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final MeterMapper meterMapper;



    public SingleResponse createMeterConnection(MeterConnectionRequest meterConnectionRequest) {
        Customer customer=customerRepository.findByUsername(meterConnectionRequest.getCustomerEmail())
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        MeterType meterType=meterTypeRepository.findById(meterConnectionRequest.getMeterTypeId())
                .orElseThrow(()->new NotFoundException(METER_TYPE+NOT_FOUND));

        CustomerAddress customerAddress=customerAddressRepository.findById(meterConnectionRequest.getAddressId())
                .orElseThrow(()->new NotFoundException(CUSTOMER_ADDRESS_NOT_FOUND));

        CustomerMeterConnection customerMeterConnection=meterConnectionRepository.findByCustomer_IdAndCustomerAddress_Id(
                customer.getId(),
                customerAddress.getId())
                .orElse(null);

        if(!Objects.isNull(customerMeterConnection)){
            throw new AlreadyExistException(CUSTOMER_METER_CONNECTION);
        }

        CustomerMeterConnection newCustomerMeterConnection=CustomerMeterConnection.builder()
                .customer(customer)
                .customerAddress(customerAddress)
                .meterType(meterType)
                .connectionStatus(MeterConnectionStatus.PENDING)
                .build();

        meterConnectionRepository.save(newCustomerMeterConnection);

        return SingleResponse.builder()
                .message(CUSTOMER_METER_CONNECTION_CREATED)
                .build();

    }

    public MeterInstallationResponse getMeterConnection(Long connectionId) {
        CustomerMeterConnection customerMeterConnection=meterConnectionRepository.findById(connectionId)
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER_CONNECTION_NOT_FOUND));
        return meterMapper.meterInstallationResponse(customerMeterConnection);
    }

    public List<MeterInstallationResponse> getMeterConnectionOfCustomer(Long customerId,int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);
        Page<CustomerMeterConnection> customerMeterConnections=meterConnectionRepository.findByCustomer_Id(customerId,pageable);

        return customerMeterConnections
                .stream()
                .map(meterMapper::meterInstallationResponse)
                .toList();

    }
}
