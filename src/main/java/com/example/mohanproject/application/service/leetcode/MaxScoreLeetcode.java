package com.example.mohanproject.application.service.leetcode;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.toolkit.CollectionUtils;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MaxScoreLeetcode {

    // 匹配所有英文字母的正则
    private static final Pattern ENGLISH_PATTERN = Pattern.compile("[a-zA-Z]+");

    public static void main(String[] args) throws InterruptedException {
        Set<String> ids = Sets.newHashSet("122222ZJWC", "22222ZJGZP",null,"3333YNWC","444QHWC","555CQWC");
//        System.out.println(JSONObject.toJSONString(extractEnglishStrings(ids)));

        List<String> idsList = Lists.newArrayList("122222ZJWC", "22222ZJGZP",null,"3333YNWC","444QHWC","555CQWC");
        for (int i = 0; i < 30 ; i ++ ){
            System.out.println(JSONObject.toJSONString("Time:" + new Date() + ":" +shuffleList(idsList, 1, null)));
            Thread.sleep(1000);
        }
    }

    /**
     * 从数字+英文混合的字符串集合中，提取纯英文字母组成的新集合
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2026-01-22 16:58:12
     * @description 从数字+英文混合的字符串集合中，提取纯英文字母组成的新集合
     * @return
     */
    public static List<String> extractEnglishStrings(Collection<String> mixedList) {
        if (CollectionUtils.isEmpty(mixedList)){
            return Collections.emptyList();
        }
        Set<String> result = Sets.newHashSet();
        for (String str : mixedList) {
            if (str == null || str.isEmpty()) {
                continue;
            }
            // 匹配所有英文字母并拼接
            Matcher matcher = ENGLISH_PATTERN.matcher(str);
            StringBuilder englishPart = new StringBuilder();
            while (matcher.find()) {
                englishPart.append(matcher.group());
            }
            // 仅当提取到英文时，加入结果集
            if (englishPart.length() > 0) {
                result.add(englishPart.toString());
            }
        }
        return Lists.newArrayList(result);
    }

    /**
     * 实现打乱列表（支持时间窗口+固定MD5值双重因子，同一窗口+同一MD5下结果一致）
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2026-01-22 17:54:29
     * @description 实现打乱列表，结合时间窗口和固定MD5值生成随机种子，使指定时间段+指定MD5下结果保持一致
     * @param list 待打乱的列表
     * @param timeWindowSeconds 时间窗口（秒），比如60表示每分钟内结果一致
     * @param md5Key 固定MD5值/自定义标识（如业务ID、字符串），用于生成唯一种子
     * @return 打乱后的新列表（同一时间窗口+同一MD5下结果固定）
     */
    public static <T> List<T> shuffleList(List<T> list, int timeWindowSeconds, String md5Key) {
        // 1. 空列表处理
        if (CollectionUtils.isEmpty(list)) {
            return Lists.newArrayList();
        }

        // 2. 生成组合种子：时间窗口 + MD5哈希值（核心：双重因子保证唯一性和固定性）
        long timeSeed = calculateTimeWindowSeed(timeWindowSeconds); // 时间窗口种子
        long md5Seed = calculateMD5HashSeed(md5Key); // MD5哈希转长整型种子
        long finalSeed = timeSeed ^ md5Seed; // 异或组合（保证两个因子都生效）

        // 3. 使用固定组合种子生成随机数
        Random random = new Random(finalSeed);

        // 4. 复制原列表（避免修改原列表）
        List<T> shuffledList = new ArrayList<>(list);

        // 5. Fisher-Yates洗牌算法（固定种子→固定打乱结果）
        for (int i = shuffledList.size() - 1; i > 0; i--) {
            int randomIndex = random.nextInt(i + 1);
            // 交换元素
            T temp = shuffledList.get(i);
            shuffledList.set(i, shuffledList.get(randomIndex));
            shuffledList.set(randomIndex, temp);
        }

        return shuffledList;
    }

    /**
     * 计算时间窗口种子（同一窗口内返回固定值）
     * @param timeWindowSeconds 时间窗口（秒）
     * @return 时间窗口对应的固定毫秒数
     */
    private static long calculateTimeWindowSeed(int timeWindowSeconds) {
        long currentTimeMillis = System.currentTimeMillis();
        long windowMillis = timeWindowSeconds * 1000L;
        // 向下取整到当前时间窗口的起始毫秒数
        return (currentTimeMillis / windowMillis) * windowMillis;
    }

    /**
     * 将MD5Key转换为长整型种子（固定字符串→固定哈希值）
     * @param md5Key 自定义标识（可为null，null时返回默认值）
     * @return MD5哈希对应的长整型种子
     */
    private static long calculateMD5HashSeed(String md5Key) {
        if (md5Key == null || md5Key.isEmpty()) {
            md5Key = "default_md5_key"; // 默认值，避免null
        }

        try {
            // 1. 计算MD5哈希值（16字节数组）
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] md5Bytes = md.digest(md5Key.getBytes());

            // 2. 将16字节MD5数组转为长整型（取前8字节+后8字节组合）
            long seed = 0;
            for (int i = 0; i < 8; i++) {
                seed = (seed << 8) | (md5Bytes[i] & 0xFF); // 前8字节
            }
            long seed2 = 0;
            for (int i = 8; i < 16; i++) {
                seed2 = (seed2 << 8) | (md5Bytes[i] & 0xFF); // 后8字节
            }
            return seed ^ seed2; // 组合前后8字节，避免哈希冲突
        } catch (NoSuchAlgorithmException e) {
            // MD5是JDK内置算法，理论上不会抛异常，兜底返回固定值
            return md5Key.hashCode() * 1000000L;
        }
    }
}
