package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.TenantCity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TenantCityRepository extends JpaRepository<TenantCity,Long> {
    //the same name can exist in several districts
    List<TenantCity> findByName(String cityName);

    boolean existsByNameIgnoreCaseAndDistrict_Id(String cityName, Long districtId);

    Page<TenantCity> findByDistrict_Id(Long districtId, Pageable pageable);

    Page<TenantCity> findByDistrict_State_Id(Long stateId, Pageable pageable);
}
