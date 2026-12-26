package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.dto.request.InvitationRequest;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AuthenticationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.platform.dto.request.AssignBillerRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.AssignTechnicianRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.ServiceAreaAssignRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.ServiceAreaRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.platform.entity.*;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.enums.ServiceType;
import com.atharva.electricityservicemanagement.platform.mappers.ServiceAreaMapper;
import com.atharva.electricityservicemanagement.platform.repository.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.*;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.UNAUTHORIZED;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.NOT_FOUND;

@Service
@RequiredArgsConstructor
public class ServiceAreaService {
    private final ServiceAreaRepository serviceAreaRepository;
    private final AreaRepository areaRepository;
    private final PlatformUserRepository platformUserRepository;
    private final CityRepository cityRepository;
    private final DistrictRepository districtRepository;
    private final StateRepository stateRepository;

    private final ServiceAreaMapper serviceAreaMapper;


    public SingleResponse addServiceArea(ServiceAreaRequest serviceAreaRequest) {
        PlatformUsers employee=platformUserRepository.findByUsername(serviceAreaRequest.getEmployeeEmail())
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        Area area=areaRepository.findById(serviceAreaRequest.getAreaId())
                .orElseThrow(()->new NotFoundException(AREA+NOT_FOUND));
        ServiceArea serviceArea=serviceAreaRepository.findByArea_IdAndEmployee_Id(serviceAreaRequest.getAreaId(),employee.getId())
                .orElse(null);

        if(!Objects.isNull(serviceArea)){
            throw new NotFoundException(SERVICE_AREA+ALREADY_EXIST);
        }
        ServiceArea newServiceArea=ServiceArea.builder()
                .employee(employee)
                .area(area)
                .serviceType(serviceAreaRequest.getServiceType())
                .build();

            serviceAreaRepository.save(newServiceArea);
            return SingleResponse.builder()
                    .message(SERVICE_AREA_CREATED)
                    .build();
    }


    public ServiceAreaResponse getServiceArea(Long serviceAreaId, PlatformUsers platformUser) {

        ServiceArea serviceArea=serviceAreaRepository.findById(serviceAreaId)
                .orElseThrow(()->new NotFoundException(SERVICE_AREA+NOT_FOUND));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());

        if(higherRole==RoleType.CITY_HEAD && !Objects.equals(serviceArea.getArea().getCity().getCityHead().getUsername(), platformUser.getUsername())){
            throw new AuthenticationException(UNAUTHORIZED);
        }

        if(higherRole==RoleType.DISTRICT_HEAD && !Objects.equals(serviceArea.getArea().getCity().getDistrict().getDistrictHead().getUsername(), platformUser.getUsername())){
            throw new AuthenticationException(UNAUTHORIZED);
        }
        if(higherRole==RoleType.STATE_HEAD && !Objects.equals(serviceArea.getArea().getCity().getDistrict().getState().getStateHead().getUsername(), platformUser.getUsername())){
            throw new AuthenticationException(UNAUTHORIZED);
        }

        return serviceAreaMapper.serviceAreaResponse(serviceArea);

    }

    public CityServiceAreaResponse getServiceAreaOfCity(Long cityId, PlatformUsers platformUser, int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);

        City city=cityRepository.findById(cityId)
                .orElseThrow(()->new NotFoundException(CITY+NOT_FOUND));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.CITY_HEAD && !Objects.equals(city.getCityHead().getUsername(), platformUser.getUsername())){
            throw new AuthenticationException(UNAUTHORIZED);
        }

        if(higherRole==RoleType.DISTRICT_HEAD && !Objects.equals(city.getDistrict().getDistrictHead().getUsername(), platformUser.getUsername())){
            throw new AuthenticationException(UNAUTHORIZED);
        }
        if(higherRole==RoleType.STATE_HEAD && !Objects.equals(city.getDistrict().getState().getStateHead().getUsername(), platformUser.getUsername())){
            throw new AuthenticationException(UNAUTHORIZED);
        }


        Page<ServiceArea>serviceAreaList=serviceAreaRepository.findByArea_City_Id(cityId,pageable);

        return serviceAreaMapper.cityServiceAreaResponse(serviceAreaList.getContent());
    }

    public DistrictCityServiceAreaResponse getServiceAreaOfDistrict(Long districtId, PlatformUsers platformUser, int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);
        District district=districtRepository.findById(districtId)
                .orElseThrow(()->new NotFoundException(DISTRICT+NOT_FOUND));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());

        if(higherRole==RoleType.DISTRICT_HEAD && !Objects.equals(district.getDistrictHead().getUsername(), platformUser.getUsername())){
            throw new AuthenticationException(UNAUTHORIZED);
        }
        if(higherRole==RoleType.STATE_HEAD && !Objects.equals(district.getState().getStateHead().getUsername(), platformUser.getUsername())){
            throw new AuthenticationException(UNAUTHORIZED);
        }

        Page<ServiceArea>serviceAreas=serviceAreaRepository.findByArea_City_District_Id(districtId,pageable);

        return serviceAreaMapper.districtCityServiceAreaResponse(serviceAreas.getContent());
    }

    public StateDistrictCityServiceAreaResponse getServiceAreaOfState(Long stateId, PlatformUsers platformUser, int pageNo) {
        Pageable pageable= PageRequest.of(pageNo,5);
        State state=stateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(STATE+NOT_FOUND));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.STATE_HEAD && !Objects.equals(state.getStateHead().getUsername(), platformUser.getUsername())){
            throw new AuthenticationException(UNAUTHORIZED);
        }

        Page<ServiceArea>serviceAreas=serviceAreaRepository.findByArea_City_District_State_Id(stateId,pageable);

        return serviceAreaMapper.stateDistrictCityServiceAreaResponse(serviceAreas.getContent());
    }

    public PageResponse<StateDistrictCityServiceAreaResponse> getServiceAreaOfAllState(int pageNo,int size,String name,String sortDirection) {
        Sort sort =  sortDirection.equalsIgnoreCase("asc")
                ?Sort.by(name).ascending()
                : Sort.by(name).descending();

        Pageable pageable= PageRequest.of(pageNo,size);

        Page<ServiceArea>serviceAreas=serviceAreaRepository.findAll(pageable);
        List<StateDistrictCityServiceAreaResponse>stateDistrictCityServiceAreaResponses= serviceAreaMapper.stateDistrictCityServiceAreaResponseList(serviceAreas.getContent());
        return new PageResponse<>(stateDistrictCityServiceAreaResponses,pageNo,size,serviceAreas.getTotalElements(),serviceAreas.getTotalPages(),serviceAreas.isLast());
    }

    public PageResponse<EmployeeServiceAreaResponse> getEmployeeOfServiceArea(String serviceType,Long areaId,int page,int size,String name,String sortDirection) {
        Sort sort =  sortDirection.equalsIgnoreCase("asc")
                ?Sort.by(name).ascending()
                : Sort.by(name).descending();

        Pageable pageable= PageRequest.of(page,size,sort);
        Area area=areaRepository.findById(areaId)
                .orElseThrow(()->new NotFoundException(AREA+NOT_FOUND));


        Page<ServiceArea>serviceAreas=serviceAreaRepository.findByArea_IdAndServiceType(areaId,ServiceType.valueOf(serviceType),pageable);

        List<EmployeeServiceAreaResponse>employeeServiceAreaResponses= serviceAreas.stream()
                .map(serviceAreaMapper::employeeServiceAreaResponse)
                .toList();

        return new PageResponse<>(employeeServiceAreaResponses,page,size,serviceAreas.getTotalElements(),serviceAreas.getTotalPages(),serviceAreas.isLast());
    }
}
