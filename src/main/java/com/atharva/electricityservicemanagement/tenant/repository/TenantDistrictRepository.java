package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.TenantDistrict;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface TenantDistrictRepository extends JpaRepository<TenantDistrict,Long> {
    boolean existsByNameIgnoreCaseAndState_Id(String districtName, Long stateId);

    Page<TenantDistrict> findByState_Id(Long stateId, Pageable pageable);
}
