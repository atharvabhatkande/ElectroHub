package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.helper.BillerHelper;
import com.atharva.electricityservicemanagement.helper.LocationHelper;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponseForBill;
import com.atharva.electricityservicemanagement.platform.entity.Area;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.ServiceArea;
import com.atharva.electricityservicemanagement.platform.repository.ServiceAreaRepository;
import com.atharva.electricityservicemanagement.tenant.dto.request.BillFilter;
import com.atharva.electricityservicemanagement.tenant.dto.request.CustomerMeterBillRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterReadingRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterReadingUpdateRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingPhotoResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingResponseForBiller;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.ACCESS_DENIED;

@Service
@RequiredArgsConstructor
public class BillerService {
    private final ServiceAreaRepository serviceAreaRepository;
    private final TenantSchemaResolver tenantSchemaResolver;
    private final BillerHelper billerHelper;
    private final LocationHelper locationHelper;

    public PageResponse<CustomerMeterResponseForBill> getAllCustomerMeterForBilling(String tenantId, String areaName, PlatformUsers biller,int page,int size,String name,String sortDirection) {
        List<Long> tenantAreaIds=switchToAssignedArea(tenantId,areaName,biller);
        return billerHelper.getAllCustomerMeterForBilling(tenantAreaIds,page,size,name,sortDirection);
    }

    public SingleResponse generateMeterReadings(String tenantId, MeterReadingRequest meterReadingRequest, PlatformUsers biller) {
        switchToTenant(tenantId);
        return billerHelper.generateMeterReadings(meterReadingRequest,biller);
    }

    public SingleResponse updateMeterReading(String tenantId, Long readingId, MeterReadingUpdateRequest meterReadingUpdateRequest, PlatformUsers biller) {
        switchToTenant(tenantId);
        return billerHelper.updateMeterReading(readingId,meterReadingUpdateRequest,biller);
    }

    public PageResponse<MeterReadingResponseForBiller> getMeterReadings(String tenantId, String areaName, PlatformUsers biller, Long billerId, int page, int size, String name, String sortDirection) {
        if(!Objects.equals(biller.getId(),billerId)){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        List<Long> tenantAreaIds=switchToAssignedArea(tenantId,areaName,biller);
        return billerHelper.getMeterReadings(tenantAreaIds,billerId,page,size,name,sortDirection);
    }

    public PageResponse<MeterReadingResponseForBiller> getReadingsOfMeter(String tenantId, String meterNo, PlatformUsers biller, int page, int size, String name, String sortDirection) {
        switchToTenant(tenantId);
        return billerHelper.getReadingsOfMeter(meterNo,biller,page,size,name,sortDirection);
    }

    public SingleResponse addPhoto(String tenantId, Long readingId, MultipartFile photo, PlatformUsers biller) {
        switchToTenant(tenantId);
        return billerHelper.addPhoto(readingId,photo,biller);
    }

    public List<MeterReadingPhotoResponse> getPhotos(String tenantId, Long readingId, PlatformUsers biller) {
        switchToTenant(tenantId);
        return billerHelper.getPhotos(readingId,biller);
    }

    public Resource getPhotoFile(String tenantId, Long photoId, PlatformUsers biller) {
        switchToTenant(tenantId);
        return billerHelper.getPhotoFile(photoId,biller);
    }

    public SingleResponse generateMeterBill(String tenantId, CustomerMeterBillRequest customerMeterBillRequest, PlatformUsers biller) {
        switchToTenant(tenantId);
        return billerHelper.generateMeterBill(customerMeterBillRequest,biller);
    }

    public PageResponse<CustomerMeterBillResponse> getBills(String tenantId, String areaName, PlatformUsers biller, BillFilter filter, int page, int size, String name, String sortDirection) {
        List<Long> tenantAreaIds=switchToAssignedArea(tenantId,areaName,biller);
        return billerHelper.getBills(tenantAreaIds,filter,page,size,name,sortDirection);
    }

    public CustomerMeterBillResponse getBill(String tenantId, Long billId, PlatformUsers biller) {
        switchToTenant(tenantId);
        return billerHelper.getBill(billId,biller);
    }

    public SingleResponse resendBill(String tenantId, Long billId, PlatformUsers biller) {
        switchToTenant(tenantId);
        return billerHelper.resendBill(billId,biller);
    }

    //lists work with an area name. Only areas assigned to this biller are allowed, and the tenant has its own ids for them
    private List<Long> switchToAssignedArea(String tenantId,String areaName,PlatformUsers biller){
        List<Area> areas=serviceAreaRepository.findByArea_NameAndEmployee_Id(areaName,biller.getId()).stream()
                .map(ServiceArea::getArea)
                .toList();
        if(areas.isEmpty()){
            throw new NotFoundException(SERVICE_AREA+" "+NOT_FOUND);
        }
        switchToTenant(tenantId);
        return locationHelper.findTenantAreaIds(areaName,areas);
    }

    private void switchToTenant(String tenantId){
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));
        TenantContext.setCurrentTenant(tenantId);
    }
}
