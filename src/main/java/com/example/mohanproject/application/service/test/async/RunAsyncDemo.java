package com.example.mohanproject.application.service.test.async;

import com.example.mohanproject.domain.dto.SaasWarehouse;
import com.example.mohanproject.domain.dto.SalesStatementContextDTO;
import com.example.mohanproject.domain.dto.ServiceCenterBaseInfoDTO;
import com.example.mohanproject.domain.query.SaasWarehouseQuery;
import com.google.common.collect.Maps;
import org.apache.commons.compress.utils.Lists;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.stream.Collectors;

public class RunAsyncDemo {

    public SalesStatementContextDTO getContextDTO(List<String> orderInfoList){
        SalesStatementContextDTO contextDTO = new SalesStatementContextDTO();

        List<Long> customerIds = Lists.newArrayList();
        List<Long> warehouseIds = Lists.newArrayList();

        CompletableFuture<Void> oneFuture = CompletableFuture.runAsync(() -> {
            Map<Long, ServiceCenterBaseInfoDTO> customerRefServiceCenter = null;
            contextDTO.setCustomerIdRefServiceCenterIdMap(customerRefServiceCenter);

            Map<Long, ServiceCenterBaseInfoDTO> serviceCenterMap = Maps.newHashMap();
            for (ServiceCenterBaseInfoDTO value : customerRefServiceCenter.values()) {
                if (value == null) {
                    continue;
                }
                serviceCenterMap.put(value.getServiceCenterId(), value);
            }
            contextDTO.setServiceCenterMap(serviceCenterMap);
        });

        CompletableFuture<Void> twoFuture = CompletableFuture.runAsync(() -> {
            SaasWarehouseQuery query = SaasWarehouseQuery.builder()
                    .warehouseIds(warehouseIds).build();
            List<SaasWarehouse> saasWarehouses =null;
            Map<Long, SaasWarehouse> warehouseMap = saasWarehouses.stream().collect(Collectors.toMap(SaasWarehouse::getId, Function.identity()));
            contextDTO.setWarehouseMap(warehouseMap);
        });
        CompletableFuture.allOf(oneFuture, twoFuture).join();
        return contextDTO;
    }
}

