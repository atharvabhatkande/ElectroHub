package com.atharva.electricityservicemanagement.helper;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponseForBill;
import com.atharva.electricityservicemanagement.platform.entity.Area;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.ServiceArea;
import com.atharva.electricityservicemanagement.platform.repository.AreaRepository;
import com.atharva.electricityservicemanagement.platform.repository.ServiceAreaRepository;
import com.atharva.electricityservicemanagement.tenant.dto.request.CustomerMeterBillRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterReadingRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterReadingResponseForBiller;
import com.atharva.electricityservicemanagement.tenant.service.BillingService;
import com.atharva.electricityservicemanagement.tenant.service.CustomerMeterService;
import com.atharva.electricityservicemanagement.tenant.service.MeterReadingService;
import lombok.RequiredArgsConstructor;
import org.hibernate.query.sqm.UnaryArithmeticOperator;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.AREA;
import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.UNAUTHORIZED;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;

@Component
@RequiredArgsConstructor
public class BillerHelper {

    private final CustomerMeterService customerMeterService;
    private final MeterReadingService meterReadingService;
    private final ServiceAreaRepository serviceAreaRepository;
    private final BillingService billingService;


    public PageResponse<CustomerMeterResponseForBill> getAllCustomerMeterForBilling(String areaName,int page,int size,String name,String sortDirection) {
        return customerMeterService.getAllCustomerMeterForBilling(areaName,page,size,name,sortDirection);
    }

    public SingleResponse generateMeterReadings(MeterReadingRequest meterReadingRequest, PlatformUsers biller) {
        verifyBiller(meterReadingRequest.getMeterNo(),biller);
        return meterReadingService.generateMeterReadings(meterReadingRequest,biller.getId());
    }

    public SingleResponse generateMeterBill(CustomerMeterBillRequest customerMeterBillRequest, PlatformUsers biller) {
        verifyBiller(customerMeterBillRequest.getMeterNo(),biller);
        return billingService.generateMeterBill(customerMeterBillRequest,biller.getId());
    }


    public PageResponse<MeterReadingResponseForBiller> getMeterReadings(String areaName, PlatformUsers biller, Long billerId, int page, int size, String name, String sortDirection) {
        ServiceArea serviceArea=serviceAreaRepository.findByArea_NameAndEmployee_Id(areaName,biller.getId())
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));

        if(!Objects.equals(serviceArea.getEmployee().getId(),billerId)){
            throw new AuthorizationException(UNAUTHORIZED);
        }
     return meterReadingService.getMeterReadings(areaName,biller,billerId,page,size,name,sortDirection);
    }

    private void verifyBiller(String meterNo,PlatformUsers biller){
        String areaName=customerMeterService.getAreaNameFromCustomerMeter(meterNo);
        ServiceArea serviceArea=serviceAreaRepository.findByArea_NameAndEmployee_Id(areaName,biller.getId())
                .orElseThrow(()->new NotFoundException(AREA+NOT_FOUND));
        if(!Objects.equals(serviceArea.getEmployee().getUsername(),biller.getUsername())){
            throw new AuthorizationException(UNAUTHORIZED);
        }

    }

}
