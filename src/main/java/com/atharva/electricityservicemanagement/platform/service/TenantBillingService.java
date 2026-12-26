package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.util.PageRequests;
import com.atharva.electricityservicemanagement.platform.dto.request.GenerateBillRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.TenantBillingStatusUpdateRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.AllTenantBillingResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.TenantBillingResponse;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.entity.TenantBilling;
import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;
import com.atharva.electricityservicemanagement.platform.mappers.TenantBillingMapper;
import com.atharva.electricityservicemanagement.platform.repository.TenantBillingRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.*;


@Service
@RequiredArgsConstructor
public class TenantBillingService {
    private final TenantBillingRepository tenantBillingRepository;
    private final TenantRepository tenantRepository;
    private final TenantBillingMapper tenantBillingMapper;

    @Transactional
    public SingleResponse generateBill(GenerateBillRequest generateBillRequest) {
        Tenant tenant=tenantRepository.findById(generateBillRequest.getTenantId())
                .orElseThrow(()->new NotFoundException(TENANT+" "+NOT_FOUND));
        TenantBilling tenantBilling=TenantBilling.builder()
                .amount(generateBillRequest.getAmount())
                .dueDate(generateBillRequest.getDueDate())
                .billingStatus(BillingStatus.PENDING)
                .billingDate(LocalDateTime.now())
                .tenant(tenant)
                .build();


        tenantBillingRepository.save(tenantBilling);
        return SingleResponse.builder().message(BILL_GENERATED).build();

    }

    public PageResponse<TenantBillingResponse> getALlBillsOfTenant(String tenantId,int pageNo,int size,String name,String sortDirection) {
        Pageable pageable=PageRequests.of(pageNo,size,name,sortDirection);
        if(!tenantRepository.existsById(tenantId)){
            throw new NotFoundException(TENANT+" "+NOT_FOUND);
        }
        Page<TenantBilling> tenantBillings=tenantBillingRepository.findByTenant_Id(tenantId,pageable);
        List<TenantBillingResponse> bills=tenantBillings.getContent().stream()
                .map(tenantBillingMapper::tenantBillingResponse)
                .toList();
        return new PageResponse<>(bills,pageNo,size,tenantBillings.getTotalElements(),tenantBillings.getTotalPages(),tenantBillings.isLast());
    }

    //one entry per tenant with its bills. The page size and the totals count bills, not tenants
    public PageResponse<AllTenantBillingResponse> getALlBillsOfAllTenant(int pageNo,int size,String name,String sortDirection) {
        Pageable pageable=PageRequests.of(pageNo,size,name,sortDirection);
        Page<TenantBilling>tenantBillings=tenantBillingRepository.findAll(pageable);
        Map<String,List<TenantBilling>>billsByTenant=tenantBillings.getContent().stream()
                .collect(Collectors.groupingBy(tenantBilling -> tenantBilling.getTenant().getId(),LinkedHashMap::new,Collectors.toList()));
        List<AllTenantBillingResponse> bills=billsByTenant.values().stream()
                .map(tenantBillingMapper::allTenantBillingResponse)
                .toList();
        return new PageResponse<>(bills,pageNo,size,tenantBillings.getTotalElements(),tenantBillings.getTotalPages(),tenantBillings.isLast());
    }

    public SingleResponse updateBillStatus(Long billingId, TenantBillingStatusUpdateRequest tenantBillingStatusUpdateRequest) {
        TenantBilling tenantBilling=tenantBillingRepository.findById(billingId)
                .orElseThrow(()->new NotFoundException(TENANT_BILL+" "+NOT_FOUND));
       tenantBilling.setBillingStatus(tenantBillingStatusUpdateRequest.getBillingStatus());
       tenantBillingRepository.save(tenantBilling);
       return SingleResponse.builder()
               .message(TENANT_BILL_STATUS_UPDATED)
               .build();
    }
}
