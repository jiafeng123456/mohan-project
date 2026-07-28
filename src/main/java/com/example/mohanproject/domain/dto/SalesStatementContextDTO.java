package com.example.mohanproject.domain.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.Map;

@Data
public class SalesStatementContextDTO implements Serializable {

    private static final long serialVersionUID = -6640349755779364078L;
    /**
     * key customerId
     */
    Map<Long, ServiceCenterBaseInfoDTO> customerIdRefServiceCenterIdMap;

    /**
     * key serviceCenterId
     */
    Map<Long, ServiceCenterBaseInfoDTO> serviceCenterMap;


    Map<Long, SaasWarehouse> warehouseMap;



}
