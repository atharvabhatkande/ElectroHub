package com.atharva.electricityservicemanagement.tenant.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "customer_address")
public class CustomerAddress {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @ManyToOne
    @JoinColumn(name = "state_id")
    private TenantState tenantState;

    @ManyToOne
    @JoinColumn(name = "district_id")
    private TenantDistrict tenantDistrict;

    @ManyToOne
    @JoinColumn(name = "city_id")
    private TenantCity tenantCity;

    @ManyToOne
    @JoinColumn(name = "area_id")
    private TenantArea tenantArea;

    @Column(name = "address_line")
    private String addressLine;

    @Column(name = "landmark")
    private String landMark;
}
