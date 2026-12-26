package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.TenantState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface TenantStateRepository extends JpaRepository<TenantState,Long> {
    boolean existsByNameIgnoreCase(String stateName);
}
