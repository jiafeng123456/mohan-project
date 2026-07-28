package com.example.mohanproject.domain.query;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import javax.validation.constraints.NotBlank;
import java.io.Serializable;
import java.util.List;

/**
 * Date: 2025/9/15
 * <p>
 * Description:
 *
 * @author 冠原
 */
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
public class SaasWarehouseQuery implements Serializable {

    private static final long serialVersionUID = -688582532693391606L;
    /**
     * 租户code
     */
    @NotBlank
    private String sysTenantCode;

    /**
     * 企业id
     */
    // @NotNull -- 为支持供应商协作平台，处理注释
    private Long companyId;


    /**
     * 仓库id
     */
    private Long warehouseId;

    /**
     * 仓库id集合
     */
    private List<Long> warehouseIds;

    /**
     * 仓库编码
     */
    private String warehouseCode;

    /**
     * 仓库名称
     */
    private String warehouseName;

}
