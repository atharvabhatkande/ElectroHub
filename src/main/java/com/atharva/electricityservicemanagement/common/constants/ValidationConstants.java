package com.atharva.electricityservicemanagement.common.constants;

public final  class ValidationConstants {
    private ValidationConstants(){

    }

    public static final String NOT_NULL="Cannot be null";
    public static final String NOT_BLANK="Cannot be empty";
    //letters of any language, then also spaces, dots, apostrophes and hyphens
    public static final String NAME_PATTERN="\\p{L}[\\p{L}\\p{M} .'-]{1,99}";
    public static final String NAME_INVALID="Must be 2 to 100 letters. Spaces, dots, apostrophes and hyphens are allowed";
    public static final String MOBILE_PATTERN="\\+?[0-9]{10,15}";
    public static final String MOBILE_INVALID="Must have 10 to 15 digits";
    public static final String TOO_LONG="Text is too long";
    public static final String EMAIL="Must be a valid email format";
    public static final String PASSWORD_SIZE="Password should be minimum 6 characters long";


    public static final String INVALID_REQUEST="Request contains an invalid value";
    public static final String INVALID_SORT_FIELD="Unknown sort field";
    public static final String INVALID_PAGE="Page must be 0 or more and size must be between 1 and 100";
    public static final String DUPLICATE_RECORD="This record already exists";
    public static final String AMOUNT_POSITIVE="Must be greater than 0";
    public static final String NOT_NEGATIVE="Cannot be negative";
    public static final String NOT_BLANK_PATTERN="(?s).*\\S.*";
    public static final String INVALID_AMOUNT="Amount is too large or has more than 2 decimals";
    public static final String INVALID_RATE="Rate is too large or has more than 4 decimals";
    public static final String LATITUDE_INVALID="Must be between -90 and 90";
    public static final String LONGITUDE_INVALID="Must be between -180 and 180";
    public static final String INVALID_PHOTO="Only JPEG and PNG images are allowed";
    public static final String INVALID_UPLOAD="The file is missing or larger than 5 MB";
    public static final String DUE_DATE_FUTURE="Must be in the future";
    public static final String PARAMETER_MISSING="This part of the request is required";
    public static final String MAIL_FAILED="The email could not be sent. Please try again later";
    public static final String UNEXPECTED_ERROR="Something went wrong. Please try again later";
    public static final String ALREADY_EXIST="ALREADY_EXIST";
    public static final String NOT_FOUND="Not found";


    public static final String STATE="State";
    public static final String STATE_CREATED="State created";
    public static final String STATE_HEAD_ASSIGNED="State head assigned successfully";


    public static final String DISTRICT="DISTRICT";
    public static final String DISTRICT_CREATED="District created";
    public static final String DISTRICT_HEAD_ASSIGNED="District head assigned successfully";

    public static final String CITY="City";
    public static final String CITY_CREATED="City created";
    public static final String CITY_HEAD_ASSIGNED="City head assigned successfully";

    public static final String AREA="Area";
    public static final String AREA_CREATED="Area created";

    public static final String SERVICE_AREA="Service Area";
    public static final String SERVICE_AREA_CREATED="Service Area Created Successfully";



    public static final String TECHNICIAN_ASSIGNED="Technician Assigned";
    public static final String TECHNICIAN_NOT_AVAILABLE="This person is not an active technician of the area";
    public static final String TECHNICIAN_ALREADY_ASSIGNED="This technician is already assigned";
    public static final String INSTALLATION_COMPLETED="The installation is already completed";






    public static final String METER_CONNECTION_REQUEST_EXIST="Meter Connection Request Already exist";
    public static final String METER_CONNECTION_REQUEST_CREATED="Meter Connection Request Created";
    public static final String METER_CONNECTION_REQUEST_NOT_FOUND="Meter Connection Request Not Found";








}
