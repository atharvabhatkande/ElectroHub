package com.atharva.electricityservicemanagement.tenant.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class BpoResponse {
    private Long bpoId;
    private String bpoName;
    private Long stateId;
    private String stateName;
    private boolean active;
}
