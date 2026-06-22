package com.coditas.electricityservicemanagement.tenant.service;

import com.coditas.electricityservicemanagement.common.dto.response.PageResponse;
import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.AlreadyExistException;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterResponseForBill;
import com.coditas.electricityservicemanagement.tenant.entity.*;
import com.coditas.electricityservicemanagement.tenant.enums.CustomerMeterStatus;
import com.coditas.electricityservicemanagement.tenant.enums.MeterConnectionStatus;
import com.coditas.electricityservicemanagement.tenant.mappers.CustomerMeterMapper;
import com.coditas.electricityservicemanagement.tenant.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static com.coditas.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.coditas.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class CustomerMeterService {
    private final CustomerMeterRepository customerMeterRepository;
    private final MeterConnectionRepository meterConnectionRepository;
    private final CustomerRepository customerRepository;
    private final TenantAreaRepository tenantAreaRepository;
    private final CustomerMeterMapper customerMeterMapper;

    public SingleResponse installCustomerMeter(Long customerMeterConnectionId, Long technicianId) {

        CustomerMeterConnection customerMeterConnection=meterConnectionRepository.findById(customerMeterConnectionId)
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER_CONNECTION_NOT_FOUND));

        Customer customer=customerRepository.findByUsername(customerMeterConnection.getCustomer().getUsername())
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));

        CustomerMeter customerMeter=customerMeterRepository.findByCustomerMeterConnection_Id(customerMeterConnectionId)
                .orElse(null);
        if(!Objects.isNull(customerMeter)){
            throw new AlreadyExistException(CUSTOMER_METER+ALREADY_EXIST);
        }

        String meterId= UUID.randomUUID().toString().replace("-","").toUpperCase();
        CustomerMeter newCustomerMeter=CustomerMeter.builder()
                .customer(customer)
                .customerMeterConnection(customerMeterConnection)
                .meterNo(meterId.substring(0,10))
                .installationDate(LocalDateTime.now())
                .installedBy(technicianId)
                .customerMeterStatus(CustomerMeterStatus.ACTIVE)
                .build();
        customerMeterRepository.save(newCustomerMeter);
        customerMeterConnection.setConnectionStatus(MeterConnectionStatus.INSTALLED);
        meterConnectionRepository.save(customerMeterConnection);

        return SingleResponse.builder()
                .message(CUSTOMER_METER_INSTALLED)
                .build();
    }

    public PageResponse<CustomerMeterResponseForBill> getAllCustomerMeterForBilling(String areaName,int page,int size,String name,String sortDirection) {

        Sort sort =  sortDirection.equalsIgnoreCase("asc")
                ?Sort.by(name).ascending()
                : Sort.by(name).descending();
        Pageable pageable=PageRequest.of(page,size,sort);

        TenantArea tenantArea=tenantAreaRepository.findByName(areaName)
                .orElseThrow(()->new NotFoundException(TENANT_AREA+NOT_FOUND));

        Page<CustomerMeter>customerMeterList=customerMeterRepository.findByCustomerMeterConnection_CustomerAddress_TenantArea_Name(areaName,pageable);
        List<CustomerMeterResponseForBill>customerMeterResponseForBills= customerMeterList.getContent()
                .stream()
                .map(customerMeterMapper::customerMeterResponseForBill)
                .toList();
        return new PageResponse<>(customerMeterResponseForBills,page,size,customerMeterList.getTotalElements(),customerMeterList.getTotalPages(),customerMeterList.isLast());

    }

    public String getAreaNameFromCustomerMeter(String customerMeterNo) {

        CustomerMeter customerMeter=customerMeterRepository.findByMeterNo(customerMeterNo)
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER+NOT_FOUND));

        return customerMeter.getCustomerMeterConnection().getCustomerAddress().getTenantArea().getName();
    }

    public PageResponse<CustomerMeterResponse> getProviderCustomerMeters(String username, int page, int size, String name, String sortDirection) {
        Customer customer=customerRepository.findByUsername(username)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        Sort sort =  sortDirection.equalsIgnoreCase("asc")
                ?Sort.by(name).ascending()
                : Sort.by(name).descending();
        Pageable pageable= PageRequest.of(page,size,sort);

        Page<CustomerMeter>customerMeters=customerMeterRepository.findByCustomer_Id(customer.getId(),pageable);
        List<CustomerMeterResponse>customerMeterResponses=customerMeters.getContent().stream().map(customerMeterMapper::customerMeterResponse).toList();
        return new PageResponse<>(customerMeterResponses,page,size,customerMeters.getTotalElements(),customerMeters.getTotalPages(),customerMeters.isLast());
    }
}
