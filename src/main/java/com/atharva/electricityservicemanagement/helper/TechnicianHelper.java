package com.atharva.electricityservicemanagement.helper;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerDetailsForInstallation;
import com.atharva.electricityservicemanagement.tenant.dto.request.ComplaintWorkRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.ComplaintWorkResponse;
import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import com.atharva.electricityservicemanagement.tenant.service.ComplaintService;
import com.atharva.electricityservicemanagement.tenant.service.CustomerMeterService;
import com.atharva.electricityservicemanagement.tenant.service.MeterConnectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class TechnicianHelper {
    private final MeterConnectionService meterConnectionService;
    private final CustomerMeterService customerMeterService;
    private final ComplaintService complaintService;

    public CustomerDetailsForInstallation getCustomerDetailsForInstallation(Long customerMeterConnectionId,Long customerMeterConnectionRequestId){
        return meterConnectionService.getCustomerDetailsForInstallation(customerMeterConnectionId,customerMeterConnectionRequestId);
    }

    public SingleResponse helpInstallMeter(Long customerMeterConnectionRequestId, Long technicianId, Long initialReading) {
        return customerMeterService.installCustomerMeter(customerMeterConnectionRequestId,technicianId,initialReading);
    }

    public PageResponse<ComplaintWorkResponse> getComplaints(Long technicianId,ComplaintStatus status,int page,int size,String name,String sortDirection) {
        return complaintService.getWorkOfTechnician(technicianId,status,page,size,name,sortDirection);
    }

    public SingleResponse updateComplaint(Long complaintId,Long technicianId,ComplaintWorkRequest complaintWorkRequest) {
        return complaintService.updateWork(complaintId,technicianId,complaintWorkRequest);
    }
}
