package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.BPO;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BpoRepository extends JpaRepository<BPO,Long> {
    boolean existsByTenantState_Id(Long stateId);
}
