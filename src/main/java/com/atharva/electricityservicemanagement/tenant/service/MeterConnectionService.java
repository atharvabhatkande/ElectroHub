package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterConnectionRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterInstallationResponse;
import com.atharva.electricityservicemanagement.tenant.entity.*;
import com.atharva.electricityservicemanagement.tenant.enums.MeterConnectionStatus;
import com.atharva.electricityservicemanagement.tenant.mappers.MeterMapper;
import com.atharva.electricityservicemanagement.tenant.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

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

        CustomerAddress customerAddress=customerAddressRepository.findByIdAndCustomer_Id(meterConnectionRequest.getAddressId(),customer.getId())
                .orElseThrow(()->new NotFoundException(CUSTOMER_ADDRESS_NOT_VALID));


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
                .id(newCustomerMeterConnection.getId())
                .build();

    }

    public MeterInstallationResponse getMeterConnection(Long connectionId) {
        CustomerMeterConnection customerMeterConnection=meterConnectionRepository.findById(connectionId)
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER_CONNECTION_NOT_FOUND));
        return meterMapper.meterInstallationResponse(customerMeterConnection);
    }

    public List<MeterInstallationResponse> getMeterConnectionOfCustomer(Long customerId,int pageNo,int size) {
        Pageable pageable=PageRequests.of(pageNo,size);
        Page<CustomerMeterConnection> customerMeterConnections=meterConnectionRepository.findByCustomer_Id(customerId,pageable);

        return customerMeterConnections
                .stream()
                .map(meterMapper::meterInstallationResponse)
                .toList();

    }

    public PageResponse<CustomerMeterConnectionResponse> getCustomerMeterConnections(MeterConnectionStatus connectionStatus, String username, List<Long> tenantAreaIds, int pageNo,int size,String name,String sortDirection) {


        Pageable pageable=PageRequests.of(pageNo,size,name,sortDirection);
        Customer customer=customerRepository.findByUsername(username)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        Page<CustomerMeterConnection>customerMeterConnectionList=meterConnectionRepository.findByCustomer_IdAndCustomerAddress_TenantArea_IdInAndConnectionStatus(customer.getId(),tenantAreaIds,connectionStatus,pageable);

        List<CustomerMeterConnectionResponse> customerMeterConnectionResponses=customerMeterConnectionList.getContent().stream().map(meterMapper::customerMeterConnectionResponse).toList();

        return new PageResponse<>(customerMeterConnectionResponses,pageNo,size,customerMeterConnectionList.getTotalElements(),customerMeterConnectionList.getTotalPages(),customerMeterConnectionList.isLast());
    }

    public PageResponse<AllCustomerMeterConnectionResponse> getAllCustomerMeterConnections(MeterConnectionStatus connectionStatus, List<Long> tenantCityIds, int pageNo,int size,String name,String sortDirection) {

        Pageable pageable=PageRequests.of(pageNo,size,name,sortDirection);
        Page<CustomerMeterConnection>customerMeterConnections=meterConnectionRepository.findByCustomerAddress_TenantCity_IdInAndConnectionStatus(tenantCityIds,connectionStatus,pageable);

         List<AllCustomerMeterConnectionResponse>allCustomerMeterConnectionResponses=  meterMapper.allCustomerMeterConnectionResponseList(customerMeterConnections.getContent());
        return new PageResponse<>(allCustomerMeterConnectionResponses,pageNo,size,customerMeterConnections.getTotalElements(),customerMeterConnections.getTotalPages(),customerMeterConnections.isLast());
    }

    public PageResponse<CustomerMeterConnectionResponseForArea> getCustomerMeterConnectionsOfArea(MeterConnectionStatus connectionStatus, List<Long> tenantAreaIds, int pageNo,int size,String name,String sortDirection) {

        Pageable pageable=PageRequests.of(pageNo,size,name,sortDirection);
        Page<CustomerMeterConnection>customerMeterConnections=meterConnectionRepository.findByCustomerAddress_TenantArea_IdInAndConnectionStatus(tenantAreaIds,connectionStatus,pageable);
        List<CustomerMeterConnectionResponseForArea>customerMeterConnectionResponseForAreas= customerMeterConnections.stream().map(meterMapper::customerMeterConnectionResponseForArea).toList();
        return new PageResponse<>(customerMeterConnectionResponseForAreas,pageNo,size,customerMeterConnections.getTotalElements(),customerMeterConnections.getTotalPages(),customerMeterConnections.isLast());
    }

    public TenantArea getAreaOfConnection(Long connectionId,String customerEmail){
        CustomerMeterConnection customerMeterConnection=meterConnectionRepository.findById(connectionId)
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER_CONNECTION_NOT_FOUND));
        if(!Objects.equals(customerMeterConnection.getCustomer().getUsername(),customerEmail)){
            throw new NotFoundException(CUSTOMER_METER_CONNECTION_NOT_FOUND);
        }
        return customerMeterConnection.getCustomerAddress().getTenantArea();
    }

    public CustomerDetailsForInstallation getCustomerDetailsForInstallation(Long customerMeterConnectionId,Long customerMeterConnectionRequestId) {
        CustomerMeterConnection customerMeterConnection=meterConnectionRepository.findById(customerMeterConnectionId)
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER_CONNECTION_NOT_FOUND));

        return meterMapper.customerDetailsForInstallation(customerMeterConnection,customerMeterConnectionRequestId);
    }
}
