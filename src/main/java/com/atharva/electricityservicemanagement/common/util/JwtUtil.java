package com.atharva.electricityservicemanagement.common.util;


import com.atharva.electricityservicemanagement.common.exception.AuthenticationException;
import com.atharva.electricityservicemanagement.platform.dto.response.LoginResponseTokens;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.tenant.entity.TenantUsers;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.SESSION_EXPIRED;
import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.USER_NOT_FOUND;

@Component
public class JwtUtil {


    private final long refreshExpiration;
    private final long accessExpiration;
    private final SecretKey key;


    public JwtUtil(@Value("${jwt.accessExpiration}")long accessExpiration, @Value("${jwt.refreshExpiration}")long refreshExpiration, @Value("${jwt.secret}") String secret){
        key= Keys.hmacShaKeyFor(secret.getBytes());
        this.accessExpiration=accessExpiration;
        this.refreshExpiration=refreshExpiration;
    }

    public LoginResponseTokens generatePlatformTokens(PlatformUsers platformUser) {
        if(platformUser==null){
            throw new AuthenticationException(USER_NOT_FOUND);
        }
        List<String> roles=platformUser.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority).toList();


        String accessToken=generateTokenInternal(platformUser.getUsername(),roles,accessExpiration,"access","public");
        String refreshToken=generateTokenInternal(platformUser.getUsername(),roles,refreshExpiration,"refresh","public");
        return  new LoginResponseTokens(accessToken,refreshToken);
    }

    public LoginResponseTokens generateTenantTokens(TenantUsers tenantUser,String tenantId) {
        if(tenantUser==null){
            throw new AuthenticationException(USER_NOT_FOUND);
        }
        List<String> roles=tenantUser.getAuthorities()
                .stream()
                .map(GrantedAuthority::getAuthority).toList();

        String accessToken=generateTokenInternal(tenantUser.getUsername(),roles,accessExpiration,"access",tenantId);
        String refreshToken=generateTokenInternal(tenantUser.getUsername(),roles,refreshExpiration,"refresh",tenantId);
        return  new LoginResponseTokens(accessToken,refreshToken);
    }

    public String generateTokenInternal(String username, List<String> roles,long expirationTime,String type,String tenantId){
        return Jwts.builder()
                .setSubject(username)
                //makes every token unique, also when a user logs in twice in the same second
                .setId(UUID.randomUUID().toString())
                .setIssuer("ElectricityServiceManagement")
                .setIssuedAt(new Date())
                .claim("roles",roles)
                .claim("type",type)
                .claim("tenant_id",tenantId)
                .setExpiration(new Date(System.currentTimeMillis()+expirationTime))
                .signWith(key, SignatureAlgorithm.HS256)
                .compact();

    }

    public String extractTypeFromToken(String token){
        return extractClaims(token).get("type",String.class);
    }

    public String extractTenantIdFromToken(String token){
        return extractClaims(token).get("tenant_id",String.class);
    }


    public Claims extractClaims(String token){
        return Jwts.parserBuilder()
                .setSigningKey(key)
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    public String extractUsername(String token){
        return extractClaims(token).getSubject();
    }

    //returns the username only if this is a valid refresh token that belongs to the given tenant
    public String getUsernameFromRefreshToken(String token,String tenantId){
        try{
            if(!Objects.equals(extractTypeFromToken(token),"refresh") || !Objects.equals(extractTenantIdFromToken(token),tenantId)){
                throw new AuthenticationException(SESSION_EXPIRED);
            }
            return extractUsername(token);
        }catch (JwtException e){
            throw new AuthenticationException(SESSION_EXPIRED);
        }
    }
}
