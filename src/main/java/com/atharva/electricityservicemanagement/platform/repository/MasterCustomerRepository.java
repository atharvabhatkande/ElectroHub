package com.atharva.electricityservicemanagement.platform.repository;

import com.atharva.electricityservicemanagement.platform.entity.MasterCustomer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface MasterCustomerRepository extends JpaRepository<MasterCustomer,Long> {

    boolean existsByCustomer_IdAndTenant_Id(Long customerId, String tenantId);
}
