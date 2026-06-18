package com.coditas.electricityservicemanagement.tenant.entity;

import jakarta.persistence.*;
import lombok.*;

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
    private double ratePerUnit;

    @Column(name = "fixed_charge")
    private double fixedCharge;

    @Column(name = "photos_required")
    private int photosRequired;

    @Column(name = "photos_interval")
    private int photosInterval;


}
