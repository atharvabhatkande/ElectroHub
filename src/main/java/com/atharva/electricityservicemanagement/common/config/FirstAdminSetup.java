package com.atharva.electricityservicemanagement.common.config;

import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.atharva.electricityservicemanagement.platform.repository.PlatformUserRepository;
import com.atharva.electricityservicemanagement.platform.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

//every account needs an invitation from an existing user, so an empty database needs one first user
@Component
@RequiredArgsConstructor
public class FirstAdminSetup implements ApplicationRunner {
    private static final Logger logger = LoggerFactory.getLogger(FirstAdminSetup.class);

    private final PlatformUserRepository platformUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        if(adminEmail.isBlank() || adminPassword.isBlank() || platformUserRepository.count()>0){
            return;
        }
        platformUserRepository.save(PlatformUsers.builder()
                .username(adminEmail)
                .password(passwordEncoder.encode(adminPassword))
                .isEnabled(true)
                .roles(AuthService.getALlRoles(RoleType.SUPER_ADMIN))
                .build());
        logger.info("First administrator created: {}",adminEmail);
    }
}
