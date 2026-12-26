package com.atharva.electricityservicemanagement.platform.service;

import com.atharva.electricityservicemanagement.common.dto.request.LoginRequest;
import com.atharva.electricityservicemanagement.common.exception.AlreadyExistException;
import com.atharva.electricityservicemanagement.common.exception.AuthenticationException;
import com.atharva.electricityservicemanagement.common.security.LoginAttemptService;
import com.atharva.electricityservicemanagement.common.util.JwtUtil;
import com.atharva.electricityservicemanagement.common.util.TokenHasher;
import com.atharva.electricityservicemanagement.platform.dto.request.RefreshTokenRequest;
import com.atharva.electricityservicemanagement.platform.dto.request.RegisterRequest;
import com.atharva.electricityservicemanagement.platform.dto.response.AccessTokenResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.LoginResponseTokens;
import com.atharva.electricityservicemanagement.platform.dto.response.LogoutResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.RegisterResponse;
import com.atharva.electricityservicemanagement.platform.entity.City;
import com.atharva.electricityservicemanagement.platform.entity.District;
import com.atharva.electricityservicemanagement.platform.entity.Invitation;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.RefreshToken;
import com.atharva.electricityservicemanagement.platform.entity.State;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.repository.InvitationRepository;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.repository.RefreshTokenRepository;
import jakarta.transaction.Transactional;
import jakarta.validation.Valid;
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
public class AuthService {
    private final PlatformUserRepository platformUserRepository;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final LoginAttemptService loginAttemptService;
    private final PasswordEncoder passwordEncoder;
    private final InvitationRepository invitationRepository;
    private final RefreshTokenRepository refreshTokenRepository;

    @Value("${jwt.accessExpiration}")
    private long accessExpiration;

    public LoginResponseTokens loginPlatformUser(LoginRequest request,String clientAddress) {
        loginAttemptService.startAttempt(request.getUsername(),clientAddress);
        try{
            Authentication authentication=authenticationManager
                    .authenticate(new UsernamePasswordAuthenticationToken(request.getUsername(),request.getPassword()));
            PlatformUsers platformUser=(PlatformUsers) authentication.getPrincipal();
            LoginResponseTokens tokens=jwtUtil.generatePlatformTokens(platformUser);
            saveRefreshToken(platformUser.getUsername(),tokens.getRefreshToken());
            loginAttemptService.loginSucceeded(request.getUsername(),clientAddress);
            return tokens;
        }catch (org.springframework.security.core.AuthenticationException e){
            throw new AuthenticationException(BAD_CREDENTIALS);
        }
    }

    //one row per user, so a new login replaces the refresh token of the previous one
    private void saveRefreshToken(String username,String token){
        RefreshToken refreshToken=refreshTokenRepository.findByUsername(username)
                .orElse(new RefreshToken());
        refreshToken.setUsername(username);
        refreshToken.setTokenHash(TokenHasher.hash(token));
        refreshTokenRepository.save(refreshToken);
    }

    @Transactional
    public RegisterResponse registerPlatformUser(@Valid RegisterRequest registerRequest) {
        PlatformUsers platformUser=platformUserRepository.findByUsername(registerRequest.getUsername())
                .orElse(null);
        if(!Objects.isNull(platformUser)){
            throw new AlreadyExistException(USER_EXIST);
        }
        Invitation invitation=invitationRepository.findByEmailAndCode(registerRequest.getUsername(), registerRequest.getCode())
                .orElseThrow(()->new AuthenticationException(VERIFY_CODE));

        //a POC belongs to a tenant and must register there
        if(invitation.getRole()==RoleType.POC){
            throw new AuthenticationException(VERIFY_CODE);
        }
        if(invitation.getExpireAt().isBefore(Instant.now())){
            throw new AuthenticationException(VERIFY_CODE);
        }

        PlatformUsers newUser=PlatformUsers.builder()
                .username(registerRequest.getUsername())
                .fullName(registerRequest.getFullName().trim())
                .password(passwordEncoder.encode(registerRequest.getPassword()))
                .isEnabled(true)
                .roles(getALlRoles(invitation.getRole()))
                .invitedBy(invitation.getInvitedBy()==null ? null : invitation.getInvitedBy().getId())
                .build();
        platformUserRepository.save(newUser);
        linkHeadToLocation(invitation,newUser);
        //an invitation can be used only once
        invitationRepository.delete(invitation);
        return RegisterResponse.builder()
                .message(REGISTRATION_SUCCESS)
                .build();

    }
    //The new head takes over the location from the person who created it. If somebody else was assigned in the
    //meantime, that choice stays. The changes are saved when the transaction of registerPlatformUser ends
    private void linkHeadToLocation(Invitation invitation,PlatformUsers newUser) {
        State state=invitation.getState();
        if(state!=null && isInviter(state.getStateHead(),invitation)){
            state.setStateHead(newUser);
        }
        District district=invitation.getDistrict();
        if(district!=null && isInviter(district.getDistrictHead(),invitation)){
            district.setDistrictHead(newUser);
        }
        City city=invitation.getCity();
        if(city!=null && isInviter(city.getCityHead(),invitation)){
            city.setCityHead(newUser);
        }
    }

    private boolean isInviter(PlatformUsers user,Invitation invitation) {
        return Objects.equals(user.getId(),invitation.getInvitedBy().getId());
    }

    @Transactional
    public LogoutResponse logoutUser(PlatformUsers platformUser) {
        if(Objects.isNull(platformUser)){
            throw new AuthenticationException(SESSION_EXPIRED);
        }
        RefreshToken refreshToken=refreshTokenRepository.findByUsername(platformUser.getUsername())
                .orElseThrow(()->new AuthenticationException(SESSION_EXPIRED));
        refreshToken.setTokenHash(null);
        refreshTokenRepository.save(refreshToken);
        return LogoutResponse
                .builder()
                .message(LOGOUT)
                .build();
    }
    public AccessTokenResponse generateAccessToken(RefreshTokenRequest request) {
        String username=jwtUtil.getUsernameFromRefreshToken(request.getRefreshToken(),"public");
        RefreshToken refreshToken=refreshTokenRepository.findByUsername(username)
                .orElseThrow(()->new AuthenticationException(SESSION_EXPIRED));
        PlatformUsers platformUser=platformUserRepository.findByUsername(username)
                .orElseThrow(()->new AuthenticationException(SESSION_EXPIRED));
        if(!TokenHasher.matches(request.getRefreshToken(),refreshToken.getTokenHash()) || !platformUser.isEnabled()){
            throw new AuthenticationException(SESSION_EXPIRED);
        }
        List<String> roles=platformUser.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();
        String accessToken=jwtUtil.generateTokenInternal(platformUser.getUsername(),roles,accessExpiration,"access","public");
        return AccessTokenResponse
                .builder()
                .accessToken(accessToken)
                .build();
    }

    //a head or manager also gets every role below, the field roles and the customer have only their own
    public static Set<RoleType> getALlRoles(RoleType role){
        if(role.getValue()>RoleType.CITY_HEAD.getValue()){
            return Set.of(role);
        }
        return Arrays.stream(RoleType.values())
                .filter(otherRole->otherRole.getValue()>=role.getValue() && otherRole!=RoleType.POC)
                .collect(Collectors.toSet());
    }
}
