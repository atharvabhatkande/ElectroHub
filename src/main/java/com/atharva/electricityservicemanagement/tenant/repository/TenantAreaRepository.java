package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.TenantArea;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TenantAreaRepository extends JpaRepository<TenantArea,Long> {
    //the same name can exist in several cities
    List<TenantArea> findByName(String areaName);

    boolean existsByNameIgnoreCaseAndCity_Id(String areaName, Long cityId);

    Page<TenantArea> findByCity_Id(Long cityId, Pageable pageable);

    Page<TenantArea> findByCity_District_Id(Long districtId, Pageable pageable);

    Page<TenantArea> findByCity_District_State_Id(Long stateId, Pageable pageable);

    //an empty search text matches every area
    @Query("""
            select a from TenantArea a
            where locate(lower(:search), lower(a.name)) > 0
               or locate(:search, coalesce(a.pincode, '')) > 0
            """)
    Page<TenantArea> search(@Param("search") String search, Pageable pageable);
}
