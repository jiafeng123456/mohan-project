package com.example.mohanproject.domain.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Date: 2025-09-15
 * <p>
 * Description:
 *
 * @author 冠原
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SaasWarehouse {
    /**
     * 主键
     */
    private Long id;

    /**
     * 租户编码
     */
    private String sysTenantCode;

    /**
     * 企业id
     */
    private Long companyId;

    /**
     * 店铺id
     */
    private Long shopId;

    /**
     * 仓库编码
     */
    private String warehouseCode;

    /**
     * 仓库名称
     */
    private String warehouseName;

    /**
     * 仓库类型(0:自有仓库 1:第三方仓库)
     */
    private Long warehouseType;

    /**
     * 仓库子类型
     */
    private Long warehouseSubType;

    /**
     * 纬度
     */
    private Double latitude;
    /**
     * 经度
     */
    private Double longitude;

    /**
     * 所在省
     */
    private String province;

    /**
     * 省编码
     */
    private String provinceCode;

    /**
     * 所在市
     */
    private String city;

    /**
     * 市编码
     */
    private String cityCode;

    /**
     * 所在区县
     */
    private String region;

    /**
     * 区县编码
     */
    private String regionCode;

    /**
     * 街道名称
     */
    private String street;

    /**
     * 街道编码
     */
    private String streetCode;

    /**
     * 详细地址
     */
    private String details;

    /**
     * 联系人
     */
    private String owner;

    /**
     * 手机号码
     */
    private String phone;

    /**
     * 备注
     */
    private String remark;

    /**
     * 创建人
     */
    private String creator;

    /**
     * 更新人
     */
    private String operator;

    /**
     * 创建时间
     */
    private LocalDateTime rAddTime;

    /**
     * 更新时间
     */
    private LocalDateTime rModifiedTime;

    /**
     * 删除标识
     */
    private Integer isDeleted;


}
