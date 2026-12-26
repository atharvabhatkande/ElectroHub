package com.atharva.electricityservicemanagement.tenant.entity;

import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Table(name = "bill")
public class Bill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "customer_meter_id")
    private CustomerMeter customerMeter;

    @ManyToOne
    @JoinColumn(name = "meter_reading_id")
    private MeterReading meterReading;

    @Column(name = "tax")
    private double tax;
    @Column(name = "total_amount")
    private double totalAmount;
    @Column(name = "due_date")
    private LocalDateTime dueDate;

    @Column(name = "bill_status")
    private BillingStatus billStatus;

    @Column(name = "generated_at")
    private LocalDateTime generatedAt;

    @Column(name = "units_consumed")
    private Long unitsConsumed;

    @Column(name = "amount")
    private Double amount;

    @Column(name = "fixed_charge")
    private Double fixedCharge;

    @Column(name = "rate_per_unit")
    private Double ratePerUnit;

    @Column(name = "bill_number")
    private String billNumber;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;
}
