package com.atharva.electricityservicemanagement.common.security;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.tenant.repository.TenantUserRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Objects;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {
    private final PlatformUserRepository platformUserRepository;
    private final TenantUserRepository tenantUserRepository;
    @Override
    @NullMarked
    public UserDetails loadUserByUsername(String username) {
        if(!Objects.equals(TenantContext.getCurrentSchema(),"public")){
            return tenantUserRepository.findByUsername(username)
                    .orElseThrow(()->new UsernameNotFoundException(USER_NOT_FOUND));
        }
        else{
            return platformUserRepository.findByUsername(username)
                    .orElseThrow(()->new UsernameNotFoundException(USER_NOT_FOUND));
        }

    }
}
