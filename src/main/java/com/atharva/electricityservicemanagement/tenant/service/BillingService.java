package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;
import com.atharva.electricityservicemanagement.platform.mappers.BillingMapper;
import com.atharva.electricityservicemanagement.tenant.dto.request.CustomerMeterBillRequest;
import com.atharva.electricityservicemanagement.tenant.entity.Bill;
import com.atharva.electricityservicemanagement.tenant.entity.MeterReading;
import com.atharva.electricityservicemanagement.tenant.repository.BillingRepository;
import com.atharva.electricityservicemanagement.tenant.repository.MeterReadingRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantAreaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class BillingService {

    private final BillingRepository billingRepository;
    private final MeterReadingRepository meterReadingRepository;
    private final TenantAreaRepository tenantAreaRepository;
    private final BillingMapper billingMapper;



    public SingleResponse generateMeterBill(CustomerMeterBillRequest customerMeterBillRequest, Long billerId) {
        MeterReading meterReading = meterReadingRepository.findById(customerMeterBillRequest.getMeterReadingId())
                .orElseThrow(() -> new NotFoundException(METER_READING_NOT_FOUND));

        Bill bill = billingRepository.findByMeterReading_Id(meterReading.getId()).orElse(null);
        if (!Objects.isNull(bill)) {
            throw new AlreadyExistException(METER_BILL + ALREADY_EXIST);
        }

        double totalAmount = calculateTotalAmountOfBill(meterReading);
        double tax = calculateTax(meterReading);

        String billNo = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .toUpperCase()
                .substring(0,10);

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

    public PageResponse<CustomerMeterBillResponse> getProviderCustomerMeterBills(String username, int page, int size, String name, String sortDirection) {
        Sort sort =  sortDirection.equalsIgnoreCase("asc")
                ?Sort.by(name).ascending()
                : Sort.by(name).descending();

        Pageable pageable= PageRequest.of(page,size,sort);

        Page<Bill>bills=billingRepository.findByCustomerMeter_Customer_Username(username,pageable);

        List<CustomerMeterBillResponse>customerMeterBillResponses=bills.stream().map(billingMapper::customerMeterBillResponse).toList();
        return new PageResponse<>(customerMeterBillResponses,page,size,bills.getTotalElements(),bills.getTotalPages(),bills.isLast());
    }
}
