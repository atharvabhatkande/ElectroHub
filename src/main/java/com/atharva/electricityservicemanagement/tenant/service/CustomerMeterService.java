package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.ConflictException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponseForBill;
import com.atharva.electricityservicemanagement.platform.entity.CustomerMeterConnectionRequest;
import com.atharva.electricityservicemanagement.platform.enums.ConnectionRequestStatus;
import com.atharva.electricityservicemanagement.platform.repository.CustomerMeterConnectionRequestRepository;
import com.atharva.electricityservicemanagement.tenant.entity.*;
import com.atharva.electricityservicemanagement.tenant.enums.CustomerMeterStatus;
import com.atharva.electricityservicemanagement.tenant.enums.MeterConnectionStatus;
import com.atharva.electricityservicemanagement.tenant.mappers.CustomerMeterMapper;
import com.atharva.electricityservicemanagement.tenant.repository.*;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.METER_CONNECTION_REQUEST_NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class CustomerMeterService {
    private final CustomerMeterRepository customerMeterRepository;
    private final MeterConnectionRepository meterConnectionRepository;
    private final CustomerRepository customerRepository;
    private final CustomerMeterConnectionRequestRepository connectionRequestRepository;
    private final CustomerMeterMapper customerMeterMapper;

    //The request is in the public schema, the meter in the tenant schema. Both are in the same database and reachable from
    //the tenant session, so one transaction saves both or nothing
    @Transactional
    public SingleResponse installCustomerMeter(Long connectionRequestId, Long technicianId, Long initialReading) {
        CustomerMeterConnectionRequest connectionRequest=connectionRequestRepository.findById(connectionRequestId)
                .orElseThrow(()->new NotFoundException(METER_CONNECTION_REQUEST_NOT_FOUND));
        Long customerMeterConnectionId=connectionRequest.getCustomerMeterConnectionId();

        CustomerMeterConnection customerMeterConnection=meterConnectionRepository.findById(customerMeterConnectionId)
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER_CONNECTION_NOT_FOUND));

        Customer customer=customerRepository.findByUsername(customerMeterConnection.getCustomer().getUsername())
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));

        CustomerMeter customerMeter=customerMeterRepository.findByCustomerMeterConnection_Id(customerMeterConnectionId)
                .orElse(null);
        if(!Objects.isNull(customerMeter)){
            throw new AlreadyExistException(CUSTOMER_METER+ALREADY_EXIST);
        }
        if(customerMeterConnection.getConnectionStatus()!=MeterConnectionStatus.PENDING){
            throw new ConflictException(CONNECTION_NOT_PENDING);
        }

        String meterId= UUID.randomUUID().toString().replace("-","").toUpperCase();
        CustomerMeter newCustomerMeter=CustomerMeter.builder()
                .customer(customer)
                .customerMeterConnection(customerMeterConnection)
                .meterNo(meterId.substring(0,10))
                .installationDate(LocalDateTime.now())
                .installedBy(technicianId)
                .initialReading(initialReading)
                .customerMeterStatus(CustomerMeterStatus.ACTIVE)
                .build();
        customerMeterRepository.save(newCustomerMeter);
        customerMeterConnection.setConnectionStatus(MeterConnectionStatus.INSTALLED);
        meterConnectionRepository.save(customerMeterConnection);
        connectionRequest.setRequestStatus(ConnectionRequestStatus.COMPLETED);
        connectionRequest.setCompletedAt(LocalDateTime.now());

        return SingleResponse.builder()
                .message(CUSTOMER_METER_INSTALLED)
                .id(newCustomerMeter.getId())
                .build();
    }

    public PageResponse<CustomerMeterResponseForBill> getAllCustomerMeterForBilling(List<Long> tenantAreaIds,int page,int size,String name,String sortDirection) {

        Pageable pageable=PageRequests.of(page,size,name,sortDirection);


        Page<CustomerMeter>customerMeterList=customerMeterRepository.findByCustomerMeterConnection_CustomerAddress_TenantArea_IdIn(tenantAreaIds,pageable);
        List<CustomerMeterResponseForBill>customerMeterResponseForBills= customerMeterList.getContent()
                .stream()
                .map(customerMeterMapper::customerMeterResponseForBill)
                .toList();
        return new PageResponse<>(customerMeterResponseForBills,page,size,customerMeterList.getTotalElements(),customerMeterList.getTotalPages(),customerMeterList.isLast());

    }

    public TenantArea getAreaOfCustomerMeter(String customerMeterNo) {

        CustomerMeter customerMeter=customerMeterRepository.findByMeterNo(customerMeterNo)
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER+NOT_FOUND));

        return customerMeter.getCustomerMeterConnection().getCustomerAddress().getTenantArea();
    }

    public PageResponse<CustomerMeterResponse> getProviderCustomerMeters(String username, int page, int size, String name, String sortDirection) {
        Customer customer=customerRepository.findByUsername(username)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        Pageable pageable=PageRequests.of(page,size,name,sortDirection);

        Page<CustomerMeter>customerMeters=customerMeterRepository.findByCustomer_Id(customer.getId(),pageable);
        List<CustomerMeterResponse>customerMeterResponses=customerMeters.getContent().stream().map(customerMeterMapper::customerMeterResponse).toList();
        return new PageResponse<>(customerMeterResponses,page,size,customerMeters.getTotalElements(),customerMeters.getTotalPages(),customerMeters.isLast());
    }
}
