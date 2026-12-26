package com.atharva.electricityservicemanagement.platform.entity;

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
@Table(name = "tenant_billing")
public class TenantBilling {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "amount")
    private BigDecimal amount;
    @Column(name = "due_date")
    private LocalDateTime dueDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "billing_status")
    private BillingStatus billingStatus;
    @Column(name = "billing_date")
    private LocalDateTime billingDate;

    @ManyToOne
    @JoinColumn(name = "tenant_id")
    private Tenant tenant;
}
