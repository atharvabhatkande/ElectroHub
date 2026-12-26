package com.atharva.electricityservicemanagement.tenant.entity;

import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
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
    private BigDecimal tax;
    @Column(name = "total_amount")
    private BigDecimal totalAmount;
    @Column(name = "due_date")
    private LocalDateTime dueDate;

    @Column(name = "bill_status")
    private BillingStatus billStatus;

    @Column(name = "generated_at")
    private LocalDateTime generatedAt;

    @Column(name = "units_consumed")
    private Long unitsConsumed;

    @Column(name = "amount")
    private BigDecimal amount;

    @Column(name = "fixed_charge")
    private BigDecimal fixedCharge;

    @Column(name = "rate_per_unit")
    private BigDecimal ratePerUnit;

    //rate, fixed charge and tax are copied into the bill, so a later change does not affect it
    @Column(name = "tax_percent")
    private BigDecimal taxPercent;

    @Column(name = "bill_number")
    private String billNumber;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;
}
