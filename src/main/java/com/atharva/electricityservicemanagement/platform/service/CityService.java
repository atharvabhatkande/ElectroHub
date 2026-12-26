package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.request.CityHeadAssignRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.CityRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.CityResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.DistrictCityResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.StateDistrictCityResponse;
import com.atharva.electricityservicemanagement.platform.entity.City;
import com.atharva.electricityservicemanagement.platform.entity.District;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.State;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.mappers.CityMapper;
import com.atharva.electricityservicemanagement.platform.repository.CityRepository;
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
public class CityService {
    private final CityRepository cityRepository;
    private final DistrictRepository districtRepository;
    private final InvitationService invitationService;
    private final CityMapper cityMapper;
    private final PlatformUserRepository platformUserRepository;
    private final StaffService staffService;
    private final StateRepository stateRepository;


    //one transaction, so a failed invitation does not leave a city behind
    @Transactional
    public SingleResponse addCity(CityRequest cityRequest, PlatformUsers districtHead) {
        District district=districtRepository.findById(cityRequest.getDistrictId())
                .orElseThrow(()->new NotFoundException(DISTRICT+" "+NOT_FOUND));
        if(!Objects.equals(district.getDistrictHead().getUsername(),districtHead.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }

        //the name must be unique inside its district only
        String cityName=cityRequest.getCityName().trim();
        if(cityRepository.existsByNameIgnoreCaseAndDistrict_Id(cityName,district.getId())){
            throw new AlreadyExistException(CITY+" "+ALREADY_EXIST);
        }

        //a registered head is assigned directly. Otherwise the creator holds the city until the invited person registers
        boolean isRegistered=platformUserRepository.existsByUsername(cityRequest.getCityHeadEmail());
        PlatformUsers cityHead=isRegistered
                ? staffService.getActiveUserWithRole(cityRequest.getCityHeadEmail(),RoleType.CITY_HEAD)
                : districtHead;

        City newCity=City.builder()
                .name(cityName)
                .district(district)
                .cityHead(cityHead)
                .build();
        cityRepository.save(newCity);
        if(!isRegistered){
            invitationService.inviteCityHead(cityRequest.getCityHeadEmail(),newCity,districtHead);
        }
        return SingleResponse.builder()
                .message(CITY_CREATED)
                .id(newCity.getId())
                .build();
    }

    //get allStates->allDistricts->allCity
    public PageResponse<StateDistrictCityResponse> getALlCityOfAllStates(int pageNo,int size,String name,String sortDirection,PlatformUsers platformUser) {

        Pageable pageable=PageRequests.of(pageNo,size,name,sortDirection);
        Page<City>cities=findVisible(platformUser,pageable);
        List<StateDistrictCityResponse>stateDistrictCityResponses= cityMapper.stateDistrictCityResponseList(cities.getContent());
        return new PageResponse<>(stateDistrictCityResponses,pageNo,size,cities.getTotalElements(),cities.getTotalPages(),cities.isLast());
    }



    //heads see only the locations they are responsible for, management and sales see all
    private Page<City> findVisible(PlatformUsers platformUser,Pageable pageable){
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.CITY_HEAD){
            return cityRepository.findByCityHead_Id(platformUser.getId(),pageable);
        }
        if(higherRole==RoleType.DISTRICT_HEAD){
            return cityRepository.findByDistrict_DistrictHead_Id(platformUser.getId(),pageable);
        }
        if(higherRole==RoleType.STATE_HEAD){
            return cityRepository.findByDistrict_State_StateHead_Id(platformUser.getId(),pageable);
        }
        return cityRepository.findAll(pageable);
    }

    //get single city
    public CityResponse getCity(Long cityId, PlatformUsers platformUser) {
        City city= cityRepository.findById(cityId)
                .orElseThrow(()->new NotFoundException(String.format(CITY+" "+NOT_FOUND)));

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
        return cityMapper.cityResponse(city);

    }
   //get state->districts->city
    public StateDistrictCityResponse getALlCityOfState(Long stateId, int pageNo, int size, PlatformUsers platformUser) {
        Pageable pageable=PageRequests.of(pageNo,size);
        State state= stateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(String.format(STATE+" "+NOT_FOUND)));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.STATE_HEAD){
            if(!Objects.equals(state.getStateHead().getUsername(), platformUser.getUsername())){
                throw new AuthorizationException(ACCESS_DENIED);
            }
        }
        Page<City>cityList=cityRepository.findByDistrict_State_Id(stateId,pageable);
        return cityMapper.stateDistrictCityResponse(state,cityList.getContent());
    }


    //getCities of  Districts
    public DistrictCityResponse getCitiesOfDistrict(Long districtId,int pageNo,int size,PlatformUsers platformUser){
        District district=districtRepository.findById(districtId)
                .orElseThrow(()->new NotFoundException(DISTRICT+" "+NOT_FOUND));

        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.DISTRICT_HEAD){
            if(!Objects.equals(district.getDistrictHead().getUsername(),platformUser.getUsername())){
                throw new AuthorizationException(ACCESS_DENIED);
            }
        }

        if(higherRole==RoleType.STATE_HEAD){
            if(!Objects.equals(district.getState().getStateHead().getUsername(),platformUser.getUsername())){
                throw new AuthorizationException(ACCESS_DENIED);
            }
        }

        Pageable pageable=PageRequests.of(pageNo,size);
        Page<City>cityList=cityRepository.findByDistrict_Id(districtId,pageable);

        return cityMapper.districtCityResponse(district,cityList);
    }


    public SingleResponse assignCityHead(CityHeadAssignRequest cityHeadAssignRequest, Long cityId, PlatformUsers districtHead) {
        City city=cityRepository.findById(cityId)
                .orElseThrow(()->new NotFoundException(CITY+" "+NOT_FOUND));

        if(!Objects.equals(city.getDistrict().getDistrictHead().getUsername(),districtHead.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }

        PlatformUsers cityHeadAccount=staffService.getActiveUserWithRole(cityHeadAssignRequest.getCityHeadEmail(),RoleType.CITY_HEAD);
        city.setCityHead(cityHeadAccount);
        cityRepository.save(city);

        return SingleResponse.builder()
                .message(CITY_HEAD_ASSIGNED)
                .build();
    }


}
