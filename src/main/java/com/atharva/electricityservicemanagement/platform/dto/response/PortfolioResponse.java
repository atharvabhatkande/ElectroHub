package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class PortfolioResponse {

    private Long portfolioId;
    private boolean active;
    private TenantResponse tenantResponse;
    private String salesPersonEmail;
}
