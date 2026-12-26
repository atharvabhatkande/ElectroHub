package com.atharva.electricityservicemanagement.helper;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.common.dto.response.SingleResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterBillResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterResponse;
import com.atharva.electricityservicemanagement.tenant.dto.request.BillFilter;
import com.atharva.electricityservicemanagement.tenant.dto.request.ComplaintRequest;
import com.atharva.electricityservicemanagement.tenant.dto.response.ComplaintResponse;
import com.atharva.electricityservicemanagement.tenant.dto.response.CustomerDetailsResponse;
import com.atharva.electricityservicemanagement.tenant.enums.ComplaintStatus;
import com.atharva.electricityservicemanagement.tenant.service.BillingService;
import com.atharva.electricityservicemanagement.tenant.service.ComplaintService;
import com.atharva.electricityservicemanagement.tenant.service.CustomerMeterService;
import com.atharva.electricityservicemanagement.tenant.service.CustomerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CustomerHelper {
    private final CustomerMeterService customerMeterService;
    private final BillingService billingService;
    private final CustomerService customerService;
    private final ComplaintService complaintService;

    public CustomerDetailsResponse getOwnDetails(String username) {
        return customerService.getOwnDetails(username);
    }

    public PageResponse<CustomerMeterResponse> getProviderCustomerMeters(String username, int page, int size, String name, String sortDirection) {
        return customerMeterService.getProviderCustomerMeters(username,page,size,name,sortDirection);
    }

    public PageResponse<CustomerMeterBillResponse> getProviderCustomerMeterBills(String username, BillFilter filter, int page, int size, String name, String sortDirection) {
        return billingService.getProviderCustomerMeterBills(username,filter,page,size,name,sortDirection);
    }

    public CustomerMeterBillResponse getBill(String username, Long billId) {
        return billingService.getBillOfCustomer(username,billId);
    }

    public SingleResponse createComplaint(String username,ComplaintRequest complaintRequest) {
        return complaintService.createComplaint(username,complaintRequest);
    }

    public PageResponse<ComplaintResponse> getComplaints(String username,ComplaintStatus status,int page,int size,String name,String sortDirection) {
        return complaintService.getComplaintsOfCustomer(username,status,page,size,name,sortDirection);
    }

    public ComplaintResponse getComplaint(String username,Long complaintId) {
        return complaintService.getComplaintOfCustomer(username,complaintId);
    }
}
