package com.atharva.electricityservicemanagement.platform.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.tenant.entity.Bill;
import com.atharva.electricityservicemanagement.tenant.mappers.MeterReadingMapper;
import org.springframework.stereotype.Component;

@Component
public class BillingMapper {
    public CustomerMeterBillResponse customerMeterBillResponse(Bill bill){
        return CustomerMeterBillResponse.builder()
                .billId(bill.getId())
                .billNumber(bill.getBillNumber())
                .customerName(bill.getCustomerMeter().getCustomer().getName())
                .customerEmail(bill.getCustomerMeter().getCustomer().getUsername())
                .meterNumber(bill.getCustomerMeter().getMeterNo())
                .meterType(bill.getCustomerMeter().getCustomerMeterConnection().getMeterType().getName())
                .billingMonth(MeterReadingMapper.billingMonth(bill.getMeterReading()))
                .previousReading(bill.getMeterReading().getPreviousReading())
                .currentReading(bill.getMeterReading().getCurrentReading())
                .unitsConsumed(bill.getUnitsConsumed())
                .ratePerUnit(bill.getRatePerUnit())
                .amount(bill.getAmount())
                .taxPercent(bill.getTaxPercent())
                .tax(bill.getTax())
                .fixedCharge(bill.getFixedCharge())
                .totalAmount(bill.getTotalAmount())
                .billStatus(bill.getBillStatus())
                .generatedAt(bill.getGeneratedAt())
                .dueDate(bill.getDueDate())
                .build();
    }
}
