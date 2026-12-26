package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.request.ServiceAreaRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.*;
import com.atharva.electricityservicemanagement.platform.entity.*;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.enums.ServiceType;
import com.atharva.electricityservicemanagement.platform.mappers.ServiceAreaMapper;
import com.atharva.electricityservicemanagement.platform.repository.*;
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
public class ServiceAreaService {
    private final ServiceAreaRepository serviceAreaRepository;
    private final AreaRepository areaRepository;
    private final StaffService staffService;
    private final CityRepository cityRepository;
    private final DistrictRepository districtRepository;
    private final StateRepository stateRepository;

    private final ServiceAreaMapper serviceAreaMapper;


    public SingleResponse addServiceArea(ServiceAreaRequest serviceAreaRequest, PlatformUsers cityHead) {
        Area area=areaRepository.findById(serviceAreaRequest.getAreaId())
                .orElseThrow(()->new NotFoundException(AREA+" "+NOT_FOUND));
        if(!Objects.equals(area.getCity().getCityHead().getUsername(),cityHead.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        //service types and roles have the same names: TECHNICIAN and BILLER
        RoleType requiredRole=RoleType.valueOf(serviceAreaRequest.getServiceType().name());
        PlatformUsers employee=staffService.getActiveUserWithRole(serviceAreaRequest.getEmployeeEmail(),requiredRole);
        ServiceArea serviceArea=serviceAreaRepository.findByArea_IdAndEmployee_Id(serviceAreaRequest.getAreaId(),employee.getId())
                .orElse(null);

        if(!Objects.isNull(serviceArea)){
            throw new AlreadyExistException(SERVICE_AREA+" "+ALREADY_EXIST);
        }
        ServiceArea newServiceArea=ServiceArea.builder()
                .employee(employee)
                .area(area)
                .serviceType(serviceAreaRequest.getServiceType())
                .build();

            serviceAreaRepository.save(newServiceArea);
            return SingleResponse.builder()
                    .message(SERVICE_AREA_CREATED)
                    .id(newServiceArea.getId())
                    .build();
    }


    private void verifyCityAccess(City city,PlatformUsers platformUser){
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.CITY_HEAD && !Objects.equals(city.getCityHead().getUsername(), platformUser.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        if(higherRole==RoleType.DISTRICT_HEAD && !Objects.equals(city.getDistrict().getDistrictHead().getUsername(), platformUser.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        if(higherRole==RoleType.STATE_HEAD && !Objects.equals(city.getDistrict().getState().getStateHead().getUsername(), platformUser.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
    }

    //heads see only the locations they are responsible for, management and sales see all
    private Page<ServiceArea> findVisible(PlatformUsers platformUser,Pageable pageable){
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.CITY_HEAD){
            return serviceAreaRepository.findByArea_City_CityHead_Id(platformUser.getId(),pageable);
        }
        if(higherRole==RoleType.DISTRICT_HEAD){
            return serviceAreaRepository.findByArea_City_District_DistrictHead_Id(platformUser.getId(),pageable);
        }
        if(higherRole==RoleType.STATE_HEAD){
            return serviceAreaRepository.findByArea_City_District_State_StateHead_Id(platformUser.getId(),pageable);
        }
        return serviceAreaRepository.findAll(pageable);
    }

    public ServiceAreaResponse getServiceArea(Long serviceAreaId, PlatformUsers platformUser) {

        ServiceArea serviceArea=serviceAreaRepository.findById(serviceAreaId)
                .orElseThrow(()->new NotFoundException(SERVICE_AREA+" "+NOT_FOUND));
        verifyCityAccess(serviceArea.getArea().getCity(),platformUser);
        return serviceAreaMapper.serviceAreaResponse(serviceArea);

    }

    public CityServiceAreaResponse getServiceAreaOfCity(Long cityId, PlatformUsers platformUser, int pageNo, int size) {
        Pageable pageable=PageRequests.of(pageNo,size);

        City city=cityRepository.findById(cityId)
                .orElseThrow(()->new NotFoundException(CITY+" "+NOT_FOUND));
        verifyCityAccess(city,platformUser);
        Page<ServiceArea>serviceAreaList=serviceAreaRepository.findByArea_City_Id(cityId,pageable);

        return serviceAreaMapper.cityServiceAreaResponse(city,serviceAreaList.getContent());
    }

    public DistrictCityServiceAreaResponse getServiceAreaOfDistrict(Long districtId, PlatformUsers platformUser, int pageNo, int size) {
        Pageable pageable=PageRequests.of(pageNo,size);
        District district=districtRepository.findById(districtId)
                .orElseThrow(()->new NotFoundException(DISTRICT+" "+NOT_FOUND));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());

        if(higherRole==RoleType.DISTRICT_HEAD && !Objects.equals(district.getDistrictHead().getUsername(), platformUser.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        if(higherRole==RoleType.STATE_HEAD && !Objects.equals(district.getState().getStateHead().getUsername(), platformUser.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }

        Page<ServiceArea>serviceAreas=serviceAreaRepository.findByArea_City_District_Id(districtId,pageable);

        return serviceAreaMapper.districtCityServiceAreaResponse(district,serviceAreas.getContent());
    }

    public StateDistrictCityServiceAreaResponse getServiceAreaOfState(Long stateId, PlatformUsers platformUser, int pageNo, int size) {
        Pageable pageable=PageRequests.of(pageNo,size);
        State state=stateRepository.findById(stateId)
                .orElseThrow(()->new NotFoundException(STATE+" "+NOT_FOUND));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.STATE_HEAD && !Objects.equals(state.getStateHead().getUsername(), platformUser.getUsername())){
            throw new AuthorizationException(ACCESS_DENIED);
        }

        Page<ServiceArea>serviceAreas=serviceAreaRepository.findByArea_City_District_State_Id(stateId,pageable);

        return serviceAreaMapper.stateDistrictCityServiceAreaResponse(state,serviceAreas.getContent());
    }

    public PageResponse<StateDistrictCityServiceAreaResponse> getServiceAreaOfAllState(int pageNo,int size,String name,String sortDirection,PlatformUsers platformUser) {
        Pageable pageable=PageRequests.of(pageNo,size,name,sortDirection);

        Page<ServiceArea>serviceAreas=findVisible(platformUser,pageable);
        List<StateDistrictCityServiceAreaResponse>stateDistrictCityServiceAreaResponses= serviceAreaMapper.stateDistrictCityServiceAreaResponseList(serviceAreas.getContent());
        return new PageResponse<>(stateDistrictCityServiceAreaResponses,pageNo,size,serviceAreas.getTotalElements(),serviceAreas.getTotalPages(),serviceAreas.isLast());
    }

    public PageResponse<EmployeeServiceAreaResponse> getEmployeeOfServiceArea(ServiceType serviceType,Long areaId,int page,int size,String name,String sortDirection,PlatformUsers platformUser) {
        Pageable pageable=PageRequests.of(page,size,name,sortDirection);
        Area area=areaRepository.findById(areaId)
                .orElseThrow(()->new NotFoundException(AREA+" "+NOT_FOUND));


        verifyCityAccess(area.getCity(),platformUser);
        Page<ServiceArea>serviceAreas=serviceAreaRepository.findByArea_IdAndServiceType(areaId,serviceType,pageable);

        List<EmployeeServiceAreaResponse>employeeServiceAreaResponses= serviceAreas.stream()
                .map(serviceAreaMapper::employeeServiceAreaResponse)
                .toList();

        return new PageResponse<>(employeeServiceAreaResponses,page,size,serviceAreas.getTotalElements(),serviceAreas.getTotalPages(),serviceAreas.isLast());
    }
}
