package com.example.mohanproject.infrastructure.utils;

import com.example.mohanproject.domain.dto.rateLimiter.RateLimiterParamsDTO;
import com.example.mohanproject.domain.dto.rateLimiter.RateLimiterSingleDTO;
import com.google.common.collect.Maps;
import com.google.common.util.concurrent.RateLimiter;
import lombok.extern.slf4j.Slf4j;

import java.util.Date;
import java.util.Map;
import java.util.Objects;

/**
 * @author 墨寒
 * @description:  通用限流工具
 * @email:jiafeng@cai-inc.com
 * @time: 2023/8/2
 */
@Slf4j
public class RateLimiterUtils {

    private static Map<String, RateLimiterSingleDTO> rateLimiterMap = Maps.newHashMap();

    /**
     * 参数异常情况，提供一个高速产生令牌的限流器，达到不限流的目的
     */
    private static RateLimiter defaultLimiter = RateLimiter.create(9999999);

    public static RateLimiter getRateLimiter(RateLimiterParamsDTO params){
        if (Objects.isNull(params) || Objects.isNull(params.getRateLimiterKey())){
            return defaultLimiter;
        }
        RateLimiterSingleDTO rateLimiterSingleDTO = rateLimiterMap.get(params.getRateLimiterKey());
        rateLimiterSingleDTO = syncRateLimiter(rateLimiterSingleDTO, params);

        // 放入统一令牌桶
        rateLimiterMap.put(rateLimiterSingleDTO.getRateLimiterKey(), rateLimiterSingleDTO);
        log.info("RateLimiterUtils#getRateLimiter, rateLimiterKey:{},rate:{}, rateLimiterSingleDTO:{}", rateLimiterSingleDTO.getRateLimiterKey(), rateLimiterSingleDTO.getNowRate(), JsonUtil.toJson(rateLimiterSingleDTO));
        return rateLimiterSingleDTO.getRateLimiter();
    }

    protected static RateLimiterSingleDTO syncRateLimiter(RateLimiterSingleDTO rateLimiterSingleDTO, RateLimiterParamsDTO params){
        if (Objects.isNull(rateLimiterSingleDTO)){
            rateLimiterSingleDTO = new RateLimiterSingleDTO();
            rateLimiterSingleDTO.setRateLimiter(defaultLimiter);
        }
        rateLimiterSingleDTO.setRateLimiterKey(params.getRateLimiterKey());
        rateLimiterSingleDTO.setOperatorType(params.getOperatorType());
        rateLimiterSingleDTO.setCommRate(params.getCommRate());
        rateLimiterSingleDTO.setDayRate(params.getDayRate());
        rateLimiterSingleDTO.setNightRate(params.getNightRate());
        rateLimiterSingleDTO.setDayTimeStr(params.getDayTimeStr());
        rateLimiterSingleDTO.setNightTimeStr(params.getNightTimeStr());
        // 统一限流
        if (Objects.equals(0, rateLimiterSingleDTO.getOperatorType())){
            buildOperateOne(rateLimiterSingleDTO);
        }
        // 差速限流
        if (Objects.equals(1, rateLimiterSingleDTO.getOperatorType())){
            buildOperateTwo(rateLimiterSingleDTO);
        }
        return rateLimiterSingleDTO;
    }

    /**
     * 统一限流
     */
    protected static void buildOperateOne(RateLimiterSingleDTO rateLimiterSingleDTO){
        if (Objects.isNull(rateLimiterSingleDTO.getCommRate())){
            rateLimiterSingleDTO.setRateLimiter(defaultLimiter);
            return;
        }
        if (Objects.nonNull(rateLimiterSingleDTO.getNowRate()) && Objects.equals(rateLimiterSingleDTO.getCommRate(), rateLimiterSingleDTO.getNowRate())){
            return;
        }
        RateLimiter rateLimiter = RateLimiter.create(rateLimiterSingleDTO.getCommRate());
        rateLimiterSingleDTO.setRateLimiter(rateLimiter);
        rateLimiterSingleDTO.setNowRate(rateLimiterSingleDTO.getCommRate());
        return;
    }

