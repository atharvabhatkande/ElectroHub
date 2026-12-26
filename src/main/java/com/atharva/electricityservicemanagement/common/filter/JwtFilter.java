package com.atharva.electricityservicemanagement.common.filter;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.config.TenantSchemaResolver;
import com.atharva.electricityservicemanagement.common.exception.AuthorizationException;
import com.atharva.electricityservicemanagement.common.exception.NotFoundException;
import com.atharva.electricityservicemanagement.common.security.CustomUserDetailsService;
import com.atharva.electricityservicemanagement.common.util.ErrorResponseWriter;
import com.atharva.electricityservicemanagement.common.util.JwtUtil;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.UNAUTHORIZED;

@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {
    private static final String PUBLIC_SCHEMA="public";

    private final JwtUtil jwtUtil;
    private final TenantSchemaResolver tenantSchemaResolver;
    private final CustomUserDetailsService customUserDetailsService;
    private final ErrorResponseWriter errorResponseWriter;

    @Override
    @NullMarked
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        try{
            if(!identifyUserAndTenant(request)){
                errorResponseWriter.write(response,HttpStatus.UNAUTHORIZED,UNAUTHORIZED);
                return;
            }
            filterChain.doFilter(request,response);
        }finally {
            //the server reuses threads, so the next request must not see this tenant
            TenantContext.clear();
        }
    }

    private boolean identifyUserAndTenant(HttpServletRequest request){
        TenantContext.setCurrentSchema(PUBLIC_SCHEMA);
        String authorizationHeader=request.getHeader("Authorization");
        try{
            if(authorizationHeader!=null && authorizationHeader.startsWith("Bearer ")){
                return authenticateWithToken(authorizationHeader.substring(7));
            }
            //before login there is no token, so tenant login and registration send the tenant id in a header
            String tenantId=request.getHeader("X-TENANT-NAME");
            boolean isTenantUrl=request.getRequestURI().startsWith(request.getContextPath()+"/tenant/");
            if(isTenantUrl && tenantId!=null && !tenantId.isBlank()){
                switchToTenant(tenantId);
            }
            return true;
        }catch (JwtException | IllegalArgumentException | UsernameNotFoundException | NotFoundException | AuthorizationException e){
            return false;
        }
    }

    private boolean authenticateWithToken(String token){
        String tenantId=jwtUtil.extractTenantIdFromToken(token);
        if(!Objects.equals(jwtUtil.extractTypeFromToken(token),"access") || tenantId==null){
            return false;
        }
        if(!tenantId.equals(PUBLIC_SCHEMA)){
            switchToTenant(tenantId);
        }

        UserDetails userDetails=customUserDetailsService.loadUserByUsername(jwtUtil.extractUsername(token));
        if(!userDetails.isEnabled()){
            return false;
        }
        UsernamePasswordAuthenticationToken authenticationToken=new UsernamePasswordAuthenticationToken(userDetails,null,userDetails.getAuthorities());
        SecurityContextHolder.getContext().setAuthentication(authenticationToken);
        return true;
    }

    private void switchToTenant(String tenantId){
        TenantContext.setCurrentSchema(tenantSchemaResolver.getTenantSchema(tenantId));
        TenantContext.setCurrentTenant(tenantId);
    }
}
