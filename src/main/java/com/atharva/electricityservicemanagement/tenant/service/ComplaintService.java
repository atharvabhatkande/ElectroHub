package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.BadRequestException;
import com.atharva.electricityservicemanagement.common.exception.ConflictException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.helper.WorkforceHelper;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.tenant.dto.request.ComplaintRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.ComplaintWorkRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.*;
import com.atharva.electricityservicemanagement.tenant.entity.*;
import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import com.atharva.electricityservicemanagement.tenant.mappers.ComplaintMapper;
import com.atharva.electricityservicemanagement.tenant.repository.*;
import com.atharva.electricityservicemanagement.tenant.repository.BpoAreaRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.TECHNICIAN_ALREADY_ASSIGNED;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.ACCESS_DENIED;
import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

/**
 * PENDING -> ASSIGNED -> IN_PROGRESS -> FIXED -> RESOLVED
 * If the customer is not satisfied, or nobody can be sent, the complaint becomes ESCALATED and the next level assigns again.
 * Every method that changes a complaint locks its row first, so the status it checks cannot change meanwhile.
 */
@Service
@RequiredArgsConstructor
public class ComplaintService {
    private static final List<String> SORT_FIELDS=List.of("id","createdAt");

    private final ComplaintRepository complaintRepository;
    private final ComplaintAssignmentRepository complaintAssignmentRepository;
    private final CustomerRepository customerRepository;
    private final CustomerMeterRepository customerMeterRepository;
    private final BpoAreaRepository bpoAreaRepository;
    private final WorkforceHelper workforceHelper;
    private final ComplaintMapper complaintMapper;

    //---------- customer: the username comes from the token

