package com.atharva.electricityservicemanagement.common.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SingleResponse {

    private String message;
    //id of the created record, left out when nothing was created
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Long id;
}