    /**
     * 差速限流
     */
    protected static void buildOperateTwo(RateLimiterSingleDTO rateLimiterSingleDTO){
        if (Objects.isNull(rateLimiterSingleDTO.getDayRate())
                || Objects.isNull(rateLimiterSingleDTO.getNightRate())){
            rateLimiterSingleDTO.setRateLimiter(defaultLimiter);
            return;
        }
        Integer needRate = null;
        if (isDay(rateLimiterSingleDTO.getDayTimeStr(), rateLimiterSingleDTO.getNightTimeStr())){
            needRate = rateLimiterSingleDTO.getDayRate();
        } else {
            needRate = rateLimiterSingleDTO.getNightRate();
        }
        if (Objects.nonNull(rateLimiterSingleDTO.getNowRate()) && Objects.equals(needRate, rateLimiterSingleDTO.getNowRate())){
            return;
        }
        RateLimiter rateLimiter = RateLimiter.create(needRate);
        rateLimiterSingleDTO.setRateLimiter(rateLimiter);
        rateLimiterSingleDTO.setNowRate(needRate);
        return;
    }

    /**
     * 是否白天
     * true 白天
     * false 非白天
     * @param dayTimeStr
     * @param nightTimeStr
     * @return
     */
    protected static Boolean isDay(String dayTimeStr, String nightTimeStr){
        String dateStr = DateTimeUtils.dateToStr(new Date(), "yyyy-MM-dd");
        Date nowDate = new Date();
        Date dayDate = DateTimeUtils.strToDate(dateStr + " " + dayTimeStr);
        if (dayDate == null){
            dayDate = DateTimeUtils.strToDate(dateStr + " 08:00:00");
        }
        Date nigntDate = DateTimeUtils.strToDate(dateStr + " " + nightTimeStr);
        if (nigntDate == null){
            nigntDate = DateTimeUtils.strToDate(dateStr + " 20:00:00");
        }

        if (nowDate.before(nigntDate) && nowDate.after(dayDate)){
            return Boolean.TRUE;
        }
        return Boolean.FALSE;
    }

    public static void main(String[] args) {

//        RateLimiterParamsDTO oneParam = new RateLimiterParamsDTO("key1", 3);
//        RateLimiter rateOne = getRateLimiter(oneParam);

//        RateLimiterParamsDTO twoParam = new RateLimiterParamsDTO("key2", 1);
//        RateLimiter ratetwo = getRateLimiter(twoParam);

        new Thread(() -> {
            for (int i = 0 ; i < 10000; i++){
                RateLimiterParamsDTO oneParam = new RateLimiterParamsDTO("key1", 1, "17:30:00", 10, "17:60:00");
                if (i > 10){
                    oneParam = new RateLimiterParamsDTO("key1", 1, "18:00:00", 10, "19:40:00");
                }
                RateLimiter rateOne = getRateLimiter(oneParam);
                rateOne.acquire();
//                System.out.println("rateOne " + i + "tiame:" + new Date());
            }
        }).start();


//        new Thread(() -> {
//            for (int i = 0 ; i < 10000; i++){
//                RateLimiterParamsDTO oneParam = new RateLimiterParamsDTO("key1", 1);
//                if (i > 10){
//                    oneParam = new RateLimiterParamsDTO("key1", 10);
//                }
//                RateLimiter rateOne = getRateLimiter(oneParam);
//                rateOne.acquire();
//                System.out.println("rateOne " + i + "tiame:" + new Date());
//            }
//        }).start();
//
//        new Thread(() -> {
//            for (int i = 0 ; i < 10000; i++){
//                ratetwo.acquire();
//                System.out.println("ratetwo " + i + "tiame:" + new Date());
//            }
//        }).start();
    }

}