package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.helper.TechnicianHelper;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerDetailsForInstallation;
import com.atharva.electricityservicemanagement.platform.entity.CustomerMeterConnectionRequest;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.repository.CustomerMeterConnectionRequestRepository;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import com.atharva.electricityservicemanagement.tenant.dto.request.ComplaintWorkRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterInstallationRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.ComplaintWorkResponse;
import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.ACCESS_DENIED;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.TENANT;
import static com.atharva.electricityservicemanagement.platform.enums.RoleType.TECHNICIAN;
import static com.atharva.electricityservicemanagement.platform.enums.RoleType.getHighestPriorityRole;

@Service
@RequiredArgsConstructor
public class TechnicianService {
    private final PlatformUserRepository platformUserRepository;
    private final CustomerMeterConnectionRequestRepository customerMeterConnectionRequestRepository;
    private final TechnicianHelper technicianHelper;
    private final StaffService staffService;
    private final TenantSchemaResolver tenantSchemaResolver;
    private final TenantRepository tenantRepository;


    public PageResponse<CustomerDetailsForInstallation> getMetersAssigned(Long technicianId, PlatformUsers platformUser, String tenantId,int page,int size,String name,String sortDirection) {
        PlatformUsers technician=platformUserRepository.findById(technicianId)
                .orElseThrow(()->new NotFoundException(TECHNICIAN+NOT_FOUND));

        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));

        RoleType higherRole=getHighestPriorityRole(platformUser.getRoles());

        if(!platformUser.getId().equals(technicianId)){
            if(higherRole==TECHNICIAN){
                throw new AuthorizationException(ACCESS_DENIED);
            }
            //a head may open only technicians of their own locations
            staffService.getStaffMember(technicianId,platformUser);
        }
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));

        Pageable pageable=PageRequests.of(page,size,name,sortDirection);
        Page<CustomerMeterConnectionRequest> customerMeterConnectionRequest=customerMeterConnectionRequestRepository.findByTechnician_IdAndTenantId(technician.getId(),tenantId,pageable);
        List<CustomerDetailsForInstallation>customerDetailsForInstallations= customerMeterConnectionRequest.stream().map(this::getInstallationDetails).toList();

        return new PageResponse<>(customerDetailsForInstallations,page,size,customerMeterConnectionRequest.getTotalElements(),customerMeterConnectionRequest.getTotalPages(),customerMeterConnectionRequest.isLast());

    }

    public SingleResponse installMeter(Long customerMeterConnectionRequestId, PlatformUsers technician, String tenantId, MeterInstallationRequest meterInstallationRequest) {
        CustomerMeterConnectionRequest customerMeterConnectionRequest=customerMeterConnectionRequestRepository
                .findById(customerMeterConnectionRequestId).orElseThrow(()->new NotFoundException(METER_CONNECTION_REQUEST_NOT_FOUND));
        Tenant tenant=tenantRepository.findById(tenantId)
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));

        if(!Objects.equals(technician.getUsername(),customerMeterConnectionRequest.getTechnician().getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }

        //ids repeat in every tenant schema, so the request must belong to the given tenant
        if(!Objects.equals(tenantId,customerMeterConnectionRequest.getTenantId())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        TenantContext.setCurrentTenant(tenantId);
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));
        return technicianHelper.helpInstallMeter(customerMeterConnectionRequest.getId(),technician.getId(),meterInstallationRequest.getInitialReading());
    }

    private CustomerDetailsForInstallation getInstallationDetails(CustomerMeterConnectionRequest request){
        CustomerDetailsForInstallation details=technicianHelper.getCustomerDetailsForInstallation(request.getCustomerMeterConnectionId(),request.getId());
        details.setRequestStatus(request.getRequestStatus());
        return details;
    }

    //the tenant id comes from the client, but the service returns only complaints of this technician
    public PageResponse<ComplaintWorkResponse> getComplaints(String tenantId,PlatformUsers technician,ComplaintStatus status,int page,int size,String name,String sortDirection) {
        switchToTenant(tenantId);
        return technicianHelper.getComplaints(technician.getId(),status,page,size,name,sortDirection);
    }

    public SingleResponse updateComplaint(String tenantId,Long complaintId,PlatformUsers technician,ComplaintWorkRequest complaintWorkRequest) {
        switchToTenant(tenantId);
        return technicianHelper.updateComplaint(complaintId,technician.getId(),complaintWorkRequest);
    }

    private void switchToTenant(String tenantId){
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));
        TenantContext.setCurrentTenant(tenantId);
    }
}
