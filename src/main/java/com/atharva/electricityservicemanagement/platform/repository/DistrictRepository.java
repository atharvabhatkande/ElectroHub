package com.atharva.electricityservicemanagement.platform.repository;

import com.atharva.electricityservicemanagement.platform.entity.District;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface DistrictRepository extends JpaRepository<District,Long> {
    boolean existsByNameIgnoreCaseAndState_Id(String districtName, Long stateId);

    Page<District> findByDistrictHead_Id(Long districtHeadId, Pageable pageable);

    Page<District> findByState_StateHead_Id(Long stateHeadId, Pageable pageable);

    Page<District> findByState_Id(Long stateId, Pageable pageable);

}
