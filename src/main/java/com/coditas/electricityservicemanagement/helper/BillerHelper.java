package com.coditas.electricityservicemanagement.helper;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.common.exception.AuthorizationException;
import com.coditas.electricityservicemanagement.common.exception.NotFoundException;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterResponseForBill;
import com.coditas.electricityservicemanagement.platform.entity.Area;
import com.coditas.electricityservicemanagement.platform.entity.PlatformUsers;
import com.coditas.electricityservicemanagement.platform.entity.ServiceArea;
import com.coditas.electricityservicemanagement.platform.repository.AreaRepository;
import com.coditas.electricityservicemanagement.platform.repository.ServiceAreaRepository;
import com.coditas.electricityservicemanagement.tenant.service.CustomerMeterService;
import com.coditas.electricityservicemanagement.tenant.service.MeterReadingService;
import lombok.RequiredArgsConstructor;
import org.hibernate.query.sqm.UnaryArithmeticOperator;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

import static com.coditas.electricityservicemanagement.common.constants.ValidationConstants.AREA;
import static com.coditas.electricityservicemanagement.common.constants.ValidationConstants.NOT_FOUND;
import static com.coditas.electricityservicemanagement.platform.constants.AuthConstants.UNAUTHORIZED;

@Component
@RequiredArgsConstructor
public class BillerHelper {

    private final CustomerMeterService customerMeterService;
    private final MeterReadingService meterReadingService;
    private final ServiceAreaRepository serviceAreaRepository;


    public List<CustomerMeterResponseForBill> getAllCustomerMeterForBilling(String areaName) {

        return customerMeterService.getAllCustomerMeterForBilling(areaName);
    }

    public SingleResponse generateMeterReadings(String customerMeterNo, PlatformUsers biller) {
        String areaName=customerMeterService.getAreaNameFromCustomerMeter(customerMeterNo);
        ServiceArea serviceArea=serviceAreaRepository.findByArea_NameAndEmployee_Id(areaName,biller.getId())
                .orElseThrow(()->new NotFoundException(AREA+NOT_FOUND));
        if(!Objects.equals(serviceArea.getEmployee().getUsername(),biller.getUsername())){
            throw new AuthorizationException(UNAUTHORIZED);
        }
        return meterReadingService.generateMeterReadings(customerMeterNo,biller.getId());
    }
}
