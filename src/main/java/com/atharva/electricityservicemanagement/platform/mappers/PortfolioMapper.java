package com.atharva.electricityservicemanagement.platform.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.PortfolioResponse;
import com.atharva.electricityservicemanagement.platform.entity.Portfolio;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PortfolioMapper {
    private final TenantMapper tenantMapper;

    public PortfolioResponse portfolioResponse(Portfolio portfolio){
        return PortfolioResponse.builder()
                .portfolioId(portfolio.getId())
                .active(portfolio.isActive())
                .tenantResponse(tenantMapper.getALlToDto(portfolio.getTenant()))
                .salesPersonEmail(portfolio.getSalesUserId().getUsername())
                .build();
    }
}
