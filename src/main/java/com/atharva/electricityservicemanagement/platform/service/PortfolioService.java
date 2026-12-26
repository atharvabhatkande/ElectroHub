package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthenticationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.platform.dto.request.PortfolioAssignRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.PortfolioUpdateRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.ErrorResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.PortfolioResponse;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Portfolio;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.mappers.PortfolioMapper;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.PortfolioRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.common.constants.ValidationConstants.NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.UNAUTHORIZED;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;
import static com.atharva.electricityservicemanagement.platform.constants.TenantConstants.*;

@Service
@RequiredArgsConstructor
public class PortfolioService {
    private final PortfolioRepository portfolioRepository;
    private final PlatformUserRepository platformUserRepository;
    private final TenantRepository tenantRepository;
    private final PortfolioMapper portfolioMapper;


    @Transactional
    public SingleResponse assignPortfolio(PortfolioAssignRequest portfolioAssignRequest,PlatformUsers assignedBy) {
        PlatformUsers salesPerson=platformUserRepository.findByUsername(portfolioAssignRequest.getSalesPersonEmail())
                .orElseThrow(()->new AuthenticationException(USER_NOT_FOUND));

        Tenant tenant=tenantRepository.findById(portfolioAssignRequest.getTenantId())
                .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));
        Portfolio portfolio=portfolioRepository.findByTenantAndSalesUserId(tenant,salesPerson)
                .orElse(null);
        
        if(!Objects.isNull(portfolio)){
            throw new AlreadyExistException(PORTFOLIO_ALREADY_ASSIGNED);
        }
        
        Portfolio newPortfolio=Portfolio.builder()
                .tenant(tenant)
                .salesUserId(salesPerson)
                .assignedBy(assignedBy)
                .isActive(true)
                .build();

        portfolioRepository.save(newPortfolio);
        
        return SingleResponse.builder()
                .message(PORTFOLIO_ASSIGNED)
                .build();
    }

    public PageResponse<PortfolioResponse> getAllPortfolios(int pageNo, PlatformUsers platformUser,int size,String name,String sortDirection) {


        Sort sort =  sortDirection.equalsIgnoreCase("asc")
                ?Sort.by(name).ascending()
                : Sort.by(name).descending();
        Pageable pageable= PageRequest.of(pageNo,size,sort);
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.SALES){
            Page<Portfolio> portfolios= portfolioRepository.findBySalesUserId(platformUser,pageable);
            List<PortfolioResponse>portfolioResponses=portfolios.getContent().stream()
                    .map(portfolioMapper::portfolioResponse)
                    .toList();

            return new PageResponse<>(portfolioResponses,pageNo,size,portfolios.getTotalElements(),portfolios.getTotalPages(),portfolios.isLast());

        }else{
            Page<Portfolio> portfolios=portfolioRepository.findAll(pageable);
            List<PortfolioResponse>portfolioResponses=portfolios.getContent().stream()
                    .map(portfolioMapper::portfolioResponse)
                    .toList();
            return new PageResponse<>(portfolioResponses,pageNo,size,portfolios.getTotalElements(),portfolios.getTotalPages(),portfolios.isLast());

        }
    }

    public PortfolioResponse getPortfolio(Long portfolioId, PlatformUsers platformUser) {

        Portfolio portfolio=portfolioRepository.findById(portfolioId)
                .orElseThrow(()->new NotFoundException(PORTFOLIO+NOT_FOUND));
        RoleType higherRole=RoleType.getHighestPriorityRole(platformUser.getRoles());
        if(higherRole==RoleType.SALES){
            if(!Objects.equals(portfolio.getSalesUserId().getUsername(),platformUser.getUsername())){
                throw new AuthenticationException(UNAUTHORIZED);
            }
        }
        return portfolioMapper.portfolioResponse(portfolio);
    }
    @Transactional
    public SingleResponse updatePortfolio(Long portfolioId, PortfolioUpdateRequest portfolioUpdateRequest) {
        Portfolio portfolio=portfolioRepository.findById(portfolioId)
                .orElseThrow(()->new NotFoundException(PORTFOLIO+NOT_FOUND));

        if(!Objects.isNull(portfolioUpdateRequest.getTenantId())){
            Tenant tenant=tenantRepository.findById(portfolioUpdateRequest.getTenantId())
                    .orElseThrow(()->new NotFoundException(TENANT+NOT_FOUND));
            portfolio.setTenant(tenant);
        }

        if(!Objects.isNull(portfolioUpdateRequest.getSalesPersonEmail())){
            PlatformUsers salesPerson=platformUserRepository.findByUsername(portfolioUpdateRequest.getSalesPersonEmail())
                    .orElseThrow(()->new NotFoundException(USER_NOT_FOUND));
            portfolio.setSalesUserId(salesPerson);
        }

        if(!Objects.isNull(portfolioUpdateRequest.getTenantId())){
            portfolio.setActive(portfolioUpdateRequest.getIsActive());
        }

            portfolioRepository.save(portfolio);

        return SingleResponse.builder()
                .message(PORTFOLIO_UPDATED)
                .build();
    }
}
