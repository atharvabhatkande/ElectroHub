package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.dto.request.AccountStatusRequest;
import com.atharva.electricityservicemanagement.common.dto.request.NameUpdateRequest;
import com.atharva.electricityservicemanagement.common.dto.response.CurrentUserResponse;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.ForbiddenException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.response.LocationResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.StaffDetailsResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.StaffResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.mappers.LocationMapper;
import com.atharva.electricityservicemanagement.platform.mappers.StaffMapper;
import com.atharva.electricityservicemanagement.platform.repository.*;
import com.atharva.electricityservicemanagement.platform.repository.RefreshTokenRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.*;

@Service
@RequiredArgsConstructor
public class StaffService {
    private static final List<String> SORT_FIELDS=List.of("id","username","fullName");

    private final PlatformUserRepository platformUserRepository;
    private final StateRepository stateRepository;
    private final DistrictRepository districtRepository;
    private final CityRepository cityRepository;
    private final ServiceAreaRepository serviceAreaRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final StaffMapper staffMapper;
    private final LocationMapper locationMapper;

    public PageResponse<StaffResponse> getStaff(RoleType role,Long stateId,Long districtId,Long cityId,
                                                int page,int size,String name,String sortDirection,PlatformUsers platformUser) {
        Pageable pageable=PageRequests.of(page,size,name,sortDirection,SORT_FIELDS);
        Page<PlatformUsers> staff=platformUserRepository.findStaff(getHeadIdFilter(platformUser),role,getHigherRoles(role),
                stateId,districtId,cityId,pageable);
        List<StaffResponse> staffResponses=staff.getContent().stream()
                .map(staffMapper::staffResponse)
                .toList();
        return new PageResponse<>(staffResponses,page,size,staff.getTotalElements(),staff.getTotalPages(),staff.isLast());
    }

    public StaffDetailsResponse getStaffMember(Long staffId,PlatformUsers platformUser) {
        Long headId=getHeadIdFilter(platformUser);
        PlatformUsers staffMember=platformUserRepository.findById(staffId)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        if(RoleType.getHighestPriorityRole(staffMember.getRoles())==RoleType.CUSTOMER){
            throw new NotFoundException(USER_NOT_FOUND);
        }
        if(headId!=null && !platformUserRepository.isVisibleToHead(staffId,headId)){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        return staffMapper.staffDetailsResponse(staffMember,findLocations(staffId));
    }

    public CurrentUserResponse getCurrentUser(PlatformUsers platformUser) {
        return staffMapper.currentUserResponse(platformUser,findLocations(platformUser.getId()));
    }

    @Transactional
    public CurrentUserResponse updateName(NameUpdateRequest nameUpdateRequest,PlatformUsers platformUser) {
        PlatformUsers user=platformUserRepository.findById(platformUser.getId())
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        user.setFullName(nameUpdateRequest.getFullName().trim());
        return getCurrentUser(user);
    }

    /**
     * Only a more senior user may change an account. So nobody can disable themselves or the highest administrator,
     * and at least one administrator always remains.
     */
    @Transactional
    public StaffResponse changeAccountStatus(Long staffId,AccountStatusRequest accountStatusRequest,PlatformUsers platformUser) {
        PlatformUsers staffMember=platformUserRepository.findById(staffId)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        RoleType staffRole=RoleType.getHighestPriorityRole(staffMember.getRoles());
        if(staffRole==RoleType.CUSTOMER){
            throw new NotFoundException(USER_NOT_FOUND);
        }
        if(RoleType.getHighestPriorityRole(platformUser.getRoles()).getValue()>=staffRole.getValue()){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        staffMember.setEnabled(accountStatusRequest.getEnabled());
        if(!staffMember.isEnabled()){
            //JwtFilter refuses the access token, this removes the refresh token
            refreshTokenRepository.findByUsername(staffMember.getUsername()).ifPresent(token->token.setTokenHash(null));
        }
        return staffMapper.staffResponse(staffMember);
    }

    //used whenever somebody is chosen for a location or a portfolio
    public PlatformUsers getActiveUserWithRole(String email,RoleType role) {
        PlatformUsers user=platformUserRepository.findByUsername(email)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        if(!user.getRoles().contains(role)){
            throw new ForbiddenException(ROLE_REQUIRED+role);
        }
        if(!user.isEnabled()){
            throw new ForbiddenException(USER_DISABLED);
        }
        return user;
    }

    //management sees all staff (null = no filter), a head only their own. Sales inherit the head roles but manage no staff
    private Long getHeadIdFilter(PlatformUsers platformUser) {
        RoleType highestRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(highestRole==RoleType.SALES){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        boolean isManagement=highestRole==RoleType.SUPER_ADMIN || highestRole==RoleType.MANAGEMENT;
        return isManagement ? null : platformUser.getId();
    }

    private List<RoleType> getHigherRoles(RoleType role) {
        if(role==null){
            return List.of();
        }
        return Arrays.stream(RoleType.values())
                .filter(otherRole->otherRole.getValue()<role.getValue())
                .toList();
    }

    private List<LocationResponse> findLocations(Long userId) {
        List<LocationResponse> locations=new ArrayList<>();
        stateRepository.findByStateHead_Id(userId,Pageable.unpaged()).forEach(state->locations.add(locationMapper.toDto(state)));
        districtRepository.findByDistrictHead_Id(userId,Pageable.unpaged()).forEach(district->locations.add(locationMapper.toDto(district)));
        cityRepository.findByCityHead_Id(userId,Pageable.unpaged()).forEach(city->locations.add(locationMapper.toDto(city)));
        serviceAreaRepository.findByEmployee_Id(userId).forEach(serviceArea->locations.add(locationMapper.toDto(serviceArea.getArea())));
        return locations;
    }
}
