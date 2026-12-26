package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.BadRequestException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.request.CustomerOnBoardRequest;
import com.atharva.electricityservicemanagement.platform.entity.MasterCustomer;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.repository.MasterCustomerRepository;
import com.atharva.electricityservicemanagement.tenant.dto.request.CustomerUpdateRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.*;
import com.atharva.electricityservicemanagement.tenant.entity.*;
import com.atharva.electricityservicemanagement.tenant.mappers.CustomerMapper;
import com.atharva.electricityservicemanagement.tenant.repository.*;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.ACCESS_DENIED;
import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class CustomerService {
    private static final List<String> SORT_FIELDS=List.of("id","name","username");

    private final CustomerRepository customerRepository;
    private final CustomerAddressRepository customerAddressRepository;
    private final MeterConnectionRepository meterConnectionRepository;
    private final CustomerMeterRepository customerMeterRepository;
    private final TenantAreaRepository tenantAreaRepository;
    private final MasterCustomerRepository masterCustomerRepository;
    private final CustomerMapper customerMapper;

    /**
     * Saves the customer, the address and the link between customer and provider. CrmService switched to the tenant
     * schema before this transaction started. The link is in the public schema, which is also reachable from here,
     * so a failure of any step undoes all of them.
     */
    @Transactional
    public SingleResponse addCustomer(CustomerOnBoardRequest request,PlatformUsers platformCustomer,Tenant tenant,Long addedBy) {
        if(customerRepository.findByUsername(request.getUsername()).isPresent()){
            throw new AlreadyExistException(CUSTOMER+ALREADY_EXIST);
        }
        TenantArea area=findArea(request);
        Customer customer=customerRepository.save(Customer.builder()
                .username(request.getUsername())
                .name(request.getCustomerName().trim())
                .mobileNo(request.getMobileNo())
                .isActive(true)
                .build());
        customerAddressRepository.save(CustomerAddress.builder()
                .customer(customer)
                .tenantArea(area)
                .tenantCity(area.getCity())
                .tenantDistrict(area.getCity().getDistrict())
                .tenantState(area.getCity().getDistrict().getState())
                .addressLine(request.getAddressLine())
                .landMark(request.getLandMark())
                .build());
        masterCustomerRepository.save(MasterCustomer.builder()
                .customer(platformCustomer)
                .tenant(tenant)
                .addedBy(addedBy)
                .build());
        return SingleResponse.builder()
                .message(CUSTOMER_ONBOARDED)
                .id(customer.getId())
                .build();
    }

    //the area decides the location, the other three ids must agree with it
    private TenantArea findArea(CustomerOnBoardRequest request) {
        TenantArea area=tenantAreaRepository.findById(request.getAreaId())
                .orElseThrow(()->new NotFoundException(TENANT_AREA+NOT_FOUND));
        TenantCity city=area.getCity();
        if(!Objects.equals(city.getId(),request.getCityId())){
            throw new BadRequestException(TENANT_CITY+INVALID);
        }
        if(!Objects.equals(city.getDistrict().getId(),request.getDistrictId())){
            throw new BadRequestException(TENANT_DISTRICT+INVALID);
        }
        if(!Objects.equals(city.getDistrict().getState().getId(),request.getStateId())){
            throw new BadRequestException(TENANT_STATE+INVALID);
        }
        return area;
    }

    //userId is the platform user whose customers are listed, null means every customer of this tenant
    public PageResponse<CustomerResponse> getCustomers(String search,Long cityId,Long areaId,int page,int size,String name,String sortDirection,Long userId) {
        Pageable pageable=PageRequests.of(page,size,name,sortDirection,SORT_FIELDS);
        Page<Customer> customers=customerRepository.findCustomers(search.trim(),cityId,areaId,TenantContext.getCurrentTenant(),userId,pageable);
        List<CustomerResponse> customerResponses=customers.getContent().stream()
                .map(customerMapper::customerResponse)
                .toList();
        return new PageResponse<>(customerResponses,page,size,customers.getTotalElements(),customers.getTotalPages(),customers.isLast());
    }

    public CustomerDetailsResponse getCustomer(Long customerId,Long userId) {
        return createDetails(findVisibleCustomer(customerId,userId));
    }

    //for the customer: the username comes from the token
    public CustomerDetailsResponse getOwnDetails(String username) {
        return createDetails(findByUsername(username));
    }

    @Transactional
    public SingleResponse updateCustomer(Long customerId,CustomerUpdateRequest request,Long userId) {
        Customer customer=findVisibleCustomer(customerId,userId);
        customer.setName(request.getCustomerName().trim());
        customer.setMobileNo(request.getMobileNo());
        return SingleResponse.builder()
                .message(CUSTOMER_UPDATED)
                .build();
    }

    public void verifyAccess(String username,Long userId) {
        findVisibleCustomer(findByUsername(username).getId(),userId);
    }

    private Customer findByUsername(String username) {
        return customerRepository.findByUsername(username)
                .orElseThrow(()->new NotFoundException(CUSTOMER+NOT_FOUND));
    }

    private Customer findVisibleCustomer(Long customerId,Long userId) {
        Customer customer=customerRepository.findById(customerId)
                .orElseThrow(()->new NotFoundException(CUSTOMER+NOT_FOUND));
        if(userId!=null && !customerRepository.isVisibleToUser(customerId,TenantContext.getCurrentTenant(),userId)){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        return customer;
    }

    private CustomerDetailsResponse createDetails(Customer customer) {
        List<CustomerAddressResponse> addresses=customerAddressRepository.findByCustomer_IdOrderById(customer.getId()).stream()
                .map(customerMapper::addressResponse)
                .toList();
        List<CustomerConnectionResponse> connections=meterConnectionRepository.findByCustomer_IdOrderById(customer.getId()).stream()
                .map(connection->customerMapper.connectionResponse(connection,
                        customerMeterRepository.findByCustomerMeterConnection_Id(connection.getId()).orElse(null)))
                .toList();
        return customerMapper.customerDetailsResponse(customer,addresses,connections);
    }
}
