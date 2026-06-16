package com.coditas.electricityservicemanagement.helper;

import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.platform.dto.request.CustomerOnBoardRequest;
import com.coditas.electricityservicemanagement.platform.dto.response.CrmMeterDetailsResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.coditas.electricityservicemanagement.tenant.dto.request.MeterConnectionRequest;
import com.coditas.electricityservicemanagement.tenant.service.CustomerService;
import com.coditas.electricityservicemanagement.tenant.service.MeterBillingPlanService;
import com.coditas.electricityservicemanagement.tenant.service.MeterConnectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.RequestToViewNameTranslator;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CrmHelper {

    private final CustomerService customerService;
    private final MeterBillingPlanService meterBillingPlanService;
    private final MeterConnectionService meterConnectionService;
    private final RequestToViewNameTranslator viewNameTranslator;

    public String addCustomer(CustomerOnBoardRequest customerOnBoardRequest){
        return customerService.addCustomer(customerOnBoardRequest);
    }

    public List<CrmMeterDetailsResponse> getMeterDetailsForCrm(){
        return meterBillingPlanService.getMeterDetailsForCrm();
    }

    public SingleResponse createMeterConnection(MeterConnectionRequest meterConnectionRequest) {

        return meterConnectionService.createMeterConnection(meterConnectionRequest);
    }
}