    @Transactional
    public SingleResponse createComplaint(String username,ComplaintRequest request) {
        Customer customer=findCustomer(username);
        CustomerMeter customerMeter=customerMeterRepository.findById(request.getCustomerMeterId())
                .filter(meter->Objects.equals(meter.getCustomer().getId(),customer.getId()))
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER+NOT_FOUND));
        Complaint complaint=complaintRepository.save(Complaint.builder()
                .customer(customer)
                .customerMeter(customerMeter)
                .description(request.getDescription().trim())
                .complaintStatus(ComplaintStatus.PENDING)
                .handlerRole(RoleType.PERSONNEL)
                .createdAt(LocalDateTime.now())
                .build());
        return createResponse(COMPLAINT_CREATED,complaint.getId());
    }

    public PageResponse<ComplaintResponse> getComplaintsOfCustomer(String username,ComplaintStatus status,int page,int size,String name,String sortDirection) {
        Long customerId=findCustomer(username).getId();
        Pageable pageable=PageRequests.of(page,size,name,sortDirection,SORT_FIELDS);
        return createPage(complaintRepository.findComplaints(status,null,customerId,null,null,pageable),complaintMapper::complaintResponse);
    }

    public ComplaintResponse getComplaintOfCustomer(String username,Long complaintId) {
        Complaint complaint=findComplaint(complaintId);
        if(!Objects.equals(complaint.getCustomer().getUsername(),username)){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        return complaintMapper.complaintResponse(complaint);
    }

    //---------- staff of the provider. Call centre staff see and change only complaints of their areas

    public PageResponse<ComplaintResponse> getComplaints(TenantUsers staff,ComplaintStatus status,RoleType handlerRole,Long customerId,int page,int size,String name,String sortDirection) {
        Pageable pageable=PageRequests.of(page,size,name,sortDirection,SORT_FIELDS);
        Long staffId=isCallCentreStaff(staff) ? staff.getId() : null;
        Page<Complaint> complaints=complaintRepository.findComplaints(status,handlerRole,customerId,null,staffId,pageable);
        return createPage(complaints,complaintMapper::complaintResponse);
    }

    public ComplaintDetailsResponse getComplaint(Long complaintId,TenantUsers staff) {
        Complaint complaint=findComplaint(complaintId);
        verifyArea(complaint,staff);
        return complaintMapper.complaintDetailsResponse(complaint,
                complaintAssignmentRepository.findByComplaint_IdOrderById(complaintId));
    }

    public List<TechnicianResponse> getAvailableTechnicians(Long complaintId,TenantUsers staff) {
        Complaint complaint=findComplaint(complaintId);
        verifyArea(complaint,staff);
        return workforceHelper.getTechnicians(getArea(complaint)).stream()
                .map(complaintMapper::technicianResponse)
                .toList();
    }

    //also used to send another technician
    @Transactional
    public SingleResponse assignTechnician(Long complaintId,Long technicianId,TenantUsers staff) {
        Complaint complaint=findForHandling(complaintId,staff);
        PlatformUsers technician=workforceHelper.getTechnician(technicianId,getArea(complaint));
        if(isWorkOpen(complaint) && Objects.equals(complaint.getTechnician().getId(),technicianId)){
            throw new ConflictException(TECHNICIAN_ALREADY_ASSIGNED);
        }
        complaint.setTechnician(technician);
        complaint.setPersonnel(staff);
        complaint.setComplaintStatus(ComplaintStatus.ASSIGNED);
        complaintAssignmentRepository.save(ComplaintAssignment.builder()
                .complaint(complaint)
                .technician(technician)
                .assignedBy(staff)
                .assignedAt(LocalDateTime.now())
                .build());
        return createResponse(COMPLAINT_ASSIGNED,null);
    }

    @Transactional
    public SingleResponse escalate(Long complaintId,TenantUsers staff) {
        Complaint complaint=findForHandling(complaintId,staff);
        if(complaint.getComplaintStatus()!=ComplaintStatus.PENDING && complaint.getComplaintStatus()!=ComplaintStatus.FIXED){
            throw new ConflictException(COMPLAINT_NOT_ESCALATABLE);
        }
        if(complaint.getHandlerRole()==RoleType.HIGHER_MANAGER){
            throw new ConflictException(COMPLAINT_HIGHEST_LEVEL);
        }
        boolean isAtFirstLevel=complaint.getHandlerRole()==RoleType.PERSONNEL;
        complaint.setHandlerRole(isAtFirstLevel ? RoleType.MANAGER : RoleType.HIGHER_MANAGER);
        complaint.setPersonnel(staff);
        complaint.setComplaintStatus(ComplaintStatus.ESCALATED);
        return createResponse(COMPLAINT_ESCALATED,null);
    }

    //after the customer confirmed that the problem is gone
    @Transactional
    public SingleResponse resolve(Long complaintId,String resolutionNote,TenantUsers staff) {
        Complaint complaint=findForHandling(complaintId,staff);
        if(complaint.getComplaintStatus()!=ComplaintStatus.FIXED){
            throw new ConflictException(COMPLAINT_NOT_FIXED);
        }
        complaint.setPersonnel(staff);
        complaint.setComplaintStatus(ComplaintStatus.RESOLVED);
        complaint.setResolutionNote(resolutionNote.trim());
        complaint.setResolvedAt(LocalDateTime.now());
        return createResponse(COMPLAINT_RESOLVED,null);
    }

    //---------- technician: the id comes from the token

    public PageResponse<ComplaintWorkResponse> getWorkOfTechnician(Long technicianId,ComplaintStatus status,int page,int size,String name,String sortDirection) {
        Pageable pageable=PageRequests.of(page,size,name,sortDirection,SORT_FIELDS);
        Page<Complaint> complaints=complaintRepository.findComplaints(status,null,null,technicianId,null,pageable);
        return createPage(complaints,complaintMapper::complaintWorkResponse);
    }

    @Transactional
    public SingleResponse updateWork(Long complaintId,Long technicianId,ComplaintWorkRequest request) {
        Complaint complaint=complaintRepository.findForUpdate(complaintId)
                .orElseThrow(()->new NotFoundException(COMPLAINT+NOT_FOUND));
        if(complaint.getTechnician()==null || !Objects.equals(complaint.getTechnician().getId(),technicianId)){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        ComplaintStatus newStatus=request.getStatus();
        if(newStatus!=ComplaintStatus.IN_PROGRESS && newStatus!=ComplaintStatus.FIXED){
            throw new BadRequestException(COMPLAINT_WORK_STATUS);
        }
        //only open work can change, and it can be started only once
        if(!isWorkOpen(complaint) || newStatus==complaint.getComplaintStatus()){
            throw new ConflictException(COMPLAINT_WORK_FINISHED);
        }
        complaint.setComplaintStatus(newStatus);
        ComplaintAssignment assignment=complaintAssignmentRepository.findTopByComplaint_IdOrderByIdDesc(complaintId)
                .orElseThrow(()->new NotFoundException(COMPLAINT+NOT_FOUND));
        if(request.getNote()!=null){
            assignment.setNote(request.getNote().trim());
        }
        if(newStatus==ComplaintStatus.FIXED){
            assignment.setCompletedAt(LocalDateTime.now());
        }
        return createResponse(COMPLAINT_WORK_UPDATED,null);
    }

    //---------- shared

    //senior roles also contain the junior ones, so a manager may always help the personnel, but not the other way round
    private Complaint findForHandling(Long complaintId,TenantUsers staff) {
        Complaint complaint=complaintRepository.findForUpdate(complaintId)
                .orElseThrow(()->new NotFoundException(COMPLAINT+NOT_FOUND));
        verifyArea(complaint,staff);
        if(!staff.getRoles().contains(complaint.getHandlerRole())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        if(complaint.getComplaintStatus()==ComplaintStatus.RESOLVED){
            throw new ConflictException(COMPLAINT_CLOSED);
        }
        return complaint;
    }

    private void verifyArea(Complaint complaint,TenantUsers staff) {
        if(isCallCentreStaff(staff) && !bpoAreaRepository.isAreaOfStaff(staff.getId(),getArea(complaint).getId())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
    }

    private boolean isCallCentreStaff(TenantUsers staff) {
        return RoleType.isCallCentreRole(RoleType.getHighestPriorityRoleTenant(staff.getRoles()));
    }

    private boolean isWorkOpen(Complaint complaint) {
        return complaint.getComplaintStatus()==ComplaintStatus.ASSIGNED || complaint.getComplaintStatus()==ComplaintStatus.IN_PROGRESS;
    }

    private Complaint findComplaint(Long complaintId) {
        return complaintRepository.findById(complaintId)
                .orElseThrow(()->new NotFoundException(COMPLAINT+NOT_FOUND));
    }

    private Customer findCustomer(String username) {
        return customerRepository.findByUsername(username)
                .orElseThrow(()->new NotFoundException(CUSTOMER+NOT_FOUND));
    }

    private TenantArea getArea(Complaint complaint) {
        return complaint.getCustomerMeter().getCustomerMeterConnection().getCustomerAddress().getTenantArea();
    }

    private <T> PageResponse<T> createPage(Page<Complaint> complaints,Function<Complaint,T> mapper) {
        return new PageResponse<>(complaints.getContent().stream().map(mapper).toList(),complaints.getNumber(),complaints.getSize(),
                complaints.getTotalElements(),complaints.getTotalPages(),complaints.isLast());
    }

    private SingleResponse createResponse(String message,Long id) {
        return SingleResponse.builder().message(message).id(id).build();
    }
}
