package com.atharva.electricityservicemanagement.common.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * The database stores only the hash of a refresh token. Somebody who reads the table cannot log in with it.
 * A password needs the slow BCrypt, because people choose words that can be guessed. A token is long and random, so SHA-256 is enough.
 */
public final class TokenHasher {
    private TokenHasher(){
    }

    public static String hash(String token){
        try{
            byte[] hash=MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        }catch (NoSuchAlgorithmException e){
            throw new IllegalStateException("Every Java version contains SHA-256",e);
        }
    }

    //the stored hash is null after logout
    public static boolean matches(String token,String storedHash){
        return storedHash!=null && storedHash.equals(hash(token));
    }
}
