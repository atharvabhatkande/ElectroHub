package com.atharva.electricityservicemanagement.tenant.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "meter_type")
public class MeterType {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "meter_name")
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "rate_per_unit")
    private BigDecimal ratePerUnit;

    @Column(name = "fixed_charge")
    private BigDecimal fixedCharge;

    @Column(name = "photos_required")
    private int photosRequired;

    @Column(name = "photos_interval")
    private int photosInterval;


}
