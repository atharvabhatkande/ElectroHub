package com.atharva.electricityservicemanagement.platform.repository;

import com.atharva.electricityservicemanagement.platform.entity.CustomerMeterConnectionRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerMeterConnectionRequestRepository extends JpaRepository<CustomerMeterConnectionRequest,Long> {
    Optional<CustomerMeterConnectionRequest> findByTenantIdAndCustomerMeterConnectionId(String tenantId, Long customerMeterConnectionId);


    Page<CustomerMeterConnectionRequest> findByAssignedBy_IdAndTenantId(Long assignedById, String tenantId, Pageable pageable);

    Page<CustomerMeterConnectionRequest> findByTechnician_IdAndTenantId(Long id, String tenantId, Pageable pageable);
}
