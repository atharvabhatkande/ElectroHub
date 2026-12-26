package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.ConflictException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;
import com.atharva.electricityservicemanagement.platform.mappers.BillingMapper;
import com.atharva.electricityservicemanagement.tenant.dto.request.BillFilter;
import com.atharva.electricityservicemanagement.tenant.dto.request.CustomerMeterBillRequest;
import com.atharva.electricityservicemanagement.tenant.entity.Bill;
import com.atharva.electricityservicemanagement.tenant.entity.Customer;
import com.atharva.electricityservicemanagement.tenant.entity.CustomerMeter;
import com.atharva.electricityservicemanagement.tenant.entity.MeterReading;
import com.atharva.electricityservicemanagement.tenant.entity.MeterType;
import com.atharva.electricityservicemanagement.tenant.repository.BillingRepository;
import com.atharva.electricityservicemanagement.tenant.repository.CustomerMeterRepository;
import com.atharva.electricityservicemanagement.tenant.repository.CustomerRepository;
import com.atharva.electricityservicemanagement.tenant.repository.MeterReadingPhotoRepository;
import com.atharva.electricityservicemanagement.tenant.repository.MeterReadingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

//The electricity bills of customers. The invoices for providers are in TenantBillingService
@Service
@RequiredArgsConstructor
public class BillingService {
    private static final List<String> SORT_FIELDS=List.of("id","generatedAt","dueDate","totalAmount");
    private static final BigDecimal HUNDRED=BigDecimal.valueOf(100);

    private final BillingRepository billingRepository;
    private final MeterReadingRepository meterReadingRepository;
    private final MeterReadingPhotoRepository meterReadingPhotoRepository;
    private final CustomerMeterRepository customerMeterRepository;
    private final CustomerRepository customerRepository;
    private final BillingMapper billingMapper;

    @Value("${app.billing.tax-percent}")
    private BigDecimal taxPercent;

    @Transactional
    public SingleResponse generateMeterBill(CustomerMeterBillRequest customerMeterBillRequest) {
        //a second request for the same meter waits here until the first one is finished
        CustomerMeter customerMeter=customerMeterRepository.findForUpdate(customerMeterBillRequest.getMeterNo())
                .orElseThrow(()->new NotFoundException(CUSTOMER_METER+NOT_FOUND));
        MeterReading meterReading=meterReadingRepository.findById(customerMeterBillRequest.getMeterReadingId())
                .orElseThrow(()->new NotFoundException(METER_READING_NOT_FOUND));

        //BillerHelper checked the area of this meter number, so the reading must belong to the same meter
        if(!Objects.equals(meterReading.getCustomerMeter().getId(),customerMeter.getId())){
            throw new NotFoundException(METER_READING_NOT_FOUND);
        }
        if(billingRepository.existsByMeterReading_Id(meterReading.getId())){
            throw new AlreadyExistException(METER_BILL+ALREADY_EXIST);
        }
        MeterType meterType=customerMeter.getCustomerMeterConnection().getMeterType();
        checkTariff(meterType);
        long unitsConsumed=calculateUnitsConsumed(meterReading);
        checkPhotos(meterReading,meterType);

        Bill newBill=createBill(meterReading,meterType,unitsConsumed);
        billingRepository.save(newBill);

        return SingleResponse.builder()
                .message(BILL_GENERATED)
                .id(newBill.getId())
                .build();
    }

    //total = units x rate + tax on that amount + fixed charge
    private Bill createBill(MeterReading meterReading,MeterType meterType,long unitsConsumed){
        BigDecimal amount=roundMoney(meterType.getRatePerUnit().multiply(BigDecimal.valueOf(unitsConsumed)));
        BigDecimal tax=roundMoney(amount.multiply(taxPercent).divide(HUNDRED));
        BigDecimal totalAmount=amount.add(tax).add(meterType.getFixedCharge());
        LocalDateTime now=LocalDateTime.now();

        return Bill.builder()
                .billNumber(createBillNumber())
                .customerMeter(meterReading.getCustomerMeter())
                .meterReading(meterReading)
                .unitsConsumed(unitsConsumed)
                .ratePerUnit(meterType.getRatePerUnit())
                .amount(amount)
                .taxPercent(taxPercent)
                .tax(tax)
                .fixedCharge(meterType.getFixedCharge())
                .totalAmount(totalAmount)
                .billStatus(BillingStatus.PENDING)
                .generatedAt(now)
                .dueDate(now.plusMonths(1))
                .build();
    }

