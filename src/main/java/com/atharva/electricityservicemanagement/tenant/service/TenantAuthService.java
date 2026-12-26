package com.atharva.electricityservicemanagement.tenant.service;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.dto.request.LoginRequest;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthenticationException;
import com.atharva.electricityservicemanagement.common.security.LoginAttemptService;
import com.atharva.electricityservicemanagement.common.util.JwtUtil;
import com.atharva.electricityservicemanagement.common.util.TokenHasher;
import com.atharva.electricityservicemanagement.platform.dto.request.RefreshTokenRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.AccessTokenResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.LoginResponseTokens;
import com.atharva.electricityservicemanagement.platform.dto.response.LogoutResponse;
import com.atharva.electricityservicemanagement.platform.entity.Invitation;
import com.atharva.electricityservicemanagement.platform.entity.TenantRefreshToken;
import com.atharva.electricityservicemanagement.platform.repository.InvitationRepository;
import com.atharva.electricityservicemanagement.platform.repository.TenantRefreshTokenRepository;
import com.atharva.electricityservicemanagement.tenant.dto.request.TenantRegisterRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.TenantRegisterResponse;
import com.atharva.electricityservicemanagement.tenant.entity.TenantInvitation;
import com.atharva.electricityservicemanagement.tenant.entity.TenantUsers;
import com.atharva.electricityservicemanagement.tenant.enums.RoleType;
import com.atharva.electricityservicemanagement.tenant.repository.TenantInvitationRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantUserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.*;

@Service
@RequiredArgsConstructor
public class TenantAuthService {
    private final TenantUserRepository tenantUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final InvitationRepository invitationRepository;
    private final AuthenticationManager authenticationManager;
    private final TenantRefreshTokenRepository tenantRefreshTokenRepository;
    private final JwtUtil jwtUtil;
    private final LoginAttemptService loginAttemptService;
    private final TenantInvitationRepository tenantInvitationRepository;
    @Value("${jwt.accessExpiration}")
    private long accessExpiration;

