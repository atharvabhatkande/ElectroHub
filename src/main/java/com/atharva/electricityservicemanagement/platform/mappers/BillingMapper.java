package com.atharva.electricityservicemanagement.platform.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.tenant.entity.Bill;
import org.springframework.stereotype.Component;

@Component
public class BillingMapper {

    public CustomerMeterBillResponse customerMeterBillResponse(Bill bill){
        return CustomerMeterBillResponse.builder()
                .billNumber(bill.getBillNumber())
                .meterNumber(bill.getCustomerMeter().getMeterNo())
                .tax(bill.getTax())
                .totalAmount(bill.getTotalAmount())
                .dueDate(bill.getDueDate())
                .billStatus(bill.getBillStatus())
                .generatedAt(bill.getGeneratedAt())
                .unitsConsumed(bill.getUnitsConsumed())
                .amount(bill.getAmount())
                .fixedCharge(bill.getFixedCharge())
                .ratePerUnit(bill.getRatePerUnit())
                .build();
    }
}
