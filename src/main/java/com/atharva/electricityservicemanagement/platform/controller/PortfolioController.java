package com.atharva.electricityservicemanagement.platform.controller;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.request.PortfolioAssignRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.PortfolioUpdateRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.ApplicationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.PortfolioResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.service.PortfolioService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/platform/portfolio")
@RequiredArgsConstructor
public class PortfolioController {
    private final PortfolioService portfolioService;

    @PostMapping
    public ResponseEntity<ApplicationResponse<SingleResponse>>assignPortfolio(@Valid @RequestBody PortfolioAssignRequest portfolioAssignRequest, @AuthenticationPrincipal PlatformUsers assignedBy){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(portfolioService.assignPortfolio(portfolioAssignRequest,assignedBy));
        return ResponseEntity.status(HttpStatus.CREATED).body(applicationResponse);

    }

    @GetMapping
    public ResponseEntity<ApplicationResponse<PageResponse<PortfolioResponse>>>getAllPortfolios(
            @AuthenticationPrincipal PlatformUsers platformUser,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "5") int size,
            @RequestParam(defaultValue = "id") String name,
            @RequestParam(defaultValue = "desc") String sortDirection
            ){
        ApplicationResponse<PageResponse<PortfolioResponse>>applicationResponse=new ApplicationResponse<>(portfolioService.getAllPortfolios(page,platformUser,size,name,sortDirection));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);

    }
    @GetMapping("/{portfolioId}")
    public ResponseEntity<ApplicationResponse<PortfolioResponse>>getPortfolio(@PathVariable Long portfolioId,@AuthenticationPrincipal PlatformUsers platformUser){
        ApplicationResponse<PortfolioResponse>applicationResponse=new ApplicationResponse<>(portfolioService.getPortfolio(portfolioId,platformUser));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);

    }

    @PatchMapping("/{portfolioId}")
    public ResponseEntity<ApplicationResponse<SingleResponse>>updatePortfolio(@PathVariable Long portfolioId,@Valid @RequestBody PortfolioUpdateRequest portfolioUpdateRequest){
        ApplicationResponse<SingleResponse>applicationResponse=new ApplicationResponse<>(portfolioService.updatePortfolio(portfolioId,portfolioUpdateRequest));
        return ResponseEntity.status(HttpStatus.OK).body(applicationResponse);

    }

}
