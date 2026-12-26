package com.atharva.electricityservicemanagement.tenant.controller;

import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.MeterInstallationResponse;
import com.atharva.electricityservicemanagement.tenant.service.MeterConnectionService;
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
    public ResponseEntity<ApplicationResponse<List<MeterInstallationResponse>>>getMeterConnectionOfCustomer(@PathVariable Long customerId,@PathVariable int pageNo,@RequestParam(defaultValue = "5") int size){
        ApplicationResponse<List<MeterInstallationResponse>>applicationResponse=new ApplicationResponse<>(meterConnectionService.getMeterConnectionOfCustomer(customerId,pageNo,size));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }


}
