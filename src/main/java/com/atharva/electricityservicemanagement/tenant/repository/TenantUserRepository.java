package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.TenantUsers;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TenantUserRepository extends JpaRepository<TenantUsers ,Long> {
    Optional<TenantUsers> findByUsername(String username);

    boolean existsByUsername(String username);

    /**
     * A null parameter means "do not filter by this", an empty search text matches everybody.
     * Senior roles also contain the junior ones, so a user counts as :role only if they have none of the :higherRoles.
     */
    @Query("""
            select u from TenantUsers u
            where (:role is null or (:role member of u.roles
                   and not exists (select r from TenantUsers senior join senior.roles r where senior.id = u.id and r in :higherRoles)))
            and (:enabled is null or u.isEnabled = :enabled)
            and (locate(lower(:search), lower(u.username)) > 0
                 or locate(lower(:search), lower(coalesce(u.fullName, ''))) > 0)
            """)
    Page<TenantUsers> findStaff(@Param("role") RoleType role,
                                @Param("higherRoles") List<RoleType> higherRoles,
                                @Param("enabled") Boolean enabled,
                                @Param("search") String search,
                                Pageable pageable);
}
