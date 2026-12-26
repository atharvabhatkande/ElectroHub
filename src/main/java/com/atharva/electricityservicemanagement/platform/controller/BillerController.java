package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponseForBill;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;
import com.atharva.electricityservicemanagement.platform.service.BillerService;
import com.atharva.electricityservicemanagement.tenant.dto.request.BillFilter;
import com.atharva.electricityservicemanagement.tenant.dto.request.CustomerMeterBillRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterReadingRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterReadingUpdateRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingPhotoResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingResponseForBiller;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.YearMonth;
import java.util.List;

import io.swagger.v3.oas.annotations.Operation;

import jakarta.validation.Valid;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/biller")
public class BillerController {
    private final BillerService billerService;

    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerMeterResponseForBill>>>getAllCustomerMeterForBilling(
            @RequestParam String tenantId,
            @RequestParam String areaName,
            @AuthenticationPrincipal PlatformUsers biller,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        ApplicationResponse<PageResponse<CustomerMeterResponseForBill>>applicationResponse=new ApplicationResponse<>(billerService.getAllCustomerMeterForBilling(tenantId,areaName,biller,page,size,name,sortDirection));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @Operation(summary = "Enter the reading of a meter for this month",description = "Once per meter and calendar month, and never lower than the previous reading")
    @PostMapping("/meter/generate-reading")
    public ResponseEntity<ApplicationResponse<SingleResponse>>generateMeterReadings(@Valid @RequestBody MeterReadingRequest meterReadingRequest, @AuthenticationPrincipal PlatformUsers biller, @RequestParam String tenantId){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(billerService.generateMeterReadings(tenantId,meterReadingRequest,biller));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @Operation(summary = "The readings entered by the logged-in biller in one area",description = "Sort by id, readingDate or currentReading")
    @GetMapping("/meter/meter-readings/biller/{billerId}")
    public ResponseEntity<ApplicationResponse<PageResponse<MeterReadingResponseForBiller>>>getMeterReadings(
            @RequestParam String tenantId,
            @RequestParam String areaName,
            @AuthenticationPrincipal PlatformUsers biller,
            @PathVariable Long billerId,

            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        ApplicationResponse<PageResponse<MeterReadingResponseForBiller>>applicationResponse=new ApplicationResponse<>(
                billerService.getMeterReadings(tenantId,areaName,biller,billerId,page,size,name,sortDirection));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @Operation(summary = "Create the bill of a reading",description = "Needs a rate, a fixed charge and the required number of photos")
    @PostMapping("/meter/generate-bill")
    public ResponseEntity<ApplicationResponse<SingleResponse>>generateMeterBill(@Valid @RequestBody CustomerMeterBillRequest customerMeterBillRequest, @AuthenticationPrincipal PlatformUsers biller, @RequestParam String tenantId){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(billerService.generateMeterBill(tenantId,customerMeterBillRequest,biller));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @Operation(summary = "Correct the latest reading of a meter",description = "Only until it is billed")
    @PatchMapping("/meter/readings/{readingId}")
    public ResponseEntity<ApplicationResponse<SingleResponse>> updateMeterReading(@PathVariable Long readingId,@RequestParam String tenantId,@Valid @RequestBody MeterReadingUpdateRequest meterReadingUpdateRequest,@AuthenticationPrincipal PlatformUsers biller){
        return ResponseEntity.ok(new ApplicationResponse<>(billerService.updateMeterReading(tenantId,readingId,meterReadingUpdateRequest,biller)));
    }

    @Operation(summary = "All readings of one meter",description = "Sort by id, readingDate or currentReading")
    @GetMapping("/meter/{meterNo}/readings")
    public ResponseEntity<ApplicationResponse<PageResponse<MeterReadingResponseForBiller>>> getReadingsOfMeter(
            @PathVariable String meterNo,
            @RequestParam String tenantId,
            @AuthenticationPrincipal PlatformUsers biller,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(billerService.getReadingsOfMeter(tenantId,meterNo,biller,page,size,name,sortDirection)));
    }

    @Operation(summary = "Add one photo to a reading",description = "JPEG or PNG, at most 5 MB. The meter type decides how many are needed and how many seconds must be between them")
    @PostMapping(value = "/meter/readings/{readingId}/photos",consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApplicationResponse<SingleResponse>> addPhoto(@PathVariable Long readingId,@RequestParam String tenantId,@RequestPart MultipartFile photo,@AuthenticationPrincipal PlatformUsers biller){
        return ResponseEntity.status(HttpStatus.CREATED).body(new ApplicationResponse<>(billerService.addPhoto(tenantId,readingId,photo,biller)));
    }

    @GetMapping("/meter/readings/{readingId}/photos")
    public ResponseEntity<ApplicationResponse<List<MeterReadingPhotoResponse>>> getPhotos(@PathVariable Long readingId,@RequestParam String tenantId,@AuthenticationPrincipal PlatformUsers biller){
        return ResponseEntity.ok(new ApplicationResponse<>(billerService.getPhotos(tenantId,readingId,biller)));
    }

    @Operation(summary = "The image file of a photo")
    @GetMapping("/meter/photos/{photoId}")
    public ResponseEntity<Resource> getPhotoFile(@PathVariable Long photoId,@RequestParam String tenantId,@AuthenticationPrincipal PlatformUsers biller){
        Resource photo=billerService.getPhotoFile(tenantId,photoId,biller);
        return ResponseEntity.ok()
                .contentType(MediaTypeFactory.getMediaType(photo).orElse(MediaType.APPLICATION_OCTET_STREAM))
                .body(photo);
    }

    @Operation(summary = "The bills of one area of the biller",description = "Month looks like 2026-12. Sort by id, generatedAt, dueDate or totalAmount")
    @GetMapping("/bills")
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerMeterBillResponse>>> getBills(
            @RequestParam String tenantId,
            @RequestParam String areaName,
            @AuthenticationPrincipal PlatformUsers biller,
            @RequestParam(required = false) String meterNo,
            @RequestParam(required = false) BillingStatus status,
            @RequestParam(required = false) YearMonth month,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(billerService.getBills(tenantId,areaName,biller,new BillFilter(meterNo,status,month),page,size,name,sortDirection)));
    }

    @GetMapping("/bills/{billId}")
    public ResponseEntity<ApplicationResponse<CustomerMeterBillResponse>> getBill(@PathVariable Long billId,@RequestParam String tenantId,@AuthenticationPrincipal PlatformUsers biller){
        return ResponseEntity.ok(new ApplicationResponse<>(billerService.getBill(tenantId,billId,biller)));
    }

    @Operation(summary = "Send the bill to the customer again",description = "503 if the mail server does not accept it. The bill itself never changes")
    @PostMapping("/bills/{billId}/email")
    public ResponseEntity<ApplicationResponse<SingleResponse>> resendBill(@PathVariable Long billId,@RequestParam String tenantId,@AuthenticationPrincipal PlatformUsers biller){
        return ResponseEntity.ok(new ApplicationResponse<>(billerService.resendBill(tenantId,billId,biller)));
    }
}
