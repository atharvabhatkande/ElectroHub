package com.atharva.electricityservicemanagement.platform.service;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.request.AreaRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.platform.entity.*;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.mappers.AreaMapper;
import com.atharva.electricityservicemanagement.platform.repository.AreaRepository;
import com.atharva.electricityservicemanagement.platform.repository.CityRepository;
import com.atharva.electricityservicemanagement.platform.repository.DistrictRepository;
import com.atharva.electricityservicemanagement.platform.repository.StateRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.ACCESS_DENIED;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.NOT_FOUND;

@Service
@RequiredArgsConstructor
public class AreaService {
    private final AreaRepository areaRepository;
    private final CityRepository cityRepository;
    private final AreaMapper areaMapper;
    private final DistrictRepository districtRepository;
    private final StateRepository stateRepository;

    public SingleResponse addArea(@Valid AreaRequest areaRequest, PlatformUsers cityHead) {
        City city=cityRepository.findById(areaRequest.getCityId())
                .orElseThrow(()->new NotFoundException(CITY+" "+NOT_FOUND));
        if(!Objects.equals(city.getCityHead().getUsername(),cityHead.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }

        //the name must be unique inside its city only
        String areaName=areaRequest.getAreaName().trim();
        if(areaRepository.existsByNameIgnoreCaseAndCity_Id(areaName,city.getId())){
            throw new AlreadyExistException(AREA+" "+ALREADY_EXIST);
        }
        Area newArea=Area.builder()
                .name(areaName)
                .city(city)
                .pincode(areaRequest.getPincode())
                .build();
        areaRepository.save(newArea);
        return SingleResponse.builder()
                .message(AREA_CREATED)
                .id(newArea.getId())
                .build();
    }

    //heads see only the locations they are responsible for, management and sales see all
    private Page<Area> findVisible(PlatformUsers platformUser,Pageable pageable){
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.CITY_HEAD){
            return areaRepository.findByCity_CityHead_Id(platformUser.getId(),pageable);
        }
        if(higherRole==RoleType.DISTRICT_HEAD){
            return areaRepository.findByCity_District_DistrictHead_Id(platformUser.getId(),pageable);
        }
        if(higherRole==RoleType.STATE_HEAD){
            return areaRepository.findByCity_District_State_StateHead_Id(platformUser.getId(),pageable);
        }
        return areaRepository.findAll(pageable);
    }

    public AreaResponse getArea(Long areaId, PlatformUsers platformUser) {

        Area area=areaRepository.findById(areaId)
                .orElseThrow(()->new NotFoundException(AREA+" "+NOT_FOUND));


        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.CITY_HEAD){
            if(!Objects.equals(area.getCity().getCityHead().getUsername(), platformUser.getUsername())){
                throw new AuthorizationException(ACCESS_DENIED);
            }
        }

        if(higherRole==RoleType.DISTRICT_HEAD){
            if(!Objects.equals(area.getCity().getDistrict().getDistrictHead().getUsername(), platformUser.getUsername())){
                throw new AuthorizationException(ACCESS_DENIED);
            }
        }

        if(higherRole==RoleType.STATE_HEAD){
            if(!Objects.equals(area.getCity().getDistrict().getState().getStateHead().getUsername(), platformUser.getUsername())){
                throw new AuthorizationException(ACCESS_DENIED);
            }
        }
        return areaMapper.areaResponse(area);
    }

    public CityAreaResponse getAreaOfCity(Long cityId, PlatformUsers platformUser,int pageNo,int size) {
        Pageable pageable=PageRequests.of(pageNo,size);

        City city=cityRepository.findById(cityId)
                .orElseThrow(()->new NotFoundException(CITY+" "+NOT_FOUND));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.CITY_HEAD){
            if(!Objects.equals(city.getCityHead().getUsername(), platformUser.getUsername())){
                throw new AuthorizationException(ACCESS_DENIED);
            }
        }

        if(higherRole==RoleType.DISTRICT_HEAD){
            if(!Objects.equals(city.getDistrict().getDistrictHead().getUsername(), platformUser.getUsername())){
                throw new AuthorizationException(ACCESS_DENIED);
            }
        }

        if(higherRole==RoleType.STATE_HEAD){
            if(!Objects.equals(city.getDistrict().getState().getStateHead().getUsername(), platformUser.getUsername())){
                throw new AuthorizationException(ACCESS_DENIED);
            }
        }
        Page<Area> areaList=areaRepository.findByCity_Id(cityId,pageable);

        return areaMapper.cityAreaResponse(city,areaList.getContent());
    }

    public DistrictCityAreaResponse getAreaOfDistrict(Long districtId, PlatformUsers platformUser, int pageNo,int size) {
        Pageable pageable=PageRequests.of(pageNo,size);

        District district=districtRepository.findById(districtId)
                .orElseThrow(()->new NotFoundException(DISTRICT+" "+NOT_FOUND));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());

        if(higherRole==RoleType.DISTRICT_HEAD && !Objects.equals(district.getDistrictHead().getUsername(), platformUser.getUsername())){
                throw new AuthorizationException(ACCESS_DENIED);
        }

        if(higherRole==RoleType.STATE_HEAD &&  !Objects.equals(district.getState().getStateHead().getUsername(), platformUser.getUsername())){
                throw new AuthorizationException(ACCESS_DENIED);
        }

        Page<Area>areaList=areaRepository.findByCity_District_Id(districtId,pageable);
        return areaMapper.districtCityAreaResponse(district,areaList.getContent());

    }

    public StateDistrictCityAreaResponse getAreaOfState(Long stateId, PlatformUsers platformUser, int pageNo,int size) {
        Pageable pageable=PageRequests.of(pageNo,size);

        State state=stateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(STATE+" "+NOT_FOUND));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.STATE_HEAD && !Objects.equals(state.getStateHead().getUsername(), platformUser.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }


        Page<Area>areas=areaRepository.findByCity_District_State_Id(stateId,pageable);

        return areaMapper.stateDistrictCityAreaResponse(state,areas.getContent());
    }

    public PageResponse<StateDistrictCityAreaResponse> getAreaOfAllState(int page,int size,String name,String sortDirection,PlatformUsers platformUser) {

        Pageable pageable=PageRequests.of(page,size,name,sortDirection);

        Page<Area>areas=findVisible(platformUser,pageable);
        List<StateDistrictCityAreaResponse>list=areaMapper.stateDistrictCityAreaResponseList(areas.getContent());

        return new PageResponse<>(list,page,size,areas.getTotalElements(),areas.getTotalPages(),areas.isLast());

    }



}
