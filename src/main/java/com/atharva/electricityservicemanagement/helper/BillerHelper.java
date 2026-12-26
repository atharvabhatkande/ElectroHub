package com.atharva.electricityservicemanagement.helper;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponseForBill;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.repository.ServiceAreaRepository;
import com.atharva.electricityservicemanagement.tenant.dto.request.BillFilter;
import com.atharva.electricityservicemanagement.tenant.dto.request.CustomerMeterBillRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterReadingRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterReadingUpdateRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingPhotoResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingResponseForBiller;
import com.atharva.electricityservicemanagement.tenant.entity.TenantArea;
import com.atharva.electricityservicemanagement.tenant.service.BillEmailService;
import com.atharva.electricityservicemanagement.tenant.service.BillingService;
import com.atharva.electricityservicemanagement.tenant.service.CustomerMeterService;
import com.atharva.electricityservicemanagement.tenant.service.MeterReadingPhotoService;
import com.atharva.electricityservicemanagement.tenant.service.MeterReadingService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.AREA;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_FOUND;
import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.BILL_EMAILED;
import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.BILL_NOT_EMAILED;

//Called after switching to the tenant. A single meter, reading, photo or bill is opened only if its meter is in an area of the biller
@Component
@RequiredArgsConstructor
public class BillerHelper {
    private static final Logger logger = LoggerFactory.getLogger(BillerHelper.class);


    private final CustomerMeterService customerMeterService;
    private final MeterReadingService meterReadingService;
    private final MeterReadingPhotoService meterReadingPhotoService;
    private final ServiceAreaRepository serviceAreaRepository;
    private final BillingService billingService;
    private final BillEmailService billEmailService;
    private final LocationHelper locationHelper;

    public PageResponse<CustomerMeterResponseForBill> getAllCustomerMeterForBilling(List<Long> tenantAreaIds,int page,int size,String name,String sortDirection) {
        return customerMeterService.getAllCustomerMeterForBilling(tenantAreaIds,page,size,name,sortDirection);
    }

    public SingleResponse generateMeterReadings(MeterReadingRequest meterReadingRequest, PlatformUsers biller) {
        verifyBiller(meterReadingRequest.getMeterNo(),biller);
        return meterReadingService.generateMeterReadings(meterReadingRequest,biller.getId());
    }

    public SingleResponse updateMeterReading(Long readingId, MeterReadingUpdateRequest meterReadingUpdateRequest, PlatformUsers biller) {
        verifyBiller(meterReadingService.getMeterNo(readingId),biller);
        return meterReadingService.updateMeterReading(readingId,meterReadingUpdateRequest.getCurrentReading(),biller.getId());
    }

    public PageResponse<MeterReadingResponseForBiller> getMeterReadings(List<Long> tenantAreaIds, Long billerId, int page, int size, String name, String sortDirection) {
        return meterReadingService.getMeterReadings(tenantAreaIds,billerId,page,size,name,sortDirection);
    }

    public PageResponse<MeterReadingResponseForBiller> getReadingsOfMeter(String meterNo, PlatformUsers biller, int page, int size, String name, String sortDirection) {
        verifyBiller(meterNo,biller);
        return meterReadingService.getReadingsOfMeter(meterNo,page,size,name,sortDirection);
    }

    public SingleResponse addPhoto(Long readingId, MultipartFile photo, PlatformUsers biller) {
        verifyBiller(meterReadingService.getMeterNo(readingId),biller);
        return meterReadingPhotoService.addPhoto(readingId,photo);
    }

    public List<MeterReadingPhotoResponse> getPhotos(Long readingId, PlatformUsers biller) {
        verifyBiller(meterReadingService.getMeterNo(readingId),biller);
        return meterReadingPhotoService.getPhotos(readingId);
    }

    public Resource getPhotoFile(Long photoId, PlatformUsers biller) {
        verifyBiller(meterReadingPhotoService.getMeterNo(photoId),biller);
        return meterReadingPhotoService.getPhotoFile(photoId);
    }

    public SingleResponse generateMeterBill(CustomerMeterBillRequest customerMeterBillRequest, PlatformUsers biller) {
        verifyBiller(customerMeterBillRequest.getMeterNo(),biller);
        SingleResponse response=billingService.generateMeterBill(customerMeterBillRequest);
        //The transaction of generateMeterBill has ended, so the bill is saved. A problem with the email can no longer undo it
        try{
            billEmailService.sendBill(response.getId());
        }catch (MailException e){
            //the message of the exception can contain the email address, so only its type is logged
            logger.warn("Bill {} is saved, but its email could not be sent: {}",response.getId(),e.getClass().getSimpleName());
            response.setMessage(BILL_NOT_EMAILED);
        }
        return response;
    }

    public SingleResponse resendBill(Long billId, PlatformUsers biller) {
        getBill(billId,biller);
        billEmailService.sendBill(billId);
        return SingleResponse.builder().message(BILL_EMAILED).build();
    }

    public PageResponse<CustomerMeterBillResponse> getBills(List<Long> tenantAreaIds, BillFilter filter, int page, int size, String name, String sortDirection) {
        return billingService.getBillsOfAreas(tenantAreaIds,filter,page,size,name,sortDirection);
    }

    public CustomerMeterBillResponse getBill(Long billId, PlatformUsers biller) {
        CustomerMeterBillResponse bill=billingService.getBill(billId);
        verifyBiller(bill.getMeterNumber(),biller);
        return bill;
    }

    private void verifyBiller(String meterNo,PlatformUsers biller){
        TenantArea tenantArea=customerMeterService.getAreaOfCustomerMeter(meterNo);
        boolean isAreaOfBiller=serviceAreaRepository.findByArea_NameAndEmployee_Id(tenantArea.getName(),biller.getId()).stream()
                .anyMatch(serviceArea->locationHelper.isSameArea(serviceArea.getArea(),tenantArea));
        if(!isAreaOfBiller){
            throw new NotFoundException(AREA+" "+NOT_FOUND);
        }
    }
}
