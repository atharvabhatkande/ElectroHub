package com.coditas.electricityservicemanagement.tenant.controller;

import com.coditas.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.coditas.electricityservicemanagement.tenant.dto.response.MeterInstallationResponse;
import com.coditas.electricityservicemanagement.tenant.service.MeterConnectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/tenant/meter-connection")
@RequiredArgsConstructor
public class MeterConnectionController {

    private final MeterConnectionService meterConnectionService;

    @GetMapping("/{connectionId}")
    public ResponseEntity<ApplicationResponse<MeterInstallationResponse>>getMeterConnection(@PathVariable Long connectionId){
        ApplicationResponse<MeterInstallationResponse>applicationResponse=new ApplicationResponse<>(meterConnectionService.getMeterConnection(connectionId));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);

    }

    @GetMapping("/customer/{customerId}/page/{pageNo}")
    public ResponseEntity<ApplicationResponse<List<MeterInstallationResponse>>>getMeterConnectionOfCustomer(@PathVariable Long customerId,@PathVariable int pageNo){
        ApplicationResponse<List<MeterInstallationResponse>>applicationResponse=new ApplicationResponse<>(meterConnectionService.getMeterConnectionOfCustomer(customerId,pageNo));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);

    }


}
