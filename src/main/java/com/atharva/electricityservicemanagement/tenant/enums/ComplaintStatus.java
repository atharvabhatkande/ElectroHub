package com.atharva.electricityservicemanagement.tenant.enums;

public enum ComplaintStatus {
    //stored as a number, so new values must be added at the end
    PENDING,
    RESOLVED,
    ESCALATED,
    ASSIGNED,
    IN_PROGRESS,
    FIXED
}