    @Transactional
    public TenantRegisterResponse registerTenantPoc(TenantRegisterRequest request) {
        verifyTenantSelected();
        TenantUsers tenantUser=tenantUserRepository.findByUsername(request.getUsername())
                .orElse(null);

        if(!Objects.isNull(tenantUser)){
            throw new AlreadyExistException(USER_EXIST);
        }

        Invitation invitation=invitationRepository.findByEmailAndCode(request.getUsername(),request.getCode())
                .orElseThrow(()->new AuthenticationException(VERIFY_CODE));
        if(invitation.getRole()!=com.atharva.electricityservicemanagement.platform.enums.RoleType.POC){
            throw new AuthenticationException(VERIFY_CODE);
        }
        if(invitation.getExpireAt().isBefore(Instant.now())){
            throw new AuthenticationException(VERIFY_CODE);
        }
        if(!Objects.equals(TenantContext.getCurrentTenant(),invitation.getTenantId())){
            throw new AuthenticationException(UNAUTHORIZED);
        }

        TenantUsers user=TenantUsers.builder()
                .username(request.getUsername())
                .fullName(request.getFullName().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .isEnabled(true)
                .roles(getAllRoles(RoleType.POC))
                .build();
        tenantUserRepository.save(user);
        //an invitation can be used only once
        invitationRepository.delete(invitation);

        return TenantRegisterResponse.builder()
                .message(REGISTRATION_SUCCESS)
                .build();
    }

    @Transactional
    public TenantRegisterResponse registerTenantUser(TenantRegisterRequest request) {
        verifyTenantSelected();
        TenantUsers tenantUser=tenantUserRepository.findByUsername(request.getUsername())
                .orElse(null);

        if(!Objects.isNull(tenantUser)){
            throw new AlreadyExistException(USER_EXIST);
        }

        TenantInvitation invitation=tenantInvitationRepository.findByEmailAndCode(request.getUsername(),request.getCode())
                .orElseThrow(()->new AuthenticationException(VERIFY_CODE));
        if(invitation.getExpireAt().isBefore(Instant.now())){
            throw new AuthenticationException(VERIFY_CODE);
        }

        TenantUsers user=TenantUsers.builder()
                .username(request.getUsername())
                .fullName(request.getFullName().trim())
                .password(passwordEncoder.encode(request.getPassword()))
                .isEnabled(true)
                .roles(getAllRoles(invitation.getRole()))
                .build();
        tenantUserRepository.save(user);
        //an invitation can be used only once
        tenantInvitationRepository.delete(invitation);

        return TenantRegisterResponse.builder()
                .message(REGISTRATION_SUCCESS)
                .build();
    }



    public LoginResponseTokens loginTenantUser(LoginRequest request,String clientAddress) {
        verifyTenantSelected();
        loginAttemptService.startAttempt(request.getUsername(),clientAddress);
        try{
            Authentication authentication=authenticationManager
                    .authenticate(new UsernamePasswordAuthenticationToken(request.getUsername(),request.getPassword()));
            TenantUsers tenantUser=(TenantUsers) authentication.getPrincipal();
            LoginResponseTokens tokens=jwtUtil.generateTenantTokens(tenantUser,TenantContext.getCurrentTenant());
            saveRefreshToken(tenantUser.getUsername(),tokens.getRefreshToken());
            loginAttemptService.loginSucceeded(request.getUsername(),clientAddress);
            return tokens;
        }catch (org.springframework.security.core.AuthenticationException e){
            throw new AuthenticationException(BAD_CREDENTIALS);
        }
    }

    //one row per user, so a new login replaces the refresh token of the previous one
    private void saveRefreshToken(String username,String token){
        TenantRefreshToken refreshToken=tenantRefreshTokenRepository.findByUsername(username)
                .orElse(new TenantRefreshToken());
        refreshToken.setUsername(username);
        refreshToken.setTokenHash(TokenHasher.hash(token));
        tenantRefreshTokenRepository.save(refreshToken);
    }

    //JwtFilter sets the tenant from the X-TENANT-NAME header. Without it we would search the public schema
    private void verifyTenantSelected(){
        if(Objects.isNull(TenantContext.getCurrentTenant())){
            throw new AuthenticationException(TENANT_HEADER_REQUIRED);
        }
    }

    @Transactional
    public LogoutResponse logoutUser(TenantUsers tenantUser) {
        if(Objects.isNull(tenantUser)){
            throw new AuthenticationException(SESSION_EXPIRED);
        }
        TenantRefreshToken refreshToken=tenantRefreshTokenRepository.findByUsername(tenantUser.getUsername())
                .orElseThrow(()->new AuthenticationException(SESSION_EXPIRED));
        refreshToken.setTokenHash(null);
        tenantRefreshTokenRepository.save(refreshToken);
        return LogoutResponse
                .builder()
                .message(LOGOUT)
                .build();
    }

    public AccessTokenResponse generateAccessToken(RefreshTokenRequest request) {
        verifyTenantSelected();
        String tenantId=TenantContext.getCurrentTenant();
        String username=jwtUtil.getUsernameFromRefreshToken(request.getRefreshToken(),tenantId);
        TenantRefreshToken refreshToken=tenantRefreshTokenRepository.findByUsername(username)
                .orElseThrow(()->new AuthenticationException(SESSION_EXPIRED));
        TenantUsers tenantUser=tenantUserRepository.findByUsername(username)
                .orElseThrow(()->new AuthenticationException(SESSION_EXPIRED));
        if(!TokenHasher.matches(request.getRefreshToken(),refreshToken.getTokenHash()) || !tenantUser.isEnabled()){
            throw new AuthenticationException(SESSION_EXPIRED);
        }
        List<String> roles=tenantUser.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        String accessToken=jwtUtil.generateTokenInternal(tenantUser.getUsername(),roles,accessExpiration,"access",tenantId);
        return AccessTokenResponse
                .builder()
                .accessToken(accessToken)
                .build();
    }

    //a senior role also contains all junior roles
    public static Set<RoleType> getAllRoles(RoleType role){
        return Arrays.stream(RoleType.values())
                .filter(otherRole->otherRole.getValue()>=role.getValue())
                .collect(Collectors.toSet());
    }
}
