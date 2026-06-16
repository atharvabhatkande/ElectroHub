package com.coditas.electricityservicemanagement.platform.controller;

import com.coditas.electricityservicemanagement.common.config.TenantContext;
import com.coditas.electricityservicemanagement.common.dto.response.SingleResponse;
import com.coditas.electricityservicemanagement.helper.CrmHelper;
import com.coditas.electricityservicemanagement.platform.dto.request.CustomerOnBoardRequest;
import com.coditas.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.CrmMeterDetailsResponse;
import com.coditas.electricityservicemanagement.platform.service.CrmService;
import com.coditas.electricityservicemanagement.tenant.dto.request.MeterConnectionRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/crm")
public class CrmController {
    private final CrmService crmService;
    private static final Logger logger = LoggerFactory.getLogger(CrmController.class);
    private final CrmHelper crmHelper;


    @PostMapping("/customer/on-board")
    public ResponseEntity<ApplicationResponse<SingleResponse>>onBoardCustomerToTenant(@Valid @RequestBody CustomerOnBoardRequest customerOnBoardRequest){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(crmService.addCustomer(customerOnBoardRequest));
        logger.info(TenantContext.getCurrentTenant());
        logger.info(TenantContext.getCurrentSchema());
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @GetMapping("/tenant/{tenantId}/meter-details")
    public ResponseEntity<ApplicationResponse<List<CrmMeterDetailsResponse>>>getMeterDetails(@PathVariable String tenantId){
        ApplicationResponse<List<CrmMeterDetailsResponse>>applicationResponse=new ApplicationResponse<>(crmService.getMeterDetails(tenantId));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);

    }

    @PostMapping("/meter-connection")
    public ResponseEntity<ApplicationResponse<SingleResponse>>createMeterConnection(@RequestBody MeterConnectionRequest meterConnectionRequest){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(crmService.createMeterConnection(meterConnectionRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

}
