package com.atharva.electricityservicemanagement.common.security;

import com.atharva.electricityservicemanagement.common.filter.JwtFilter;
import com.atharva.electricityservicemanagement.common.util.ErrorResponseWriter;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import jakarta.servlet.DispatcherType;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

import static com.atharva.electricityservicemanagement.common.constants.EndPoints.*;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.ACCESS_DENIED;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.UNAUTHORIZED;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {
    private final JwtFilter jwtFilter;
    private final CustomUserDetailsService customUserDetailsService;
    private final ErrorResponseWriter errorResponseWriter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) {
        return http.csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .authorizeHttpRequests(auth -> auth
                        //lets Spring's own error responses through, for example 400 for a missing parameter
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(SWAGGER1,SWAGGER2,SWAGGER3).permitAll()
                        .requestMatchers(AUTH).permitAll()
                        .requestMatchers(AUTH_TENANT).permitAll()

                        //every platform user has at least one of these four roles
                        .requestMatchers(PLATFORM_ME,PROVIDERS).hasAnyRole(RoleType.CRM_AGENT.name(),RoleType.TECHNICIAN.name(),RoleType.BILLER.name(),RoleType.CUSTOMER.name())
                        //management
                        .requestMatchers(HttpMethod.PATCH,STAFF).hasRole(RoleType.MANAGEMENT.name())
                        .requestMatchers(HttpMethod.POST,STATE).hasRole(RoleType.MANAGEMENT.name())
                        .requestMatchers(HttpMethod.PATCH,STATE).hasRole(RoleType.MANAGEMENT.name())
                        .requestMatchers(HttpMethod.GET,STATE_MANAGEMENT).hasRole(RoleType.MANAGEMENT.name())

                        .requestMatchers(HttpMethod.GET,DISTRICT_MANAGEMENT).hasRole(RoleType.MANAGEMENT.name())

                        .requestMatchers(HttpMethod.GET,CITY_MANAGEMENT).hasRole(RoleType.MANAGEMENT.name())
                        .requestMatchers(HttpMethod.GET,AREA_MANAGEMENT).hasRole(RoleType.MANAGEMENT.name())


                        .requestMatchers(HttpMethod.POST,PORTFOLIO).hasRole(RoleType.MANAGEMENT.name())
                        .requestMatchers(HttpMethod.PATCH,PORTFOLIO).hasRole(RoleType.MANAGEMENT.name())
                        .requestMatchers(HttpMethod.GET,SERVICE_AREA_MANAGEMENT).hasRole(RoleType.MANAGEMENT.name())


                        .requestMatchers(TENANT_BILLING).hasRole(RoleType.MANAGEMENT.name())

                        //stateHead
                        .requestMatchers(HttpMethod.GET,STATE).hasRole(RoleType.STATE_HEAD.name())
                        .requestMatchers(HttpMethod.POST,DISTRICT).hasRole(RoleType.STATE_HEAD.name())
                        .requestMatchers(HttpMethod.PATCH,DISTRICT).hasRole(RoleType.STATE_HEAD.name())
                        .requestMatchers(HttpMethod.GET,SERVICE_AREA_STATE_HEAD).hasRole(RoleType.STATE_HEAD.name())


                        .requestMatchers(HttpMethod.GET,CITY_STATE_HEAD).hasRole(RoleType.STATE_HEAD.name())

                        .requestMatchers(HttpMethod.GET,AREA_STATE_HEAD).hasRole(RoleType.STATE_HEAD.name())
                        .requestMatchers(HttpMethod.GET,DISTRICT_STATE_HEAD).hasRole(RoleType.STATE_HEAD.name())



                        //districtHead
                        .requestMatchers(HttpMethod.GET,DISTRICT).hasRole(RoleType.DISTRICT_HEAD.name())
                        .requestMatchers(HttpMethod.POST,CITY).hasRole(RoleType.DISTRICT_HEAD.name())
                        .requestMatchers(HttpMethod.PATCH,CITY).hasRole(RoleType.DISTRICT_HEAD.name())

                        .requestMatchers(HttpMethod.GET,CITY_DISTRICT_HEAD).hasRole(RoleType.DISTRICT_HEAD.name())

                        .requestMatchers(HttpMethod.GET,AREA_DISTRICT_HEAD).hasRole(RoleType.DISTRICT_HEAD.name())
                        .requestMatchers(HttpMethod.GET,SERVICE_AREA_DISTRICT_HEAD).hasRole(RoleType.DISTRICT_HEAD.name())

                        //cityHead
                        .requestMatchers(HttpMethod.GET,STAFF).hasRole(RoleType.CITY_HEAD.name())
                        .requestMatchers(HttpMethod.GET,CITY).hasRole(RoleType.CITY_HEAD.name())
                        .requestMatchers(HttpMethod.POST,AREA).hasRole(RoleType.CITY_HEAD.name())
                        .requestMatchers(HttpMethod.GET,AREA_CITY_HEAD).hasRole(RoleType.CITY_HEAD.name())
                        .requestMatchers(HttpMethod.GET,AREA).hasRole(RoleType.CITY_HEAD.name())
                        .requestMatchers(HttpMethod.GET,CITY).hasRole(RoleType.CITY_HEAD.name())
                        .requestMatchers(HttpMethod.POST,SERVICE_AREA).hasRole(RoleType.CITY_HEAD.name())
                        .requestMatchers(HttpMethod.PATCH,SERVICE_AREA).hasRole(RoleType.CITY_HEAD.name())
                        .requestMatchers(HttpMethod.GET,SERVICE_AREA).hasRole(RoleType.CITY_HEAD.name())
                        .requestMatchers(HttpMethod.GET,SERVICE_AREA_CITY_HEAD).hasRole(RoleType.CITY_HEAD.name())
                        .requestMatchers(HttpMethod.GET,SERVICE_AREA_CITY_HEAD_2).hasRole(RoleType.CITY_HEAD.name())
                        .requestMatchers(CITY_HEAD).hasRole(RoleType.CITY_HEAD.name())



                        //crm_agent
                        .requestMatchers(INVITATION).hasRole(RoleType.CRM_AGENT.name())
                        .requestMatchers(PLATFORM_CRM).hasRole(RoleType.CRM_AGENT.name())

                        //sales
                        .requestMatchers(TENANT).hasRole(RoleType.SALES.name())
                        .requestMatchers(HttpMethod.GET,PORTFOLIO).hasRole(RoleType.SALES.name())

                        //technician
                        .requestMatchers(TECHNICIAN).hasRole(RoleType.TECHNICIAN.name())


                        .requestMatchers(BILLER).hasRole(RoleType.BILLER.name())

                        //customer
                        .requestMatchers(CUSTOMER).hasRole(RoleType.CUSTOMER.name())







                        //tenant
                        .requestMatchers(TENANT_STAFF).hasRole(com.atharva.electricityservicemanagement.tenant.enums.RoleType.OPERATIONAL_HEAD.name())
                        .requestMatchers(INVITATION_TENANT).hasRole(com.atharva.electricityservicemanagement.tenant.enums.RoleType.OPERATIONAL_HEAD.name())

                        .requestMatchers(METER_TYPE,BPO).hasRole(com.atharva.electricityservicemanagement.tenant.enums.RoleType.OPERATIONAL_HEAD.name())


                        .requestMatchers(TENANT_STATE).hasRole(com.atharva.electricityservicemanagement.tenant.enums.RoleType.OPERATIONAL_HEAD.name())
















                        //every tenant user has PERSONNEL, only the operational head may change the setup
                        .requestMatchers(TENANT_ME,COMPLAINT).hasRole(com.atharva.electricityservicemanagement.tenant.enums.RoleType.PERSONNEL.name())
                        .requestMatchers(HttpMethod.GET,TENANT_DISTRICT,TENANT_CITY,TENANT_AREA,METER_CONNECTION,TENANT_CUSTOMER,TENANT_BILL).hasRole(com.atharva.electricityservicemanagement.tenant.enums.RoleType.PERSONNEL.name())
                        .requestMatchers(TENANT_DISTRICT,TENANT_CITY,TENANT_AREA).hasRole(com.atharva.electricityservicemanagement.tenant.enums.RoleType.OPERATIONAL_HEAD.name())

                        //an endpoint without a rule above is closed, so a forgotten rule is never a security hole
                        .anyRequest().denyAll()


                )
                //every request carries its own token, so no server session is needed
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                //401 means "log in first", 403 means "logged in but not allowed"
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) ->
                                errorResponseWriter.write(response,HttpStatus.UNAUTHORIZED,UNAUTHORIZED))
                        .accessDeniedHandler((request, response, accessDeniedException) ->
                                errorResponseWriter.write(response,HttpStatus.FORBIDDEN,ACCESS_DENIED))
                )
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }


    //the browser blocks calls from another address, and the frontend has its own. Only this one address is allowed
    @Bean
    public CorsConfigurationSource corsConfigurationSource(@Value("${app.frontend-url}") String frontendUrl) {
        CorsConfiguration configuration=new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(frontendUrl));
        configuration.setAllowedMethods(List.of("GET","POST","PATCH","PUT"));
        configuration.setAllowedHeaders(List.of("Authorization","Content-Type","X-TENANT-NAME"));
        UrlBasedCorsConfigurationSource source=new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**",configuration);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public UserDetailsService userDetailsService() {
        return customUserDetailsService;
    }

    @Bean
    @Primary
    public AuthenticationManager authenticationManager(UserDetailsService userDetailsService, PasswordEncoder passwordEncoder) {
        DaoAuthenticationProvider authenticationProvider = new DaoAuthenticationProvider(userDetailsService);
        authenticationProvider.setPasswordEncoder(passwordEncoder);

        return new ProviderManager(authenticationProvider);
    }

}