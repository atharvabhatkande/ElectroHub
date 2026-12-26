package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.request.StateHeadAssignRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.StateRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.StateResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.State;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.mappers.StateMapper;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.StateRepository;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.*;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.NOT_FOUND;

@Service
@RequiredArgsConstructor
public class StateService {
    private final StateRepository stateRepository;
    private final StateMapper stateMapper;
    private final InvitationService invitationService;
    private final PlatformUserRepository platformUserRepository;
    private final StaffService staffService;
    //one transaction, so a failed invitation does not leave a state behind
    @Transactional
    public SingleResponse addState(@Valid StateRequest stateRequest, PlatformUsers invitedBy) {
        String stateName=stateRequest.getName().trim();
        if(stateRepository.existsByNameIgnoreCase(stateName)){
            throw new AlreadyExistException(STATE+" "+ALREADY_EXIST);
        }

        //a registered head is assigned directly. Otherwise the creator holds the state until the invited person registers
        boolean isRegistered=platformUserRepository.existsByUsername(stateRequest.getStateHeadEmail());
        PlatformUsers stateHead=isRegistered
                ? staffService.getActiveUserWithRole(stateRequest.getStateHeadEmail(),RoleType.STATE_HEAD)
                : invitedBy;

        State newState=State.builder()
                .name(stateName)
                .stateHead(stateHead)
                .build();
        stateRepository.save(newState);
        if(!isRegistered){
            invitationService.inviteStateHead(stateRequest.getStateHeadEmail(),newState,invitedBy);
        }
        return SingleResponse.builder()
                .message(STATE_CREATED)
                .id(newState.getId())
                .build();
    }

    public PageResponse<StateResponse> getALlStates(int pageNo,int size,String name,String sortDirection,PlatformUsers platformUser) {


        Pageable pageable=PageRequests.of(pageNo,size,name,sortDirection);
        Page<State> states= findVisible(platformUser,pageable);
        List<StateResponse>stateResponses=states.getContent().stream()
                .map(stateMapper::toDto)
                .toList();
        return new PageResponse<>(stateResponses,pageNo,size,states.getTotalElements(),states.getTotalPages(),states.isLast());
    }

    public StateResponse getState(Long stateId,PlatformUsers platformUser) {
        State state= stateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(String.format(STATE+" "+NOT_FOUND)));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.STATE_HEAD && !Objects.equals(state.getStateHead().getUsername(), platformUser.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        return stateMapper.toDto(state);
    }

    //heads see only the locations they are responsible for, management and sales see all
    private Page<State> findVisible(PlatformUsers platformUser,Pageable pageable){
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.STATE_HEAD){
            return stateRepository.findByStateHead_Id(platformUser.getId(),pageable);
        }
        return stateRepository.findAll(pageable);
    }

    public SingleResponse assignStateHead(StateHeadAssignRequest stateHeadAssignRequest, Long stateId) {
        State state=stateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(STATE+" "+NOT_FOUND));

        PlatformUsers stateHead=staffService.getActiveUserWithRole(stateHeadAssignRequest.getStateHeadEmail(),RoleType.STATE_HEAD);
        state.setStateHead(stateHead);
        stateRepository.save(state);

        return SingleResponse.builder()
                .message(STATE_HEAD_ASSIGNED)
                .build();
    }
}
