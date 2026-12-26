package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.ConflictException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.helper.CityHeadHelper;
import com.atharva.electricityservicemanagement.helper.LocationHelper;
import com.atharva.electricityservicemanagement.helper.WorkforceHelper;
import com.atharva.electricityservicemanagement.platform.dto.response.ConnectionRequestResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterConnectionRequestDto;
import com.atharva.electricityservicemanagement.platform.entity.Area;
import com.atharva.electricityservicemanagement.platform.entity.CustomerMeterConnectionRequest;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.enums.ConnectionRequestStatus;
import com.atharva.electricityservicemanagement.platform.repository.AreaRepository;
import com.atharva.electricityservicemanagement.platform.repository.CustomerMeterConnectionRequestRepository;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.tenant.entity.TenantArea;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.ACCESS_DENIED;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class CustomerMeterConnectionRequestService {
    private final CustomerMeterConnectionRequestRepository customerMeterConnectionRequestRepository;
    private final CityHeadHelper cityHeadHelper;
    private final LocationHelper locationHelper;
    private final WorkforceHelper workforceHelper;
    private final TenantSchemaResolver tenantSchemaResolver;
    private final AreaRepository areaRepository;
    private final PlatformUserRepository platformUserRepository;

    public SingleResponse createCustomerMeterConnectionRequest(CustomerMeterConnectionRequestDto request,PlatformUsers cityHead) {
        PlatformUsers customer=platformUserRepository.findByUsername(request.getCustomerEmail())
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        PlatformUsers technician=findTechnicianForConnection(request,cityHead);
        if(customerMeterConnectionRequestRepository.findByTenantIdAndCustomerMeterConnectionId(
                request.getTenantId(),request.getCustomerMeterConnectionId()).isPresent()){
            throw new AlreadyExistException(METER_CONNECTION_REQUEST_EXIST);
        }
        CustomerMeterConnectionRequest newRequest=CustomerMeterConnectionRequest.builder()
                .customerUser(customer)
                .technician(technician)
                .tenantId(request.getTenantId())
                .assignedBy(cityHead)
                .customerMeterConnectionId(request.getCustomerMeterConnectionId())
                .requestStatus(ConnectionRequestStatus.ASSIGNED)
                .createdAt(LocalDateTime.now())
                .assignedAt(LocalDateTime.now())
                .build();
        customerMeterConnectionRequestRepository.save(newRequest);
        return SingleResponse.builder()
                .message(METER_CONNECTION_REQUEST_CREATED)
                .id(newRequest.getId())
                .build();
    }

    public SingleResponse reassignTechnician(CustomerMeterConnectionRequestDto request,PlatformUsers cityHead) {
        PlatformUsers technician=findTechnicianForConnection(request,cityHead);
        CustomerMeterConnectionRequest connectionRequest=customerMeterConnectionRequestRepository.findByTenantIdAndCustomerMeterConnectionId(
                request.getTenantId(),request.getCustomerMeterConnectionId())
                .orElseThrow(()->new NotFoundException(METER_CONNECTION_REQUEST_NOT_FOUND));
        if(connectionRequest.getRequestStatus()==ConnectionRequestStatus.COMPLETED){
            throw new ConflictException(INSTALLATION_COMPLETED);
        }
        if(Objects.equals(connectionRequest.getTechnician().getId(),technician.getId())){
            throw new ConflictException(TECHNICIAN_ALREADY_ASSIGNED);
        }
        connectionRequest.setTechnician(technician);
        connectionRequest.setAssignedBy(cityHead);
        connectionRequest.setAssignedAt(LocalDateTime.now());
        customerMeterConnectionRequestRepository.save(connectionRequest);
        return SingleResponse.builder()
                .message(TECHNICIAN_ASSIGNED)
                .build();
    }

    public PageResponse<ConnectionRequestResponse> getAssignedRequests(String tenantId,int page,int size,String name,String sortDirection,PlatformUsers cityHead) {
        Page<CustomerMeterConnectionRequest> requests=customerMeterConnectionRequestRepository.findByAssignedBy_IdAndTenantId(
                cityHead.getId(),tenantId,PageRequests.of(page,size,name,sortDirection));
        List<ConnectionRequestResponse> requestResponses=requests.getContent().stream()
                .map(this::toDto)
                .toList();
        return new PageResponse<>(requestResponses,page,size,requests.getTotalElements(),requests.getTotalPages(),requests.isLast());
    }

    //the connection is stored in the tenant schema, the city head and the technician in the public schema
    private PlatformUsers findTechnicianForConnection(CustomerMeterConnectionRequestDto request,PlatformUsers cityHead){
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(request.getTenantId()));
        TenantContext.setCurrentTenant(request.getTenantId());
        TenantArea tenantArea=cityHeadHelper.getAreaOfConnection(request.getCustomerMeterConnectionId(),request.getCustomerEmail());
        Area area=areaRepository.findByName(tenantArea.getName()).stream()
                .filter(platformArea->locationHelper.isSameArea(platformArea,tenantArea))
                .findFirst()
                .orElseThrow(()->new NotFoundException(AREA+" "+NOT_FOUND));
        if(!Objects.equals(area.getCity().getCityHead().getUsername(),cityHead.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        return workforceHelper.getTechnician(request.getTechnicianId(),tenantArea);
    }

    private ConnectionRequestResponse toDto(CustomerMeterConnectionRequest request){
        return ConnectionRequestResponse.builder()
                .requestId(request.getId())
                .customerMeterConnectionId(request.getCustomerMeterConnectionId())
                .customerEmail(request.getCustomerUser().getUsername())
                .technicianId(request.getTechnician().getId())
                .technicianName(request.getTechnician().getFullName())
                .requestStatus(request.getRequestStatus())
                .assignedAt(request.getAssignedAt())
                .completedAt(request.getCompletedAt())
                .build();
    }
}
