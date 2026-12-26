package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.BpoArea;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BpoAreaRepository extends JpaRepository<BpoArea,Long> {
    List<BpoArea> findByBpo_IdOrderByStaff_IdAscIdAsc(Long bpoId);

    @Query("select b from BpoArea b where b.staff.id = :staffId and b.bpo.isActive = true order by b.id")
    List<BpoArea> findActiveAreasOfStaff(@Param("staffId") Long staffId);

    @Query("select count(b) > 0 from BpoArea b where b.staff.id = :staffId and b.tenantArea.id = :areaId and b.bpo.isActive = true")
    boolean isAreaOfStaff(@Param("staffId") Long staffId,@Param("areaId") Long areaId);

    //runs immediately. A normal delete would run after the new rows are inserted
    @Modifying
    @Query("delete from BpoArea b where b.bpo.id = :bpoId and b.staff.id = :staffId")
    void deleteAreasOfStaff(@Param("bpoId") Long bpoId,@Param("staffId") Long staffId);
}
