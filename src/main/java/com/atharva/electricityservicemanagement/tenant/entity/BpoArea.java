package com.atharva.electricityservicemanagement.tenant.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "bpo_area")
public class BpoArea {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "bpo_id")
    private BPO bpo;

    //this staff member handles the complaints of this area
    @ManyToOne
    @JoinColumn(name = "staff_id")
    private TenantUsers staff;

    @ManyToOne
    @JoinColumn(name = "area_id")
    private TenantArea tenantArea;
}
