package com.atharva.electricityservicemanagement.tenant.mappers;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.tenant.dto.response.*;
import com.atharva.electricityservicemanagement.tenant.entity.Complaint;
import com.atharva.electricityservicemanagement.tenant.entity.ComplaintAssignment;
import com.atharva.electricityservicemanagement.tenant.entity.CustomerAddress;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ComplaintMapper {
    private final CustomerMapper customerMapper;

    public ComplaintResponse complaintResponse(Complaint complaint){
        PlatformUsers technician=complaint.getTechnician();
        return ComplaintResponse.builder()
                .complaintId(complaint.getId())
                .customerId(complaint.getCustomer().getId())
                .customerName(complaint.getCustomer().getName())
                .meterNo(complaint.getCustomerMeter().getMeterNo())
                .area(getAddress(complaint).getTenantArea().getName())
                .description(complaint.getDescription())
                .status(complaint.getComplaintStatus())
                .handlerRole(complaint.getHandlerRole())
                .technicianId(technician==null ? null : technician.getId())
                .technicianName(technician==null ? null : technician.getFullName())
                .createdAt(complaint.getCreatedAt())
                .resolvedAt(complaint.getResolvedAt())
                .resolutionNote(complaint.getResolutionNote())
                .build();
    }

    public ComplaintDetailsResponse complaintDetailsResponse(Complaint complaint,List<ComplaintAssignment> assignments){
        return ComplaintDetailsResponse.builder()
                .complaint(complaintResponse(complaint))
                .customerMobileNo(complaint.getCustomer().getMobileNo())
                .address(customerMapper.addressResponse(getAddress(complaint)))
                .assignments(assignments.stream().map(this::assignmentResponse).toList())
                .build();
    }

    //only what a technician needs for the visit
    public ComplaintWorkResponse complaintWorkResponse(Complaint complaint){
        return ComplaintWorkResponse.builder()
                .complaintId(complaint.getId())
                .description(complaint.getDescription())
                .status(complaint.getComplaintStatus())
                .customerName(complaint.getCustomer().getName())
                .customerMobileNo(complaint.getCustomer().getMobileNo())
                .meterNo(complaint.getCustomerMeter().getMeterNo())
                .address(customerMapper.addressResponse(getAddress(complaint)))
                .build();
    }

    public TechnicianResponse technicianResponse(PlatformUsers technician){
        return new TechnicianResponse(technician.getId(),technician.getFullName(),technician.getUsername());
    }

    private ComplaintAssignmentResponse assignmentResponse(ComplaintAssignment assignment){
        return ComplaintAssignmentResponse.builder()
                .technicianId(assignment.getTechnician().getId())
                .technicianName(assignment.getTechnician().getFullName())
                .technicianEmail(assignment.getTechnician().getUsername())
                .assignedBy(assignment.getAssignedBy().getUsername())
                .assignedAt(assignment.getAssignedAt())
                .completedAt(assignment.getCompletedAt())
                .note(assignment.getNote())
                .build();
    }

    private CustomerAddress getAddress(Complaint complaint){
        return complaint.getCustomerMeter().getCustomerMeterConnection().getCustomerAddress();
    }
}
