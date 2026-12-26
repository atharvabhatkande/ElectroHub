package com.atharva.electricityservicemanagement.platform.dto.response;

import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerMeterBillResponse {
    private Long billId;
    private String billNumber;
    private String customerName;
    private String customerEmail;
    private String meterNumber;
    private String meterType;
    private YearMonth billingMonth;
    private Long previousReading;
    private Long currentReading;
    private Long unitsConsumed;
    private BigDecimal ratePerUnit;
    private BigDecimal amount;
    private BigDecimal taxPercent;
    private BigDecimal tax;
    private BigDecimal fixedCharge;
    private BigDecimal totalAmount;
    private BillingStatus billStatus;
    private LocalDateTime generatedAt;
    private LocalDateTime dueDate;
}