    //the readings are checked when they are saved, but older rows can be incomplete, too low or start at the wrong number
    private long calculateUnitsConsumed(MeterReading meterReading){
        Long previousReading=meterReading.getPreviousReading();
        Long currentReading=meterReading.getCurrentReading();
        if(previousReading==null || currentReading==null || currentReading<previousReading){
            throw new ConflictException(METER_READING_INVALID);
        }
        if(!Objects.equals(previousReading,findExpectedPreviousReading(meterReading))){
            throw new ConflictException(METER_READING_START_INVALID);
        }
        return currentReading-previousReading;
    }

    //the highest reading before this one, or the number on the meter when it was installed
    private Long findExpectedPreviousReading(MeterReading meterReading){
        CustomerMeter customerMeter=meterReading.getCustomerMeter();
        return meterReadingRepository.findTopByCustomerMeter_IdAndIdLessThanAndCurrentReadingIsNotNullOrderByCurrentReadingDesc(customerMeter.getId(),meterReading.getId())
                .map(MeterReading::getCurrentReading)
                .orElse(customerMeter.getInitialReading());
    }

    //a missing rate must never become a bill of 0
    private void checkTariff(MeterType meterType){
        if(meterType.getRatePerUnit()==null || meterType.getRatePerUnit().signum()<=0 || meterType.getFixedCharge()==null){
            throw new ConflictException(TARIFF_MISSING);
        }
    }

    private void checkPhotos(MeterReading meterReading,MeterType meterType){
        if(meterReadingPhotoRepository.countByMeterReading_Id(meterReading.getId())<meterType.getPhotosRequired()){
            throw new ConflictException(PHOTOS_MISSING+meterType.getPhotosRequired());
        }
    }

    //two decimals, half a paisa is rounded up
    private BigDecimal roundMoney(BigDecimal value){
        return value.setScale(2,RoundingMode.HALF_UP);
    }

    private String createBillNumber(){
        return UUID.randomUUID().toString().replace("-","").toUpperCase().substring(0,10);
    }

    public PageResponse<CustomerMeterBillResponse> getProviderCustomerMeterBills(String username, BillFilter filter, int page, int size, String name, String sortDirection) {
        return getBills(findCustomerId(username),filter,page,size,name,sortDirection);
    }

    public CustomerMeterBillResponse getBillOfCustomer(String username, Long billId) {
        return billingRepository.findByIdAndCustomerMeter_Customer_Id(billId,findCustomerId(username))
                .map(billingMapper::customerMeterBillResponse)
                .orElseThrow(()->new NotFoundException(METER_BILL+NOT_FOUND));
    }

    //for staff of the provider. Without a customer id it returns the bills of all customers
    public PageResponse<CustomerMeterBillResponse> getBills(Long customerId, BillFilter filter, int page, int size, String name, String sortDirection) {
        Pageable pageable=PageRequests.of(page,size,name,sortDirection,SORT_FIELDS);
        return toPageResponse(billingRepository.findBills(customerId,filter.meterNo(),filter.status(),firstDay(filter),pageable));
    }

    public PageResponse<CustomerMeterBillResponse> getBillsOfAreas(List<Long> tenantAreaIds, BillFilter filter, int page, int size, String name, String sortDirection) {
        Pageable pageable=PageRequests.of(page,size,name,sortDirection,SORT_FIELDS);
        return toPageResponse(billingRepository.findBillsOfAreas(tenantAreaIds,filter.meterNo(),filter.status(),firstDay(filter),pageable));
    }

    public CustomerMeterBillResponse getBill(Long billId) {
        return billingRepository.findById(billId)
                .map(billingMapper::customerMeterBillResponse)
                .orElseThrow(()->new NotFoundException(METER_BILL+NOT_FOUND));
    }

    private Long findCustomerId(String username){
        return customerRepository.findByUsername(username)
                .map(Customer::getId)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
    }

    private LocalDate firstDay(BillFilter filter){
        return filter.month()==null ? null : filter.month().atDay(1);
    }

    private PageResponse<CustomerMeterBillResponse> toPageResponse(Page<Bill> bills){
        List<CustomerMeterBillResponse> responses=bills.getContent().stream().map(billingMapper::customerMeterBillResponse).toList();
        return new PageResponse<>(responses,bills.getNumber(),bills.getSize(),bills.getTotalElements(),bills.getTotalPages(),bills.isLast());
    }
}
