package com.coditas.electricityservicemanagement.platform.mappers;

import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.coditas.electricityservicemanagement.tenant.entity.Bill;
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
