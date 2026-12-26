package com.atharva.electricityservicemanagement.tenant.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerResponse;
import com.atharva.electricityservicemanagement.tenant.service.CustomerService;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

//the token decides the tenant, and every staff member may see all customers of their own provider
@RestController
@RequiredArgsConstructor
@RequestMapping("/tenant/customer")
public class TenantCustomerController {
    private final CustomerService customerService;

    @Operation(summary = "List the customers of the own provider",description = "Search looks at name, email and mobile number. Sort by id, name or username")
    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<CustomerResponse>>> getCustomers(
            @RequestParam(defaultValue = "") String search,
            @RequestParam(required = false) Long cityId,
            @RequestParam(required = false) Long areaId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
    ){
        return ResponseEntity.ok(new ApplicationResponse<>(customerService.getCustomers(search,cityId,areaId,page,size,name,sortDirection,null)));
    }

    @GetMapping("/{customerId}")
    public ResponseEntity<ApplicationResponse<CustomerDetailsResponse>> getCustomer(@PathVariable Long customerId){
        return ResponseEntity.ok(new ApplicationResponse<>(customerService.getCustomer(customerId,null)));
    }
}
