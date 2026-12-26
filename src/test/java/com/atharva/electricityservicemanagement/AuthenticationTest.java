package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.common.util.JwtUtil;
import com.atharva.electricityservicemanagement.common.util.TokenHasher;
import com.atharva.electricityservicemanagement.platform.entity.PlatformUsers;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import com.fasterxml.jackson.databind.JsonNode;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AuthenticationTest extends IntegrationTest {
    @Autowired
    private JwtUtil jwtUtil;

    @Test
    void loginWithCorrectPasswordGivesAWorkingToken() throws Exception {
        String token=loginPlatform(createPlatformUser(RoleType.MANAGEMENT));

        getAs(token,"/platform/tenant/page/0").andExpect(status().is2xxSuccessful());
    }

    @Test
    void loginWithWrongPasswordOrUnknownUserIsRejected() throws Exception {
        PlatformUsers user=createPlatformUser(RoleType.SALES);

        postAs(null,"/platform/auth/login",loginBody(user.getUsername(),"wrong-password")).andExpect(status().isUnauthorized());
        postAs(null,"/platform/auth/login",loginBody("nobody@electrohub.com",PASSWORD)).andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithoutTokenOrWithABadTokenIsRejected() throws Exception {
        getAs(null,"/platform/tenant/page/0").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorResponseList[0].message").exists());
        getAs("not-a-token","/platform/tenant/page/0").andExpect(status().isUnauthorized());
        getAs("","/platform/tenant/page/0").andExpect(status().isUnauthorized());
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        PlatformUsers user=createPlatformUser(RoleType.MANAGEMENT);
        String expiredToken=jwtUtil.generateTokenInternal(user.getUsername(),List.of("ROLE_MANAGEMENT"),-1000,"access","public");

        getAs(expiredToken,"/platform/tenant/page/0").andExpect(status().isUnauthorized());
    }

    @Test
    void disabledUserCannotUseAnOldTokenOrLogIn() throws Exception {
        PlatformUsers user=createPlatformUser(RoleType.MANAGEMENT);
        String token=loginPlatform(user);
        jdbcTemplate.update("UPDATE platform_users SET is_enabled=false WHERE id=?",user.getId());

        getAs(token,"/platform/tenant/page/0").andExpect(status().isUnauthorized());
        postAs(null,"/platform/auth/login",loginBody(user.getUsername(),PASSWORD)).andExpect(status().isUnauthorized());
    }

    @Test
    void refreshTokenGivesANewAccessTokenButIsNotAnAccessToken() throws Exception {
        PlatformUsers user=createPlatformUser(RoleType.MANAGEMENT);
        JsonNode tokens=readTokens(postAs(null,"/platform/auth/login",loginBody(user.getUsername(),PASSWORD)));
        String refreshToken=tokens.get("refreshToken").asText();

        String newAccessToken=readTokens(postAs(null,"/platform/auth/refresh",refreshBody(refreshToken)).andExpect(status().isOk()))
                .get("accessToken").asText();

        getAs(newAccessToken,"/platform/tenant/page/0").andExpect(status().is2xxSuccessful());
        getAs(refreshToken,"/platform/tenant/page/0").andExpect(status().isUnauthorized());
        postAs(null,"/platform/auth/refresh",refreshBody(newAccessToken)).andExpect(status().isUnauthorized());
        postAs(null,"/platform/auth/refresh","{}").andExpect(status().isBadRequest());
    }

    @Test
    void refreshTokenStopsWorkingAfterLogout() throws Exception {
        PlatformUsers user=createPlatformUser(RoleType.MANAGEMENT);
        JsonNode tokens=readTokens(postAs(null,"/platform/auth/login",loginBody(user.getUsername(),PASSWORD)));

        postAs(tokens.get("accessToken").asText(),"/platform/auth/logout",null).andExpect(status().is2xxSuccessful());

        postAs(null,"/platform/auth/refresh",refreshBody(tokens.get("refreshToken").asText())).andExpect(status().isUnauthorized());
        postAs(null,"/platform/auth/logout",null).andExpect(status().isUnauthorized());
    }

    @Test
    void tenantLoginNeedsTheTenantHeaderAndItsRefreshTokenWorksOnlyForThatTenant() throws Exception {
        PlatformUsers sales=createPlatformUser(RoleType.SALES);
        Tenant tenantA=onboardTenant(sales);
        Tenant tenantB=onboardTenant(sales);
        String username=createTenantUser(tenantA);

        postAs(null,"/tenant/auth/login",loginBody(username,PASSWORD)).andExpect(status().isUnauthorized());
        JsonNode tokens=readTokens(send(post("/tenant/auth/login").header("X-TENANT-NAME",tenantA.getId()),null,loginBody(username,PASSWORD))
                .andExpect(status().isOk()));
        String body=refreshBody(tokens.get("refreshToken").asText());

        send(post("/tenant/auth/refresh").header("X-TENANT-NAME",tenantA.getId()),null,body).andExpect(status().isOk());
        send(post("/tenant/auth/refresh").header("X-TENANT-NAME",tenantB.getId()),null,body).andExpect(status().isUnauthorized());
        postAs(null,"/platform/auth/refresh",body).andExpect(status().isUnauthorized());
    }

    @Test
    void onlyTheHashOfARefreshTokenIsStored() throws Exception {
        PlatformUsers user=createPlatformUser(RoleType.SALES);
        String refreshToken=readTokens(postAs(null,"/platform/auth/login",loginBody(user.getUsername(),PASSWORD))).get("refreshToken").asText();
        String stored=jdbcTemplate.queryForObject("SELECT token_hash FROM refresh_token WHERE username=?",String.class,user.getUsername());
        assertEquals(TokenHasher.hash(refreshToken),stored);
        assertEquals(64,stored.length());
        //the stolen hash is useless
        postAs(null,"/platform/auth/refresh",refreshBody(stored)).andExpect(status().isUnauthorized());

        Tenant tenant=onboardTenant(user);
        String username=createTenantUser(tenant);
        String tenantToken=readTokens(send(post("/tenant/auth/login").header("X-TENANT-NAME",tenant.getId()),null,loginBody(username,PASSWORD))).get("refreshToken").asText();
        assertEquals(TokenHasher.hash(tenantToken),jdbcTemplate.queryForObject("SELECT token_hash FROM "+tenant.getSchemaName()+".tenant_refresh_token",String.class));
    }

    //logout and login within one second: the token of the first login must stay invalid
    @Test
    void aRevokedRefreshTokenNeverWorksAgain() throws Exception {
        PlatformUsers user=createPlatformUser(RoleType.SALES);
        JsonNode first=readTokens(postAs(null,"/platform/auth/login",loginBody(user.getUsername(),PASSWORD)));
        postAs(first.get("accessToken").asText(),"/platform/auth/logout",null).andExpect(status().isOk());
        JsonNode second=readTokens(postAs(null,"/platform/auth/login",loginBody(user.getUsername(),PASSWORD)));
        postAs(null,"/platform/auth/refresh",refreshBody(first.get("refreshToken").asText())).andExpect(status().isUnauthorized());
        postAs(null,"/platform/auth/refresh",refreshBody(second.get("refreshToken").asText())).andExpect(status().isOk());

        jdbcTemplate.update("UPDATE platform_users SET is_enabled=false WHERE id=?",user.getId());
        postAs(null,"/platform/auth/refresh",refreshBody(second.get("refreshToken").asText())).andExpect(status().isUnauthorized());
    }

    @Test
    void theMigrationRemovesOldPlainTextTokens() {
        jdbcTemplate.execute("CREATE DATABASE plain_tokens");
        DataSource database=POSTGRES.getDatabase("postgres","plain_tokens");
        FluentConfiguration flyway=Flyway.configure().dataSource(database).locations("classpath:db/migration/platform");
        JdbcTemplate oldJdbc=new JdbcTemplate(database);
        flyway.target("10").load().migrate();
        oldJdbc.update("INSERT INTO refresh_token(username,token) VALUES ('a@electrohub.com','readable')");
        flyway.target("latest").load().migrate();
        assertEquals(0,oldJdbc.queryForObject("SELECT count(*) FROM refresh_token",Integer.class));
        assertEquals(0,oldJdbc.queryForObject("SELECT count(*) FROM information_schema.columns WHERE table_name='refresh_token' AND column_name='token'",Integer.class));
    }

    @Test
    void onlyTheFrontendMayCallTheApiFromAnotherAddress() throws Exception {
        mockMvc.perform(options("/platform/auth/login").header("Origin","http://localhost:5173").header("Access-Control-Request-Method","POST"))
                .andExpect(status().isOk()).andExpect(header().string("Access-Control-Allow-Origin","http://localhost:5173"));
        mockMvc.perform(options("/platform/auth/login").header("Origin","http://evil.example").header("Access-Control-Request-Method","POST"))
                .andExpect(status().isForbidden());
    }

    @Test
    void errorResponsesUseTheRightStatusAndDoNotShowInternalDetails() throws Exception {
        String token=loginPlatform(createPlatformUser(RoleType.MANAGEMENT));

        getAs(token,"/platform/state?name=noSuchField").andExpect(status().isBadRequest());
        getAs(token,"/platform/state/not-a-number").andExpect(status().isBadRequest());
        postAs(token,"/platform/tenant/onboard","{broken").andExpect(status().isBadRequest());
        postAs(token,"/platform/tenant/onboard","{}").andExpect(status().isBadRequest());
        getAs(token,"/platform/tenant/unknown-id").andExpect(status().isNotFound());
        getAs(token,"/platform/crm/customer").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errorResponseList[0].field").value("tenantId"));
    }

    private String refreshBody(String token){
        return """
                {"refreshToken":"%s"}""".formatted(token);
    }
}
