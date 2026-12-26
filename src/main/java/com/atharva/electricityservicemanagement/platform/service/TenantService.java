package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.dto.request.InvitationRequest;
import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.ForbiddenException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.request.TenantOnBoardRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.TenantUpdateRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.ProviderResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.TenantResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.UpdateResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.mappers.TenantMapper;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.ACCESS_DENIED;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.*;


@Service
@RequiredArgsConstructor
public class TenantService {
    private final TenantRepository tenantRepository;
    private final InvitationService invitationService;
    private final JdbcTemplate jdbcTemplate;
    private final TenantMigrationService tenantMigrationService;
    private final TenantMapper tenantMapper;

    public SingleResponse onBoardTenant(@Valid TenantOnBoardRequest tenantRequest, PlatformUsers platformUser) {
        String providerName=tenantRequest.getProviderName().trim();
        String schemaName=createSchemaName(providerName);
        if (tenantRepository.existsByProviderNameIgnoreCase(providerName) || tenantRepository.existsBySchemaName(schemaName)) {
            throw new AlreadyExistException(TENANT + ALREADY_EXISTS);
        }

        createSchema(schemaName);

        //creating a schema is not part of a JPA transaction, so on any failure we undo the steps ourselves
        Tenant tenant=null;
        try{
            tenantMigrationService.migrateSchema(schemaName);
            tenant=tenantRepository.save(Tenant.builder()
                    .providerName(providerName)
                    .schemaName(schemaName)
                    .isActive(true)
                    .onboardedBy(platformUser)
                    .build());
            invitationService.sendInvitation(InvitationRequest.builder()
                    .email(tenantRequest.getTenantPocEmail())
                    .tenantId(tenant.getId())
                    .role(RoleType.POC)
                    .build(), platformUser);
        }catch (RuntimeException e){
            if(tenant!=null){
                tenantRepository.delete(tenant);
            }
            jdbcTemplate.execute("DROP SCHEMA IF EXISTS "+schemaName+" CASCADE");
            throw e;
        }
        return SingleResponse.builder()
                .message(TENANT_ONBOARDED)
                .build();
    }

    //"Tata Power" becomes "tenant_tata_power". The stored value never changes, even if the provider is renamed
    private String createSchemaName(String providerName){
        String schemaName="tenant_"+providerName.toLowerCase(Locale.ROOT).replaceAll(" +","_");
        if(!TenantSchemaResolver.isValidSchemaName(schemaName)){
            throw new ForbiddenException(TENANT_SCHEMA_INVALID);
        }
        return schemaName;
    }

    private void createSchema(String schemaName){
        Integer count=jdbcTemplate.queryForObject("SELECT count(*) FROM information_schema.schemata WHERE schema_name = ?",Integer.class,schemaName);
        if(count!=null && count>0){
            throw new AlreadyExistException(TENANT + ALREADY_EXISTS);
        }
        jdbcTemplate.execute("CREATE SCHEMA "+schemaName);
    }

    public PageResponse<TenantResponse> getAllTenants(PlatformUsers platformUser,int pageNo,int size,String name,String sortDirection) {
        Pageable pageable=PageRequests.of(pageNo,size,name,sortDirection);
        Page<Tenant> tenants=isSalesUser(platformUser)
                ? tenantRepository.findTenantsOfSalesUser(platformUser.getId(),pageable)
                : tenantRepository.findAll(pageable);
        List<TenantResponse> tenantResponses=tenants.getContent().stream()
                .map(tenantMapper::getALlToDto)
                .toList();
        return new PageResponse<>(tenantResponses,pageNo,size,tenants.getTotalElements(),tenants.getTotalPages(),tenants.isLast());
    }

    public TenantResponse getTenant(String tenantId, PlatformUsers platformUser) {
        return tenantMapper.getALlToDto(findManagedTenant(tenantId,platformUser));
    }

    //only id and name, for users who must choose a provider but may not manage it
    public PageResponse<ProviderResponse> getProviders(PlatformUsers platformUser,int page,int size) {
        Pageable pageable=PageRequests.of(page,size);
        boolean isCustomer=RoleType.getHighestPriorityRole(platformUser.getRoles())==RoleType.CUSTOMER;
        Page<Tenant> tenants=isCustomer
                ? tenantRepository.findTenantsOfCustomer(platformUser.getId(),pageable)
                : tenantRepository.findActiveTenants(pageable);
        List<ProviderResponse> providers=tenants.getContent().stream()
                .map(tenant->new ProviderResponse(tenant.getId(),tenant.getProviderName()))
                .toList();
        return new PageResponse<>(providers,page,size,tenants.getTotalElements(),tenants.getTotalPages(),tenants.isLast());
    }

    //management can work with every tenant, sales only with their own
    private Tenant findManagedTenant(String tenantId,PlatformUsers platformUser){
        Tenant tenant = tenantRepository.findById(tenantId)
                .orElseThrow(() -> new NotFoundException(TENANT + " " + NOT_FOUND));
        if(isSalesUser(platformUser) && !tenantRepository.isTenantOfSalesUser(tenantId,platformUser.getId())){
            throw new AuthorizationException(ACCESS_DENIED);
        }
        return tenant;
    }

    private boolean isSalesUser(PlatformUsers platformUser){
        return RoleType.getHighestPriorityRole(platformUser.getRoles())==RoleType.SALES;
    }

    public UpdateResponse updateTenantData(String tenantId,TenantUpdateRequest tenantUpdateRequest,PlatformUsers platformUser) {
        Tenant tenant = findManagedTenant(tenantId,platformUser);
        if(!Objects.isNull(tenantUpdateRequest.getProviderName())){
            String providerName=tenantUpdateRequest.getProviderName().trim();
            if(!providerName.equalsIgnoreCase(tenant.getProviderName()) && tenantRepository.existsByProviderNameIgnoreCase(providerName)){
                throw new AlreadyExistException(TENANT + ALREADY_EXISTS);
            }
            tenant.setProviderName(providerName);
        }
        if(!Objects.isNull(tenantUpdateRequest.getIsActive())){
            tenant.setActive(tenantUpdateRequest.getIsActive());
        }


        tenantRepository.save(tenant);
        return UpdateResponse.builder()
                .message(TENANT_UPDATED)
                .build();
    }
}
