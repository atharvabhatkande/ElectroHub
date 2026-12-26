package com.atharva.electricityservicemanagement.tenant.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder(toBuilder = true)
@Table(name = "meter_reading")
public class MeterReading {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_meter_id")
    private CustomerMeter customerMeter;

    @Column(name = "captured_by")
    private Long capturedBy;

    @Column(name = "current_reading")
    private Long currentReading;

    @Column(name = "previous_reading")
    private Long previousReading;

    @Column(name = "reading_date")
    private LocalDateTime readingDate;
}
