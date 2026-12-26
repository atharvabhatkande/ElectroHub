package com.atharva.electricityservicemanagement.platform.repository;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PlatformUserRepository extends JpaRepository<PlatformUsers ,Long> {

    //staff is everyone who has a role other than CUSTOMER
    String IS_STAFF="""
            exists (select r from PlatformUsers staff join staff.roles r where staff.id = u.id and r <> RoleType.CUSTOMER)
            """;

    //the people a head may see: the ones they invited, and the ones who work in the head's own locations
    String IS_VISIBLE_TO_HEAD="""
            (u.id = :headId
             or u.invitedBy = :headId
             or u.id in (select d.districtHead.id from District d where d.state.stateHead.id = :headId)
             or u.id in (select c.cityHead.id from City c where c.district.state.stateHead.id = :headId
                                                             or c.district.districtHead.id = :headId)
             or u.id in (select sa.employee.id from ServiceArea sa where sa.area.city.district.state.stateHead.id = :headId
                                                                      or sa.area.city.district.districtHead.id = :headId
                                                                      or sa.area.city.cityHead.id = :headId))
            """;

    Optional<PlatformUsers> findByUsername(String username);

    boolean existsByUsername(String username);

    /**
     * A null parameter means "do not filter by this".
     * Senior roles also contain the junior ones, so a user counts as :role only if they have none of the :higherRoles.
     */
    @Query("select u from PlatformUsers u where "+IS_STAFF+"""
            and (:headId is null or
            """+IS_VISIBLE_TO_HEAD+"""
            )
            and (:role is null or (:role member of u.roles
                 and not exists (select r from PlatformUsers senior join senior.roles r where senior.id = u.id and r in :higherRoles)))
            and (:stateId is null
                 or u.id in (select s.stateHead.id from State s where s.id = :stateId)
                 or u.id in (select d.districtHead.id from District d where d.state.id = :stateId)
                 or u.id in (select c.cityHead.id from City c where c.district.state.id = :stateId)
                 or u.id in (select sa.employee.id from ServiceArea sa where sa.area.city.district.state.id = :stateId))
            and (:districtId is null
                 or u.id in (select d.districtHead.id from District d where d.id = :districtId)
                 or u.id in (select c.cityHead.id from City c where c.district.id = :districtId)
                 or u.id in (select sa.employee.id from ServiceArea sa where sa.area.city.district.id = :districtId))
            and (:cityId is null
                 or u.id in (select c.cityHead.id from City c where c.id = :cityId)
                 or u.id in (select sa.employee.id from ServiceArea sa where sa.area.city.id = :cityId))
            """)
    Page<PlatformUsers> findStaff(@Param("headId") Long headId,
                                  @Param("role") RoleType role,
                                  @Param("higherRoles") List<RoleType> higherRoles,
                                  @Param("stateId") Long stateId,
                                  @Param("districtId") Long districtId,
                                  @Param("cityId") Long cityId,
                                  Pageable pageable);

    @Query("select count(u) > 0 from PlatformUsers u where u.id = :userId and "+IS_VISIBLE_TO_HEAD)
    boolean isVisibleToHead(@Param("userId") Long userId,@Param("headId") Long headId);
}
