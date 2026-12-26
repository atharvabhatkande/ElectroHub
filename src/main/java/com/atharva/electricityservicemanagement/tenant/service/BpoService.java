package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.BadRequestException;
import com.atharva.electricityservicemanagement.common.exception.ForbiddenException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.tenant.dto.request.BpoRequest;
import com.atharva.electricityservicemanagement.tenant.dto.request.BpoUpdateRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.BpoResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.BpoStaffResponse;
import com.atharva.electricityservicemanagement.tenant.entity.BPO;
import com.atharva.electricityservicemanagement.tenant.entity.BpoArea;
import com.atharva.electricityservicemanagement.tenant.entity.TenantArea;
import com.atharva.electricityservicemanagement.tenant.entity.TenantState;
import com.atharva.electricityservicemanagement.tenant.entity.TenantUsers;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import com.atharva.electricityservicemanagement.tenant.mappers.BpoMapper;
import com.atharva.electricityservicemanagement.tenant.repository.BpoAreaRepository;
import com.atharva.electricityservicemanagement.tenant.repository.BpoRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantAreaRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantStateRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.atharva.electricityservicemanagement.tenant.constants.TenantConstants.*;

//A provider has one call centre (BPO) per state. Each staff member handles the complaints of the areas assigned here, see ComplaintService
@Service
@RequiredArgsConstructor
public class BpoService {
    private final BpoRepository bpoRepository;
    private final BpoAreaRepository bpoAreaRepository;
    private final TenantStateRepository tenantStateRepository;
    private final TenantAreaRepository tenantAreaRepository;
    private final TenantUserRepository tenantUserRepository;
    private final BpoMapper bpoMapper;

    public SingleResponse addBpo(BpoRequest bpoRequest) {
        TenantState state=tenantStateRepository.findById(bpoRequest.getStateId())
                .orElseThrow(()->new NotFoundException(TENANT_STATE+NOT_FOUND));
        if(bpoRepository.existsByTenantState_Id(state.getId())){
            throw new AlreadyExistException(BPO_EXISTS);
        }
        BPO bpo=bpoRepository.save(BPO.builder()
                .name(bpoRequest.getBpoName().trim())
                .tenantState(state)
                .isActive(true)
                .build());
        return SingleResponse.builder().message(BPO_CREATED).id(bpo.getId()).build();
    }

    public PageResponse<BpoResponse> getBpos(int page,int size) {
        Page<BPO> bpos=bpoRepository.findAll(PageRequests.of(page,size));
        List<BpoResponse> responses=bpos.getContent().stream().map(bpoMapper::bpoResponse).toList();
        return new PageResponse<>(responses,page,size,bpos.getTotalElements(),bpos.getTotalPages(),bpos.isLast());
    }

    //the staff of an inactive call centre see no complaints until it is active again
    @Transactional
    public BpoResponse updateBpo(Long bpoId,BpoUpdateRequest bpoUpdateRequest) {
        BPO bpo=findBpo(bpoId);
        if(bpoUpdateRequest.getBpoName()!=null){
            bpo.setName(bpoUpdateRequest.getBpoName().trim());
        }
        if(bpoUpdateRequest.getActive()!=null){
            bpo.setActive(bpoUpdateRequest.getActive());
        }
        return bpoMapper.bpoResponse(bpo);
    }

    public List<BpoStaffResponse> getStaff(Long bpoId) {
        findBpo(bpoId);
        Map<Long,List<BpoArea>> areasByStaff=new LinkedHashMap<>();
        for(BpoArea bpoArea:bpoAreaRepository.findByBpo_IdOrderByStaff_IdAscIdAsc(bpoId)){
            areasByStaff.computeIfAbsent(bpoArea.getStaff().getId(),staffId->new ArrayList<>()).add(bpoArea);
        }
        return areasByStaff.values().stream().map(bpoMapper::bpoStaffResponse).toList();
    }

    //replaces all areas of this person in this call centre
    @Transactional
    public SingleResponse assignAreas(Long bpoId,Long staffId,Set<Long> areaIds) {
        BPO bpo=findBpo(bpoId);
        TenantUsers staff=tenantUserRepository.findById(staffId)
                .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
        if(!RoleType.isCallCentreRole(RoleType.getHighestPriorityRoleTenant(staff.getRoles()))){
            throw new ForbiddenException(BPO_STAFF_ROLE);
        }
        List<TenantArea> areas=tenantAreaRepository.findAllById(areaIds);
        if(areas.size()!=areaIds.size()){
            throw new NotFoundException(TENANT_AREA+NOT_FOUND);
        }
        boolean isOtherState=areas.stream()
                .anyMatch(area->!Objects.equals(area.getCity().getDistrict().getState().getId(),bpo.getTenantState().getId()));
        if(isOtherState){
            throw new BadRequestException(BPO_AREA_OTHER_STATE);
        }
        bpoAreaRepository.deleteAreasOfStaff(bpoId,staffId);
        areas.forEach(area->bpoAreaRepository.save(BpoArea.builder().bpo(bpo).staff(staff).tenantArea(area).build()));
        return SingleResponse.builder().message(BPO_STAFF_ASSIGNED).build();
    }

    private BPO findBpo(Long bpoId) {
        return bpoRepository.findById(bpoId)
                .orElseThrow(()->new NotFoundException(BPO_NAME+NOT_FOUND));
    }
}
