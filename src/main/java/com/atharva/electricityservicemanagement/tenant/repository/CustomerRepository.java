package com.atharva.electricityservicemanagement.tenant.repository;

import com.atharva.electricityservicemanagement.tenant.entity.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CustomerRepository extends JpaRepository<Customer,Long> {

    /**
     * Which customers may a platform user see? The ones they added or invited, and the ones in the cities they head.
     * master_customer and city are platform tables. They are found because public is second in the search_path of a
     * tenant session. Platform and tenant cities have different ids, so city, district and state are compared by name.
     */
    String IS_VISIBLE_TO_USER="""
            (exists (select mc.id from MasterCustomer mc
                     where mc.customer.username = c.username and mc.tenant.id = :tenantId
                       and (mc.addedBy = :userId or mc.customer.invitedBy = :userId))
             or exists (select a.id from CustomerAddress a, City city
                        where a.customer.id = c.id
                          and lower(city.name) = lower(a.tenantCity.name)
                          and lower(city.district.name) = lower(a.tenantCity.district.name)
                          and lower(city.district.state.name) = lower(a.tenantCity.district.state.name)
                          and (city.cityHead.id = :userId
                               or city.district.districtHead.id = :userId
                               or city.district.state.stateHead.id = :userId)))
            """;

    Optional<Customer> findByUsername(String username);

    //a null parameter means "do not filter by this", an empty search text matches every customer
    @Query("""
            select c from Customer c
            where (locate(lower(:search), lower(coalesce(c.name, ''))) > 0
                   or locate(lower(:search), lower(c.username)) > 0
                   or locate(:search, coalesce(c.mobileNo, '')) > 0)
            and (:cityId is null or exists (select a.id from CustomerAddress a where a.customer.id = c.id and a.tenantCity.id = :cityId))
            and (:areaId is null or exists (select a.id from CustomerAddress a where a.customer.id = c.id and a.tenantArea.id = :areaId))
            and (:userId is null or
            """+IS_VISIBLE_TO_USER+")")
    Page<Customer> findCustomers(@Param("search") String search,
                                 @Param("cityId") Long cityId,
                                 @Param("areaId") Long areaId,
                                 @Param("tenantId") String tenantId,
                                 @Param("userId") Long userId,
                                 Pageable pageable);

    @Query("select count(c) > 0 from Customer c where c.id = :customerId and "+IS_VISIBLE_TO_USER)
    boolean isVisibleToUser(@Param("customerId") Long customerId,@Param("tenantId") String tenantId,@Param("userId") Long userId);
}
