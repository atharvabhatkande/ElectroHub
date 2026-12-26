package com.atharva.electricityservicemanagement.tenant.constants;

public  final class TenantConstants {
    private TenantConstants(){

    }

    public static final String NOT_FOUND=" Not found";
    public static final String ALREADY_EXIST=" Already Exists";
    public static final String INVALID=" Invalid";

    public static final String METER_TYPE="Meter Type";
    public static final String METER_TYPE_CREATED="Meter Type Created Successfully" ;
    public static final String METER_TYPE_UPDATED="Meter Type Updated Successfully" ;



    public static final String TENANT_STATE="Tenant State" ;
    public static final String TENANT_STATE_CREATED="Tenant State created successfully" ;

    public static final String TENANT_DISTRICT="Tenant District" ;
    public static final String TENANT_DISTRICT_CREATED="Tenant District created successfully" ;

    public static final String TENANT_CITY="Tenant City" ;
    public static final String TENANT_CITY_CREATED="Tenant City created successfully" ;

    public static final String TENANT_AREA="Tenant Area" ;
    public static final String TENANT_AREA_CREATED="Tenant Area created successfully" ;


    public static final String CUSTOMER_ONBOARDED="Customer Onboarded successfully" ;
    public static final String CUSTOMER="Customer" ;
    public static final String CUSTOMER_UPDATED="Customer updated successfully" ;
    public static final String BPO_NAME="Call centre" ;
    public static final String BPO_CREATED="Call centre created successfully" ;
    public static final String BPO_EXISTS="This state already has a call centre" ;
    public static final String BPO_STAFF_ASSIGNED="Areas assigned successfully" ;
    public static final String BPO_STAFF_ROLE="Only personnel, managers and higher managers work in a call centre" ;
    public static final String BPO_AREA_OTHER_STATE="Every area must be in the state of the call centre" ;
    public static final String COMPLAINT="Complaint" ;
    public static final String COMPLAINT_CREATED="Complaint registered successfully" ;
    public static final String COMPLAINT_ASSIGNED="Technician assigned successfully" ;
    public static final String COMPLAINT_ESCALATED="Complaint escalated successfully" ;
    public static final String COMPLAINT_RESOLVED="Complaint resolved successfully" ;
    public static final String COMPLAINT_WORK_UPDATED="Work updated successfully" ;
    public static final String COMPLAINT_CLOSED="The complaint is already resolved" ;
    public static final String COMPLAINT_NOT_ESCALATABLE="Only a new or a fixed complaint can be escalated" ;
    public static final String COMPLAINT_HIGHEST_LEVEL="The complaint is already at the highest level" ;
    public static final String COMPLAINT_NOT_FIXED="A complaint can be resolved only after the technician has fixed it" ;
    public static final String COMPLAINT_WORK_STATUS="Status must be IN_PROGRESS or FIXED" ;
    public static final String COMPLAINT_WORK_FINISHED="This work cannot change to the given status" ;
    public static final String CUSTOMER_ADDRESS_NOT_VALID="Please Select Correct Address" ;



    public static final String CUSTOMER_METER_CONNECTION="Connection Request Already Exist" ;
    public static final String CUSTOMER_METER_CONNECTION_NOT_FOUND="Connection Request Not Found" ;
    public static final String CUSTOMER_METER_CONNECTION_CREATED="Connection Request Created" ;



        public static final String CUSTOMER_METER="Customer Meter" ;
        public static final String CUSTOMER_METER_INSTALLED="Customer Meter installed Successfully" ;

        public static final String CONNECTION_NOT_PENDING="A meter can only be installed for a pending connection" ;
        public static final String METER_NOT_ACTIVE="The meter is not active" ;
        public static final String INITIAL_READING_MISSING="The initial reading of this meter is unknown" ;
        public static final String METER_READING_GENERATED="Meter Reading generated" ;
        public static final String LOCATION_INCOMPLETE="Send both latitude and longitude, or neither" ;
        public static final String METER_READING_UPDATED="Meter Reading updated" ;
        public static final String METER_READING_EXISTS="This meter already has a reading for this month" ;
        public static final String METER_READING_TOO_LOW="The reading cannot be lower than the previous reading, which is " ;
        public static final String METER_READING_INVALID="This reading is incomplete or lower than the previous one and cannot be used" ;
        public static final String METER_READING_START_INVALID="The previous reading does not match the meter, so the units cannot be calculated" ;
        public static final String METER_READING_NOT_LATEST="Only the latest reading of a meter can be changed" ;
        public static final String METER_READING_BILLED="This reading already has a bill" ;
        public static final String PHOTO="Photo" ;
        public static final String PHOTO_ADDED="Photo added" ;
        public static final String PHOTO_TOO_EARLY="Seconds needed between two photos: " ;
        public static final String PHOTOS_MISSING="Photos needed before this reading can be billed: " ;
        public static final String TARIFF_MISSING="The meter type has no rate or fixed charge yet" ;
        public static final String METER_READING_NOT_FOUND="Meter Reading Not Found" ;

        public static final String METER_BILL="Meter Bill" ;
        public static final String BILL_GENERATED="Bill Generated Successfully" ;
        public static final String BILL_NOT_EMAILED="Bill generated, but the email to the customer could not be sent" ;
        public static final String BILL_EMAILED="The bill was sent to the customer" ;
        public static final String BILL_EMAIL_SUBJECT="Your electricity bill for " ;
        public static final String BILL_EMAIL_TEXT="""
                Dear %s,

                your electricity bill %s is ready.

                Meter number:      %s
                Billing period:    %s
                Previous reading:  %d
                Current reading:   %d
                Units consumed:    %d
                Total amount:      Rs. %s
                Due date:          %s

                You can see all your bills after logging in to your account.
                """;







}
