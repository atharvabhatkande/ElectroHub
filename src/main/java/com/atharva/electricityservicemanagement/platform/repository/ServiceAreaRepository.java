package com.atharva.electricityservicemanagement.platform.repository;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.ServiceArea;
import com.atharva.electricityservicemanagement.platform.enums.ServiceType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ServiceAreaRepository extends JpaRepository<ServiceArea,Long> {

    Page<ServiceArea> findByArea_City_District_State_Id(Long stateId, Pageable pageable);

    Page<ServiceArea> findByArea_City_District_Id(Long districtId, Pageable pageable);

    Page<ServiceArea> findByArea_City_CityHead_Id(Long cityHeadId, Pageable pageable);

    Page<ServiceArea> findByArea_City_District_DistrictHead_Id(Long districtHeadId, Pageable pageable);

    Page<ServiceArea> findByArea_City_District_State_StateHead_Id(Long stateHeadId, Pageable pageable);

    Page<ServiceArea> findByArea_City_Id(Long cityId, Pageable pageable);

    Optional<ServiceArea> findByArea_IdAndEmployee_Id(Long areaId, Long id);

    Page<ServiceArea> findByArea_IdAndServiceType(Long areaId, ServiceType serviceType,Pageable pageable);

    List<ServiceArea> findByArea_NameAndEmployee_Id(String areaName, Long id);

    List<ServiceArea> findByEmployee_Id(Long employeeId);

    /**
     * Enabled technicians whose service area is the given area of the current tenant. Platform and tenant areas have
     * different ids, so area, city, district and state are compared by name. Needs a session of the tenant.
     */
    @Query("""
            select u from PlatformUsers u
            where u.isEnabled = true
            and exists (select sa.id from ServiceArea sa, TenantArea ta
                        where sa.employee.id = u.id and ta.id = :tenantAreaId and sa.serviceType = :serviceType
                          and lower(sa.area.name) = lower(ta.name)
                          and lower(sa.area.city.name) = lower(ta.city.name)
                          and lower(sa.area.city.district.name) = lower(ta.city.district.name)
                          and lower(sa.area.city.district.state.name) = lower(ta.city.district.state.name))
            order by u.id
            """)
    List<PlatformUsers> findActiveEmployeesOfTenantArea(@Param("tenantAreaId") Long tenantAreaId,@Param("serviceType") ServiceType serviceType);
}
