package com.atharva.electricityservicemanagement.tenant.dto.request;

import com.atharva.electricityservicemanagement.platform.enums.BillingStatus;

import java.time.YearMonth;

//the optional filters of all bill lists. Null means "do not filter by this"
public record BillFilter(String meterNo,BillingStatus status,YearMonth month) {
}
