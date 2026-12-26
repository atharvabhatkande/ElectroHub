package com.atharva.electricityservicemanagement.helper;

import com.atharva.electricityservicemanagement.common.dto.response.PageResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.AllCustomerMeterConnectionResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterConnectionResponse;
import com.atharva.electricityservicemanagement.platform.dto.response.CustomerMeterConnectionResponseForArea;
import com.atharva.electricityservicemanagement.tenant.entity.TenantArea;
import com.atharva.electricityservicemanagement.tenant.enums.MeterConnectionStatus;
import com.atharva.electricityservicemanagement.tenant.service.MeterConnectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;


@Component
@RequiredArgsConstructor
public class CityHeadHelper {

    private final MeterConnectionService meterConnectionService;

    public TenantArea getAreaOfConnection(Long connectionId,String customerEmail){
        return meterConnectionService.getAreaOfConnection(connectionId,customerEmail);
    }


    public PageResponse<CustomerMeterConnectionResponse> getCustomerMeterConnections(MeterConnectionStatus connectionStatus, String username, List<Long> tenantAreaIds, int pageNo,int size,String name,String sortDirection) {
        return meterConnectionService.getCustomerMeterConnections(connectionStatus,username,tenantAreaIds,pageNo,size,name,sortDirection);
    }

    public PageResponse<AllCustomerMeterConnectionResponse> getAllCustomerMeterConnections(MeterConnectionStatus connectionStatus, List<Long> tenantCityIds, int pageNo,int size,String name,String sortDirection) {
        return meterConnectionService.getAllCustomerMeterConnections(connectionStatus,tenantCityIds,pageNo,size,name,sortDirection);
    }

    public PageResponse<CustomerMeterConnectionResponseForArea> getCustomerMeterConnectionsOfArea(MeterConnectionStatus connectionStatus, List<Long> tenantAreaIds, int pageNo,int size,String name,String sortDirection) {
        return meterConnectionService.getCustomerMeterConnectionsOfArea(connectionStatus,tenantAreaIds,pageNo,size,name,sortDirection);
    }
}
