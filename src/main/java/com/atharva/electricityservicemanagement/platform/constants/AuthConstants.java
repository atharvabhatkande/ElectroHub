package com.atharva.electricityservicemanagement.platform.constants;

public final class AuthConstants {
    private AuthConstants(){

    }

    public static final String USER_NOT_FOUND="User not found";
    public static final String USER_EXIST="User Already Exist";
    public static final String UNAUTHORIZED="Unauthorized";
    public static final String VERIFY_CODE="Please Verify your email";
    public static final String REGISTRATION_SUCCESS="Registration Successful";
    public static final String SESSION_EXPIRED="Session Expired ! Please Login Again";
    public static final String LOGOUT="Logged Out Successfully";


    public static final String BAD_CREDENTIALS="Bad Credentials";
    public static final String TOO_MANY_ATTEMPTS="Too many login attempts. Please try again later";



    public static final String ACCESS_DENIED="Access Denied";
    public static final String TENANT_HEADER_REQUIRED="X-TENANT-NAME header with a valid tenant id is required";
    public static final String POC_TENANT_REQUIRED="Tenant id is required to invite a POC";
    public static final String USER_DISABLED="Selected user is disabled";
    public static final String ROLE_REQUIRED="Selected user does not have the required role: ";

    public static final String EMAIL_SUBJECT="Invitation Link";
    public static final String EMAIL_TEXT= """
            Your Invitation Link: %s
            Your Invitation Code: %s
            """;
    public static final String EMAIL_TEXT_TENANT= EMAIL_TEXT+"""
            Your Tenant Id: %s
            """;
    //pages of the frontend
    public static final String REGISTER_PATH_PLATFORM="/register";
    public static final String REGISTER_PATH_TENANT="/tenant/register";
    public static final String REGISTER_PATH_POC="/tenant/register/poc";
    public static final String EMAIL_SENT="Invitation Sent Successfully";

}
