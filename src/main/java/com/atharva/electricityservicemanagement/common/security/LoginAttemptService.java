package com.atharva.electricityservicemanagement.common.security;

import com.atharva.electricityservicemanagement.common.config.TenantContext;
import com.atharva.electricityservicemanagement.common.exception.TooManyRequestsException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static com.atharva.electricityservicemanagement.platform.constants.AuthConstants.TOO_MANY_ATTEMPTS;

/**
 * Slows down password guessing. After too many wrong passwords, the same user name is blocked for this client address for a while.
 * The numbers are kept in memory: they are lost at a restart and are not shared between several running applications.
 */
@Service
public class LoginAttemptService {
    private static final int MAX_ENTRIES=10_000;

    private record Attempts(int count,Instant expiresAt){
    }

    private final int maxAttempts;
    private final Duration lockDuration;
    //when the map is full, the oldest entry is removed, so it can never use up the memory
    private final Map<String,Attempts> attemptsByLogin=new LinkedHashMap<>(){
        @Override
        protected boolean removeEldestEntry(Map.Entry<String,Attempts> eldest) {
            return size()>MAX_ENTRIES;
        }
    };

    public LoginAttemptService(@Value("${app.login.max-attempts}") int maxAttempts,@Value("${app.login.lock-duration}") Duration lockDuration) {
        this.maxAttempts=maxAttempts;
        this.lockDuration=lockDuration;
    }

    //Every attempt counts before the password is checked, so many requests at the same moment cannot pass the limit.
    //Known and unknown user names are treated the same, so the answer does not show whether an account exists
    public synchronized void startAttempt(String username,String clientAddress) {
        String key=createKey(username,clientAddress);
        Attempts previous=attemptsByLogin.get(key);
        Instant now=Instant.now();
        int count=previous==null || previous.expiresAt().isBefore(now) ? 0 : previous.count();
        if(count>=maxAttempts){
            throw new TooManyRequestsException(TOO_MANY_ATTEMPTS);
        }
        //remove first, so the entry moves to the end of the map
        attemptsByLogin.remove(key);
        attemptsByLogin.put(key,new Attempts(count+1,now.plus(lockDuration)));
    }

    public synchronized void loginSucceeded(String username,String clientAddress) {
        attemptsByLogin.remove(createKey(username,clientAddress));
    }

    //the same email can exist in several tenants, so the schema is part of the key
    private String createKey(String username,String clientAddress) {
        return TenantContext.getCurrentSchema()+"|"+username.toLowerCase(Locale.ROOT)+"|"+clientAddress;
    }
}
