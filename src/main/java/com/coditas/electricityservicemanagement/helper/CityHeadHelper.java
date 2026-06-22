package com.coditas.electricityservicemanagement.helper;

import com.coditas.electricityservicemanagement.common.dto.response.PageResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.AllCustomerMeterConnectionResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterConnectionResponse;
import com.coditas.electricityservicemanagement.platform.dto.response.CustomerMeterConnectionResponseForArea;
import com.coditas.electricityservicemanagement.tenant.service.MeterConnectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CityHeadHelper {

    private final MeterConnectionService meterConnectionService;


    public PageResponse<CustomerMeterConnectionResponse> getCustomerMeterConnections(String connectionStatus, String username, Long areaId, int pageNo,int size,String name,String sortDirection) {
        return meterConnectionService.getCustomerMeterConnections(connectionStatus,username,areaId,pageNo,size,name,sortDirection);
    }

    public PageResponse<AllCustomerMeterConnectionResponse> getAllCustomerMeterConnections(String connectionStatus, String cityName, int pageNo,int size,String name,String sortDirection) {
        return meterConnectionService.getAllCustomerMeterConnections(connectionStatus,cityName,pageNo,size,name,sortDirection);
    }

    public PageResponse<CustomerMeterConnectionResponseForArea> getCustomerMeterConnectionsOfArea(String connectionStatus, String areaName, int pageNo,int size,String name,String sortDirection) {
        return meterConnectionService.getCustomerMeterConnectionsOfArea(connectionStatus,areaName,pageNo,size,name,sortDirection);
    }
}
