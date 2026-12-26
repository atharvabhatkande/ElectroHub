package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.request.LoginRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.RefreshTokenRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.RegisterRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import io.swagger.v3.oas.annotations.Operation;

@RestController
@RequiredArgsConstructor
@RequestMapping("/platform/auth")
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register")
    public ResponseEntity<ApplicationResponse<RegisterResponse>>registerNewPlatformUser(@Valid @RequestBody RegisterRequest registerRequest){
        ApplicationResponse<RegisterResponse>applicationResponse=new ApplicationResponse<>(authService.registerPlatformUser(registerRequest));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);
    }

    @Operation(summary = "Log in as a platform user",description = "429 after too many wrong passwords")
    @PostMapping("/login")
    public ResponseEntity<ApplicationResponse<LoginResponseTokens>>loginPlatformUser(@Valid @RequestBody LoginRequest request,HttpServletRequest httpRequest){
        ApplicationResponse<LoginResponseTokens>applicationResponse=new ApplicationResponse<>(authService.loginPlatformUser(request,httpRequest.getRemoteAddr()));
        return new ResponseEntity<>(applicationResponse, HttpStatus.OK);
    }


    @PostMapping("/logout")
    public ResponseEntity<ApplicationResponse<LogoutResponse>>logoutUser(@AuthenticationPrincipal PlatformUsers platformUser){
        ApplicationResponse<LogoutResponse>applicationResponse=new ApplicationResponse<>(authService.logoutUser(platformUser));
        return new ResponseEntity<>(applicationResponse, HttpStatus.OK);
    }

    @Operation(summary = "Get a new access token",description = "Send only the refresh token, without an Authorization header")
    @PostMapping("/refresh")
    public ResponseEntity<ApplicationResponse<AccessTokenResponse>>generateAccessToken(@Valid @RequestBody RefreshTokenRequest request){
        ApplicationResponse<AccessTokenResponse>applicationResponse=new ApplicationResponse<>(authService.generateAccessToken(request));
        return new ResponseEntity<>(applicationResponse, HttpStatus.OK);
    }
}
