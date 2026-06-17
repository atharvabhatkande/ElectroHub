package com.coditas.electricityservicemanagement.helper;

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


    public List<CustomerMeterConnectionResponse> getCustomerMeterConnections(String connectionStatus, String username, Long areaId, int pageNo) {
        return meterConnectionService.getCustomerMeterConnections(connectionStatus,username,areaId,pageNo);
    }

    public List<AllCustomerMeterConnectionResponse> getAllCustomerMeterConnections(String connectionStatus, String cityName, int pageNo) {
        return meterConnectionService.getAllCustomerMeterConnections(connectionStatus,cityName,pageNo);
    }

    public List<CustomerMeterConnectionResponseForArea> getCustomerMeterConnectionsOfArea(String connectionStatus, String areaName, int pageNo) {
        return meterConnectionService.getCustomerMeterConnectionsOfArea(connectionStatus,areaName,pageNo);
    }
}
