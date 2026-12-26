package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.TenantDistrict;
import com.atharva.electricityservicemanagement.tenant.entity.TenantState;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TenantDistrictRepository extends JpaRepository<TenantDistrict,Long> {
    Optional<TenantDistrict> findByName(String districtName);

    Page<TenantDistrict> findByState_Id(Long stateId, Pageable pageable);

    Page<TenantDistrict> findByStateIn(List<TenantState> tenantStateList, Pageable pageable);
}
