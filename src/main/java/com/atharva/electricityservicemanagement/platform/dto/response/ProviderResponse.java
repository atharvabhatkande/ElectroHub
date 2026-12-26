package com.atharva.electricityservicemanagement.platform.dto.response;

import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ProviderResponse {
    private String tenantId;
    private String providerName;
}
