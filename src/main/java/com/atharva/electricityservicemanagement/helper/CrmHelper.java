package com.atharva.electricityservicemanagement.helper;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.request.CustomerOnBoardRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.CrmMeterDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.dto.request.MeterConnectionRequest;
import com.atharva.electricityservicemanagement.tenant.service.CustomerService;
import com.atharva.electricityservicemanagement.tenant.service.MeterConnectionService;
import com.atharva.electricityservicemanagement.tenant.service.MeterTypeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.RequestToViewNameTranslator;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CrmHelper {

    private final CustomerService customerService;
    private final MeterTypeService meterTypeService;
    private final MeterConnectionService meterConnectionService;
    private final RequestToViewNameTranslator viewNameTranslator;

    public String addCustomer(CustomerOnBoardRequest customerOnBoardRequest){
        return customerService.addCustomer(customerOnBoardRequest);
    }

    public PageResponse<CrmMeterDetailsResponse> getMeterDetailsForCrm(int page,int size,String name,String sortDirection){
        return meterTypeService.getMeterDetailsForCrm(page,size,name,sortDirection);
    }

    public SingleResponse createMeterConnection(MeterConnectionRequest meterConnectionRequest) {

        return meterConnectionService.createMeterConnection(meterConnectionRequest);
    }
}
