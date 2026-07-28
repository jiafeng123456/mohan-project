package com.example.mohanproject.infrastructure.utils;

import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * <p>
 * 金额转化工具类
 * @author 绿竹
 */
@Slf4j
public class MoneyUtil {

    // 亿元
    public static final Integer YI_YUAN = 1;

    // 万元
    public static final Integer WAN_YUAN = 2;

    // 元
    public static final Integer YUAN = 3;

    /**
     * 【元|万元|亿元】转化为【分】
     */
    public static Long toFen(String amount, Integer type) {
        if (StringUtils.isBlank(amount)) {
            return 0L;
        }
        BigDecimal bigDecimal = new BigDecimal(amount);
        BigDecimal result = bigDecimal.multiply(getMultiplication(type));
        return result.toBigInteger().longValue();
    }

    public static BigDecimal fenToYuan(Long amount) {
        if (Objects.isNull(amount)) {
            return BigDecimal.ZERO;
        }
        return BigDecimal.valueOf(amount).divide(BigDecimal.TEN).divide(BigDecimal.TEN);
    }

    /**
     * 【分】转化为【元|万元|亿元】
     */
    public static String format(Long amount, Integer type)  {
        if (amount == null) {
            return "0";
        }
        if (amount < 0) {
            throw new RuntimeException("金额不能小于0");

        }
        BigDecimal total = new BigDecimal(amount);

        BigDecimal result = total.divide(getMultiplication(type));
        String resultStr = result.toString();
        return resultStr;
    }

    /**
     * 【分】转化为【元|万元|亿元】-- 支持指定保留的小数位
     *
     * @param scale        指定精度，比如需要保留两位小数则scale=2
     * @param absolute     指定如果数字精度已经超过scale时是否还需要保留。比如指定scale=2，如果数字已经是3位小数，此时absolute=false则不再需要继续保留，为true则继续保留2位小数
     * @param roundingMode 保留精度的模式，比如四舍五入，取BidDecimal.ROUND_HALF_UP
     */
    public static String format(Long amount, Integer type, int scale, boolean absolute, Integer roundingMode){
        if (amount == null) {
            return "0";
        }
        if (amount < 0) {
            throw new RuntimeException("金额不能小于0");
        }
        BigDecimal total = new BigDecimal(amount);
        BigDecimal result = total.divide(getMultiplication(type));
        int currentScale = result.scale(); // 当前数字精度
        if (currentScale < scale || (currentScale > scale && absolute)) {
            result = result.setScale(scale, roundingMode);
        }
        return result.toString();
    }

    /**
     * 获取乘数
     */
    private static BigDecimal getMultiplication(Integer type)  {
        Long divide = 0L;
        if (type.equals(YI_YUAN)) {
            divide = 10000000000L;
        } else if (type.equals(WAN_YUAN)) {
            divide = 1000000L;
        } else if (type.equals(YUAN)) {
            divide = 100L;
        } else {
            throw new RuntimeException("类型非法");
        }
        return new BigDecimal(divide);
    }

}
