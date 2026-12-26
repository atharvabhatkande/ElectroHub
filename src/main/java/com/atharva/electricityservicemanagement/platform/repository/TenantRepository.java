package com.atharva.electricityservicemanagement.platform.repository;

import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TenantRepository extends JpaRepository<Tenant, String> {
    Optional<Tenant> findByProviderName(String providerName);

    boolean existsByProviderNameIgnoreCase(String providerName);

    boolean existsBySchemaName(String schemaName);

    @Query("select t from Tenant t where t.isActive = true")
    Page<Tenant> findActiveTenants(Pageable pageable);

    @Query("select mc.tenant from MasterCustomer mc where mc.customer.id = :customerId and mc.tenant.isActive = true")
    Page<Tenant> findTenantsOfCustomer(@Param("customerId") Long customerId, Pageable pageable);

    //a sales user manages the tenants they onboarded and the tenants in their active portfolio
    @Query("""
            select t from Tenant t
            where t.onboardedBy.id = :salesUserId
               or t.id in (select p.tenant.id from Portfolio p where p.salesUserId.id = :salesUserId and p.isActive = true)
            """)
    Page<Tenant> findTenantsOfSalesUser(@Param("salesUserId") Long salesUserId, Pageable pageable);

    @Query("""
            select count(t) > 0 from Tenant t
            where t.id = :tenantId and (t.onboardedBy.id = :salesUserId
               or t.id in (select p.tenant.id from Portfolio p where p.salesUserId.id = :salesUserId and p.isActive = true))
            """)
    boolean isTenantOfSalesUser(@Param("tenantId") String tenantId, @Param("salesUserId") Long salesUserId);
}
