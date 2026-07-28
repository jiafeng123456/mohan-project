package com.example.mohanproject.domain.dto.rateLimiter;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * @author 墨寒
 * @description:  限流参数
 * @email:jiafeng@cai-inc.com
 * @time: 2023/8/2
 */
@Data
@NoArgsConstructor
public class RateLimiterParamsDTO implements Serializable {

    /**
     * 差速限流
     * @param rateLimiterKey
     * @param dayRate
     * @param dayTimeStr
     * @param nightRate
     * @param nightTimeStr
     */
    public RateLimiterParamsDTO(String rateLimiterKey, Integer dayRate, String dayTimeStr, Integer nightRate, String nightTimeStr){
        this.rateLimiterKey = rateLimiterKey;
        // 差速限流
        this.operatorType = 1;
        this.dayRate = dayRate;
        this.dayTimeStr = dayTimeStr;
        this.nightRate = nightRate;
        this.nightTimeStr = nightTimeStr;
    }

    /**
     * 差速限流
     * @param rateLimiterKey
     * @param dayRate
     * @param nightRate
     */
    public RateLimiterParamsDTO(String rateLimiterKey, Integer dayRate, Integer nightRate){
        this.rateLimiterKey = rateLimiterKey;
        // 差速限流
        this.operatorType = 1;
        this.dayRate = dayRate;
        this.nightRate = nightRate;
    }

    /**
     * 统一限流
     * @param rateLimiterKey
     * @param commRate
     */
    public RateLimiterParamsDTO(String rateLimiterKey, Integer commRate){
        this.rateLimiterKey = rateLimiterKey;
        // 统一限流
        this.operatorType = 0;
        this.commRate = commRate;
    }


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
}
