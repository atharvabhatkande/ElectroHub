package com.atharva.electricityservicemanagement.platform.dto.response;

import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CustomerMeterBillResponse {

    private String billNumber;
    private String meterNumber;
    private double tax;
    private double totalAmount;
    private LocalDateTime dueDate;
    private BillingStatus billStatus;
    private LocalDateTime generatedAt;
    private Long unitsConsumed;
    private Double amount;
    private Double fixedCharge;
    private Double ratePerUnit;

}
