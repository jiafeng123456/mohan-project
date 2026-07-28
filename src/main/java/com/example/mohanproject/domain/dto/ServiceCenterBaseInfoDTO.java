package com.example.mohanproject.domain.dto;

import lombok.Data;
import lombok.experimental.Accessors;

import java.io.Serializable;

@Data
@Accessors(chain = true)
public class ServiceCenterBaseInfoDTO implements Serializable {

    private static final long serialVersionUID = -2108943778651515691L;

    /**
     * 服务中心名称
     */
    private String serviceCenterName;

    /**
     * 服务中心ID
     */
    private Long serviceCenterId;
}
