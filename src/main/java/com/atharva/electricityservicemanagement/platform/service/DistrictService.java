package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.request.DistrictHeadAssignRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.DistrictRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.DistrictResponse;
import com.atharva.electricityservicemanagement.platform.entity.District;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.State;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.mappers.DistrictMapper;
import com.atharva.electricityservicemanagement.platform.repository.DistrictRepository;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.StateRepository;
import jakarta.transaction.Transactional;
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
public class DistrictService {
    private final DistrictRepository districtRepository;
    private final StateRepository stateRepository;
    private final InvitationService invitationService;
    private final DistrictMapper districtMapper;
    private final PlatformUserRepository platformUserRepository;
    private final StaffService staffService;
    //one transaction, so a failed invitation does not leave a district behind
    @Transactional
    public SingleResponse addDistrict(DistrictRequest districtRequest, PlatformUsers stateHead) {
        State state=stateRepository.findById(districtRequest.getStateId())
                .orElseThrow(()->new NotFoundException(STATE+" "+NOT_FOUND));
        if(!Objects.equals(state.getStateHead().getUsername(),stateHead.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }

        //the name must be unique inside its state only
        String districtName=districtRequest.getDistrictName().trim();
        if(districtRepository.existsByNameIgnoreCaseAndState_Id(districtName,state.getId())){
            throw new AlreadyExistException(DISTRICT+" "+ALREADY_EXIST);
        }

        //a registered head is assigned directly. Otherwise the creator holds the district until the invited person registers
        boolean isRegistered=platformUserRepository.existsByUsername(districtRequest.getDistrictHeadEmail());
        PlatformUsers districtHead=isRegistered
                ? staffService.getActiveUserWithRole(districtRequest.getDistrictHeadEmail(),RoleType.DISTRICT_HEAD)
                : stateHead;

        District newDistrict=District.builder()
                .name(districtName)
                .state(state)
                .districtHead(districtHead)
                .build();
        districtRepository.save(newDistrict);
        if(!isRegistered){
            invitationService.inviteDistrictHead(districtRequest.getDistrictHeadEmail(),newDistrict,stateHead);
        }
        return SingleResponse.builder()
                .message(DISTRICT_CREATED)
                .id(newDistrict.getId())
                .build();
    }

    public PageResponse<DistrictResponse> getALlDistricts(int page,int size,String name,String sortDirection,PlatformUsers platformUser) {
        Pageable pageable=PageRequests.of(page,size,name,sortDirection);
        Page<District>districts= findVisible(platformUser,pageable);

        List<DistrictResponse>districtResponses=districts.getContent().stream()
                .map(districtMapper::toDto)
                .toList();


        return new PageResponse<>(districtResponses,page,size,districts.getTotalElements(),districts.getTotalPages(),districts.isLast());
    }

    public DistrictResponse getDistrict(Long districtId,PlatformUsers platformUser) {
        District district= districtRepository.findById(districtId)
                .orElseThrow(()->new NotFoundException(String.format(DISTRICT+" "+NOT_FOUND)));

        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.DISTRICT_HEAD && !Objects.equals(district.getDistrictHead().getUsername(), platformUser.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        if(higherRole==RoleType.STATE_HEAD && !Objects.equals(district.getState().getStateHead().getUsername(), platformUser.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        return districtMapper.toDto(district);
    }

    //heads see only the locations they are responsible for, management and sales see all
    private Page<District> findVisible(PlatformUsers platformUser,Pageable pageable){
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.DISTRICT_HEAD){
            return districtRepository.findByDistrictHead_Id(platformUser.getId(),pageable);
        }
        if(higherRole==RoleType.STATE_HEAD){
            return districtRepository.findByState_StateHead_Id(platformUser.getId(),pageable);
        }
        return districtRepository.findAll(pageable);
    }

    public SingleResponse assignDistrictHead(DistrictHeadAssignRequest districtHeadAssignRequest, Long districtId,PlatformUsers stateHead) {
        District district=districtRepository.findById(districtId)
                .orElseThrow(()->new NotFoundException(DISTRICT+" "+NOT_FOUND));

        if(!Objects.equals(district.getState().getStateHead().getUsername(),stateHead.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }

        PlatformUsers districtHead=staffService.getActiveUserWithRole(districtHeadAssignRequest.getDistrictHeadEmail(),RoleType.DISTRICT_HEAD);
        district.setDistrictHead(districtHead);
        districtRepository.save(district);

        return SingleResponse.builder()
                .message(DISTRICT_HEAD_ASSIGNED)
                .build();
    }

    public PageResponse<DistrictResponse> getALlDistrictsOfState(Long stateId, int pageNo,PlatformUsers platformUser,int size,String name,String sortDirection) {

        Pageable pageable=PageRequests.of(pageNo,size,name,sortDirection);
        State state= stateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(String.format(STATE+" "+NOT_FOUND)));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.STATE_HEAD && !Objects.equals(state.getStateHead().getUsername(), platformUser.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        Page<District>districtList=districtRepository.findByState_Id(stateId,pageable);
        List<DistrictResponse>districtResponses= districtList.stream().map(districtMapper::toDto).toList();
        return new PageResponse<>(districtResponses,pageNo,size,districtList.getTotalElements(),districtList.getTotalPages(),districtList.isLast());
    }
}
