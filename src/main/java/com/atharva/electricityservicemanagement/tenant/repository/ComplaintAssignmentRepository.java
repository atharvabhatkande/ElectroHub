package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.ComplaintAssignment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ComplaintAssignmentRepository extends JpaRepository<ComplaintAssignment,Long> {
    List<ComplaintAssignment> findByComplaint_IdOrderById(Long complaintId);

    //the current assignment is always the newest one
    Optional<ComplaintAssignment> findTopByComplaint_IdOrderByIdDesc(Long complaintId);
}
