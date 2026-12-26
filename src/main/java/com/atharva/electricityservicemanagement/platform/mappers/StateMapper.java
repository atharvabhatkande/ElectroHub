package com.atharva.electricityservicemanagement.platform.mappers;

import com.atharva.electricityservicemanagement.platform.dto.response.StateResponse;
import com.atharva.electricityservicemanagement.platform.entity.State;
import org.springframework.stereotype.Component;

@Component
public class StateMapper {

    public StateResponse toDto(State state){
        return StateResponse.builder()
                .stateId(state.getId())
                .stateName(state.getName())
                .stateHeadEmail(state.getStateHead().getUsername())
                .build();
    }
}
