package com.example.mohanproject.domain.dto.rateLimiter;

import com.google.common.util.concurrent.RateLimiter;
import lombok.Data;

import java.io.Serializable;

/**
 * @author 墨寒
 * @description:  限流工具 实体类
 * @email:jiafeng@cai-inc.com
 * @time: 2023/8/2
 */
@Data
public class RateLimiterSingleDTO implements Serializable {

    private static final long serialVersionUID = 333624593383781722L;

    /**
     * 限流器名称
     */
    private String rateLimiterKey;

    /**
     * 限流方式
     * 0 - 统一限流
     * 1 - 差速限流
     */
    private Integer operatorType;

    /**
     * 统一速率
     */
    private Integer commRate;

    /**
     * 白天速率
     */
    private Integer dayRate;

    /**
     * 晚上速率
     */
    private Integer nightRate;

    /**
     * 白天时间
     */
    private String dayTimeStr;

    /**
     * 晚上时间
     */
    private String nightTimeStr;

    /**
     * 当前速率
     */
    private Integer nowRate;

    /**
     * 限流器
     */
    private RateLimiter rateLimiter;
}
