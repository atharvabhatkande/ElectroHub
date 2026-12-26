package com.atharva.electricityservicemanagement;

import com.atharva.electricityservicemanagement.common.exception.TooManyRequestsException;
import com.atharva.electricityservicemanagement.common.security.LoginAttemptService;
import com.atharva.electricityservicemanagement.platform.entity.Tenant;
import com.atharva.electricityservicemanagement.platform.enums.RoleType;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LoginAttemptTest extends IntegrationTest {
    @Test
    void tooManyWrongPasswordsBlockThePlatformLogin() throws Exception {
        String username=createPlatformUser(RoleType.SALES).getUsername();
        for(int i=0;i<5;i++){
            login(username,"wrong","10.0.0.1").andExpect(status().isUnauthorized());
        }
        login(username,PASSWORD,"10.0.0.1").andExpect(status().isTooManyRequests());
        login(username.toUpperCase(),PASSWORD,"10.0.0.1").andExpect(status().isTooManyRequests());
        //a header that anybody can send does not help, but the real owner at another address can still log in
        send(post("/platform/auth/login").with(request->{
            request.setRemoteAddr("10.0.0.1");
            return request;
        }).header("X-Forwarded-For","10.0.0.9"),null,loginBody(username,PASSWORD)).andExpect(status().isTooManyRequests());
        login(username,PASSWORD,"10.0.0.2").andExpect(status().isOk());
    }

    @Test
    void anUnknownUserGetsTheSameAnswers() throws Exception {
        String known=createPlatformUser(RoleType.SALES).getUsername();
        String unknown=unique("nobody")+"@electrohub.com";
        for(String username:List.of(known,unknown)){
            List<Integer> results=IntStream.range(0,6).mapToObj(i->{
                try{
                    return login(username,"wrong","10.0.0.3").andReturn().getResponse().getStatus();
                }catch (Exception e){
                    throw new IllegalStateException(e);
                }
            }).toList();
            assertEquals(List.of(401,401,401,401,401,429),results);
        }
    }

    @Test
    void aSuccessfulLoginStartsTheCountAgain() throws Exception {
        String username=createPlatformUser(RoleType.SALES).getUsername();
        for(int round=0;round<2;round++){
            for(int i=0;i<4;i++){
                login(username,"wrong","10.0.0.4").andExpect(status().isUnauthorized());
            }
            login(username,PASSWORD,"10.0.0.4").andExpect(status().isOk());
        }
    }

    //the same email can exist in two tenants
    @Test
    void tenantLoginIsLimitedForEachTenant() throws Exception {
        Tenant tenantA=onboardTenant(createPlatformUser(RoleType.SALES));
        Tenant tenantB=onboardTenant(createPlatformUser(RoleType.SALES));
        String username=createTenantUser(tenantA);
        jdbcTemplate.update("INSERT INTO "+tenantB.getSchemaName()+".tenant_users(username,password,is_enabled) VALUES (?,?,true)",username,passwordEncoder.encode(PASSWORD));
        for(int i=0;i<5;i++){
            tenantLogin(tenantA,username,"wrong").andExpect(status().isUnauthorized());
        }
        tenantLogin(tenantA,username,PASSWORD).andExpect(status().isTooManyRequests());
        tenantLogin(tenantB,username,PASSWORD).andExpect(status().isOk());
    }

    @Test
    void theBlockEndsAfterTheConfiguredTime() throws Exception {
        LoginAttemptService service=new LoginAttemptService(2,Duration.ofMillis(300));
        service.startAttempt("a@electrohub.com","1");
        service.startAttempt("a@electrohub.com","1");
        assertThrows(TooManyRequestsException.class,()->service.startAttempt("a@electrohub.com","1"));
        Thread.sleep(400);
        assertDoesNotThrow(()->service.startAttempt("a@electrohub.com","1"));
    }

    //10,000 newer entries push the oldest one out, so the memory use has a limit
    @Test
    void oldEntriesAreRemovedWhenTheMapIsFull() {
        LoginAttemptService service=new LoginAttemptService(1,Duration.ofHours(1));
        service.startAttempt("first@electrohub.com","1");
        assertThrows(TooManyRequestsException.class,()->service.startAttempt("first@electrohub.com","1"));
        for(int i=0;i<10_000;i++){
            service.startAttempt("user"+i+"@electrohub.com","1");
        }
        assertDoesNotThrow(()->service.startAttempt("first@electrohub.com","1"));
        assertThrows(TooManyRequestsException.class,()->service.startAttempt("user9999@electrohub.com","1"));
    }

    private ResultActions login(String username,String password,String address) throws Exception {
        return send(post("/platform/auth/login").with(request->{
            request.setRemoteAddr(address);
            return request;
        }),null,loginBody(username,password));
    }

    private ResultActions tenantLogin(Tenant tenant,String username,String password) throws Exception {
        return send(post("/tenant/auth/login").header("X-TENANT-NAME",tenant.getId()),null,loginBody(username,password));
    }
}
