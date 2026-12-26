package com.atharva.electricityservicemanagement.tenant.controller;

import com.atharva.electricityservicemanagement.common.dto.request.LoginRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.RefreshTokenRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.AccessTokenResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.LoginResponseTokens;
import com.atharva.electricityservicemanagement.platform.dto.response.LogoutResponse;
import com.atharva.electricityservicemanagement.tenant.dto.request.TenantRegisterRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantRegisterResponse;
import com.atharva.electricityservicemanagement.tenant.entity.TenantUsers;
import com.atharva.electricityservicemanagement.tenant.service.TenantAuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;

@RestController
@RequiredArgsConstructor
@RequestMapping("/tenant/auth")
public class TenantAuthController {
    private static final String TENANT_HEADER="X-TENANT-NAME";
    private static final String TENANT_HEADER_DESCRIPTION="The id of the tenant, not its name";

    private final TenantAuthService tenantAuthService;

    @Operation(summary = "Register the invited POC",parameters = @Parameter(in = ParameterIn.HEADER,name = TENANT_HEADER,description = TENANT_HEADER_DESCRIPTION,required = true))
    @PostMapping("/register/poc")
    public ResponseEntity<ApplicationResponse<TenantRegisterResponse>> registerTenantPoc(@Valid @RequestBody TenantRegisterRequest request){
        ApplicationResponse<TenantRegisterResponse>applicationResponse=new ApplicationResponse<>(tenantAuthService.registerTenantPoc(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @Operation(summary = "Register an invited staff member",parameters = @Parameter(in = ParameterIn.HEADER,name = TENANT_HEADER,description = TENANT_HEADER_DESCRIPTION,required = true))
    @PostMapping("/register")
    public ResponseEntity<ApplicationResponse<TenantRegisterResponse>> registerTenantUser(@Valid @RequestBody TenantRegisterRequest request){
        ApplicationResponse<TenantRegisterResponse>applicationResponse=new ApplicationResponse<>(tenantAuthService.registerTenantUser(request));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @Operation(summary = "Log in as a tenant user",parameters = @Parameter(in = ParameterIn.HEADER,name = TENANT_HEADER,description = TENANT_HEADER_DESCRIPTION,required = true))
    @PostMapping("/login")
    public ResponseEntity<ApplicationResponse<LoginResponseTokens>>loginTenantUser(@Valid @RequestBody LoginRequest request,HttpServletRequest httpRequest){
        ApplicationResponse<LoginResponseTokens>applicationResponse=new ApplicationResponse<>(tenantAuthService.loginTenantUser(request,httpRequest.getRemoteAddr()));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @PostMapping("/logout")
    public ResponseEntity<ApplicationResponse<LogoutResponse>>logoutUser(@AuthenticationPrincipal TenantUsers tenantUser){
        ApplicationResponse<LogoutResponse>applicationResponse=new ApplicationResponse<>(tenantAuthService.logoutUser(tenantUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

    @Operation(summary = "Get a new access token",parameters = @Parameter(in = ParameterIn.HEADER,name = TENANT_HEADER,description = TENANT_HEADER_DESCRIPTION,required = true))
    @PostMapping("/refresh")
    public ResponseEntity<ApplicationResponse<AccessTokenResponse>>generateAccessToken(@Valid @RequestBody RefreshTokenRequest request){
        ApplicationResponse<AccessTokenResponse>applicationResponse=new ApplicationResponse<>(tenantAuthService.generateAccessToken(request));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);
    }

}
