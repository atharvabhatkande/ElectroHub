package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.Complaint;
import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ComplaintRepository extends JpaRepository<Complaint,Long> {

    //locks the row until the transaction ends, so two people cannot change the same complaint at the same moment
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Complaint c where c.id = :id")
    Optional<Complaint> findForUpdate(@Param("id") Long id);

    //A null parameter means "do not filter by this". With a staffId, only complaints from the areas of this call centre employee
    @Query("""
            select c from Complaint c
            where (:status is null or c.complaintStatus = :status)
            and (:handlerRole is null or c.handlerRole = :handlerRole)
            and (:customerId is null or c.customer.id = :customerId)
            and (:technicianId is null or c.technician.id = :technicianId)
            and (:staffId is null or c.customerMeter.customerMeterConnection.customerAddress.tenantArea.id in
                 (select b.tenantArea.id from BpoArea b where b.staff.id = :staffId and b.bpo.isActive = true))
            """)
    Page<Complaint> findComplaints(@Param("status") ComplaintStatus status,
                                   @Param("handlerRole") RoleType handlerRole,
                                   @Param("customerId") Long customerId,
                                   @Param("technicianId") Long technicianId,
                                   @Param("staffId") Long staffId,
                                   Pageable pageable);
}
