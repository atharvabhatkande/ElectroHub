package com.coditas.electricityservicemanagement.tenant.service;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.AlreadyExistException;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.platform.enums.BillingStatus;
import com.coditas.electricityservicemanagement.tenant.dto.request.CustomerMeterBillRequest;
import com.coditas.electricityservicemanagement.tenant.entity.Bill;
import com.coditas.electricityservicemanagement.tenant.entity.MeterReading;
import com.coditas.electricityservicemanagement.tenant.repository.BillingRepository;
import com.coditas.electricityservicemanagement.tenant.repository.MeterReadingRepository;
import com.coditas.electricityservicemanagement.tenant.repository.TenantAreaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

import static com.coditas.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class BillingService {

    private final BillingRepository billingRepository;
    private final MeterReadingRepository meterReadingRepository;
    private final TenantAreaRepository tenantAreaRepository;


    public SingleResponse generateMeterBill(CustomerMeterBillRequest customerMeterBillRequest, Long billerId) {
        MeterReading meterReading = meterReadingRepository.findById(customerMeterBillRequest.getMeterReadingId())
                .orElseThrow(() -> new NotFoundException(METER_READING_NOT_FOUND));

        Bill bill = billingRepository.findByMeterReading_Id(meterReading.getId()).orElse(null);
        if (!Objects.isNull(bill)) {
            throw new AlreadyExistException(METER_BILL + ALREADY_EXIST);
        }

        double totalAmount = calculateTotalAmountOfBill(meterReading);
        double tax = calculateTax(meterReading);

        String billNo = UUID.randomUUID().toString().replace("-", "");
        Bill newBill = Bill.builder()
                .customerMeter(meterReading.getCustomerMeter())
                .meterReading(meterReading)
                .tax(tax)
                .totalAmount(totalAmount)
                .dueDate(LocalDateTime.now().plusMonths(1))
                .billStatus(BillingStatus.PENDING)
                .generatedAt(LocalDateTime.now())
                .unitsConsumed(meterReading.getCurrentReading() - meterReading.getPreviousReading())
                .fixedCharge(meterReading.getCustomerMeter().getCustomerMeterConnection().getMeterType().getFixedCharge())
                .ratePerUnit(meterReading.getCustomerMeter().getCustomerMeterConnection().getMeterType().getRatePerUnit())
                .billNumber(billNo)
                .amount(calculateAmount(meterReading))
                .build();

        billingRepository.save(newBill);

        return SingleResponse.builder()
                .message(BILL_GENERATED)
                .build();
    }


    private double calculateTotalAmountOfBill(MeterReading meterReading) {
        double amount =calculateAmount(meterReading);
        double taxAmount = calculateTax(meterReading);
        return amount + taxAmount + meterReading.getCustomerMeter().getCustomerMeterConnection().getMeterType().getFixedCharge();
    }

    private double calculateTax(MeterReading meterReading) {
        double amount = calculateAmount(meterReading);
        return amount * 0.18;
    }

    private double calculateAmount(MeterReading meterReading) {
        long unitsConsumed = (meterReading.getCurrentReading() - meterReading.getPreviousReading());
        return unitsConsumed * meterReading.getCustomerMeter().getCustomerMeterConnection().getMeterType().getRatePerUnit();
    }
}
