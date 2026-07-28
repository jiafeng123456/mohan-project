package com.example.mohanproject.application.service.test;

import com.example.mohanproject.domain.dto.CategoryPredictDTO;
import com.example.mohanproject.domain.dto.cache.ConcurrentSegmentMapIndex;
import com.example.mohanproject.infrastructure.utils.JsonUtil;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.LoadingCache;
import com.github.benmanes.caffeine.cache.RemovalCause;
import org.apache.commons.lang3.StringUtils;
import org.springframework.util.CollectionUtils;

import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

//import com.google.common.cache.*;

public class TestCacheMain {


    // 缓存实例
    private LoadingCache<CategoryPredictDTO, String> cache;
    // 索引实例（分隔符用"_"）
    private final ConcurrentSegmentMapIndex cacheKeyIndex = new ConcurrentSegmentMapIndex(":");

    // 初始化缓存
    public void initCache() {
        cache = Caffeine.newBuilder()
                .maximumSize(10000) // 最大容量10000条
                .softValues() // Value软引用（内存不足时GC）
                .expireAfterWrite(30, TimeUnit.MINUTES) // 写后30秒过期
                .removalListener((CategoryPredictDTO key, String value, RemovalCause cause) -> {
                    // 缓存失效时删除索引
                    String keyIndexWord = dtoConvert2KeyIndex(key);
                    boolean deleteSuccess = cacheKeyIndex.delete(keyIndexWord);
                    System.out.printf(
                            "缓存失效 | Key: %s, Value: %s, 原因: %s, 索引删除结果: %s%n",
                            key, value, cause, deleteSuccess
                    );
                })
                .build(this::load); // 加载函数：返回字符串
    }

    // 加载函数：模拟业务逻辑，返回字符串
    private String load(CategoryPredictDTO key) {
        System.out.printf("加载数据 | Key: %s（缓存未命中，模拟从DB查询）%n", key);
        // 实际业务：可替换为查询数据库/接口，返回字符串（如JSON、拼接字符串等）
        cacheKeyIndex.insert(dtoConvert2KeyIndex(key));
        return JsonUtil.toJson(key);
    }

    // 随机数生成器（用于生成测试数据）
    private final Random random = new Random();

    // 生成测试数据：批量生成CategoryPredictDTO对象
    private List<CategoryPredictDTO> generateTestData(int count) {
        List<CategoryPredictDTO> testData = new java.util.ArrayList<>(count);

        // 测试关键词池（可扩展）
        String[] keywords = {"手机", "电脑", "平板", "耳机", "键盘", "鼠标", "显示器", "音箱"};
        // 实例编码池
        String[] instanceCodes = {"INSTANCE_001", "INSTANCE_002",null, "INSTANCE_003", "INSTANCE_004", "INSTANCE_005"};
        // 区域编码池（模拟全国各省市编码）
        String[] districtCodes = {"110000", "310000", "440100",null, "510100", "120000", "330100"};

        for (int i = 0; i < count; i++) {
            // 随机选择字段值
            String keyword = keywords[random.nextInt(keywords.length)];
            String instanceCode = instanceCodes[random.nextInt(instanceCodes.length)];
            String districtCode = districtCodes[random.nextInt(districtCodes.length)];
            int filterStatus = random.nextInt(2); // 0=未过滤，1=已过滤（默认状态）
            int isExpansion = random.nextInt(2); // 0=不扩展，1=扩展

            // 创建DTO对象并添加到测试数据
            CategoryPredictDTO dto = new CategoryPredictDTO();
            dto.setKeyword(keyword);
            dto.setFilterStatus(filterStatus);
            dto.setInstanceCode(instanceCode);
            dto.setDistrictCode(districtCode);
            dto.setIsExpansion(isExpansion);

            testData.add(dto);
        }
        return testData;
    }

    // 缓存使用示例
    public void useCache() throws InterruptedException {
        // 1. 生成10条测试数据
        int testDataCount = 10;
        System.out.printf("=== 生成 %d 条测试数据 ===%n", testDataCount);
        List<CategoryPredictDTO> testData = generateTestData(testDataCount);
        testData.forEach(dto -> System.out.println("测试DTO: " + dto));

        // 2. 批量存入缓存（get方法：不存在则加载，存在则直接返回）
        System.out.println("\n=== 批量访问缓存（首次加载）===");
        for (CategoryPredictDTO dto : testData) {
            String value = cache.get(dto);
            System.out.printf("缓存结果 | Key: %s → Value: %s%n", dto.getKeyword(), value.substring(0, 50) + "...");
        }

        // 3. 重复访问缓存（验证缓存命中）
        System.out.println("\n=== 重复访问缓存（验证命中）===");
        CategoryPredictDTO randomDto = testData.get(random.nextInt(testDataCount)); // 随机选一个DTO
        String hitValue = cache.get(randomDto);
        System.out.printf("命中缓存 | Key: %s → Value: %s%n", randomDto.getKeyword(), hitValue.substring(0, 50) + "...");

        // 4. 主动删除部分缓存（验证主动失效）
        System.out.println("\n=== 主动删除缓存（验证失效监听）===");
        Set<String> keywordList = cacheKeyIndex.fuzzySearch("鼠标:*");
        List<CategoryPredictDTO> categoryPredictDTOS = keyIndexConvert2DTOS(keywordList);
        cache.invalidateAll(categoryPredictDTOS);

        /*// 5. 等待剩余缓存过期（验证过期失效）
        System.out.println("\n=== 等待30秒，剩余缓存过期 ===");
        Thread.sleep(31000); // 等待31秒（超过30秒过期时间）
        System.out.println("=== 过期后访问缓存（重新加载）===");
        CategoryPredictDTO expireDto = testData.get(1); // 访问第二条数据（已过期）
        String expireValue = cache.get(expireDto);
        System.out.printf("过期后加载 | Key: %s → Value: %s%n", expireDto.getKeyword(), expireValue.substring(0, 50) + "...");
*/
        System.out.println("\n=== 测试完成 ===");
    }

    // 主方法：可直接运行
    public static void main(String[] args) throws InterruptedException {
        TestCacheMain main = new TestCacheMain();
        main.initCache();
        System.out.println("缓存初始化完成，开始测试...\n");
        main.useCache();
    }


    /**
     * 获取 存入缓存key 索引 String
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 15:13:48
     * @description 获取 存入缓存key 索引 String
     * @return
     */
    public String dtoConvert2KeyIndex(CategoryPredictDTO category){
        return getKeyPart(category.getKeyword()) + ConcurrentSegmentMapIndex.DEFAULT_SEPARATOR +
                getKeyPart(category.getFilterStatus()) + ConcurrentSegmentMapIndex.DEFAULT_SEPARATOR +
                getKeyPart(category.getInstanceCode()) + ConcurrentSegmentMapIndex.DEFAULT_SEPARATOR +
                getKeyPart(category.getDistrictCode()) + ConcurrentSegmentMapIndex.DEFAULT_SEPARATOR +
                getKeyPart(category.getIsExpansion());
    }

    public String getKeyPart(Object obj){
        if (Objects.isNull(obj)){
            return "_";
        }
        return String.valueOf(obj);
    }

    public List<CategoryPredictDTO> keyIndexConvert2DTOS(Set<String> keywords){
        if (CollectionUtils.isEmpty(keywords)){
            return null;
        }
        return keywords.stream().filter(StringUtils::isNotBlank).map(key -> {
            return keyIndexConvert2DTO(key);
        }).collect(Collectors.toList());

    }

    public CategoryPredictDTO keyIndexConvert2DTO(String keyword){
        if (StringUtils.isEmpty(keyword)){
            return null;
        }
        String[] keywordArgs = StringUtils.split(keyword, ConcurrentSegmentMapIndex.DEFAULT_SEPARATOR);
        CategoryPredictDTO categoryPredictDTO = new CategoryPredictDTO();
        if (!StringUtils.equals(keywordArgs[0], "_")){
            categoryPredictDTO.setKeyword(keywordArgs[0]);
        }
        if (!StringUtils.equals(keywordArgs[1], "_")){
            categoryPredictDTO.setFilterStatus(Integer.valueOf(keywordArgs[1]));
        }
        if (!StringUtils.equals(keywordArgs[2], "_")){
            categoryPredictDTO.setInstanceCode(keywordArgs[2]);
        }
        if (!StringUtils.equals(keywordArgs[3], "_")){
            categoryPredictDTO.setDistrictCode(keywordArgs[3]);
        }
        if (!StringUtils.equals(keywordArgs[4], "_")){
            categoryPredictDTO.setIsExpansion(Integer.valueOf(keywordArgs[4]));
        }
        return categoryPredictDTO;
    }

//    public static void main(String[] args) throws Exception {
//        ConcurrentSegmentMapIndex cacheKeyIndex = new ConcurrentSegmentMapIndex(":");
//
//        // 2. 创建 LoadingCache，绑定监听器（同时监听过期失效和手动清除）
//        LoadingCache<String, String> cache = CacheBuilder.newBuilder()
//                .expireAfterWrite(120, TimeUnit.SECONDS) // 写入后5秒过期（触发 EXPIRED）
//                .maximumSize(100) // 最大缓存容量
//                // 同步监听器：显式声明泛型，避免类型推断失败
//                .removalListener((RemovalListener<String, String>) notification -> {
//                    String key = notification.getKey();
//                    RemovalCause cause = notification.getCause();
//
//                    // 区分两种核心事件：过期失效 vs 手动清除
//                    if (cause == RemovalCause.EXPIRED) {
//                        // 缓存过期失效的业务逻辑
//                        System.out.printf("[事件触发] 缓存过期失效 - 键：%s，原值：%s%n", key, notification.getValue());
//                        cacheKeyIndex.delete(key);
//                    } else if (cause == RemovalCause.EXPLICIT) {
//                        // 缓存手动清除的业务逻辑
//                        System.out.printf("[事件触发] 缓存手动清除 - 键：%s，原值：%s%n", key, notification.getValue());
//                        cacheKeyIndex.delete(key);
//                    }
//                    // 如需监听其他场景（如 GC 回收、替换），可添加更多 else if
//                })
//                .build(new CacheLoader<String, String>() {
//                    @Override
//                    public String load(String key) {
//                        System.out.printf("[缓存加载] 键：%s，加载默认值%n", key);
//                        cacheKeyIndex.insert(key);
//                        return "Java8-" + key;
//                    }
//                });
//
//        // 3. 测试用例：验证两种事件
////        System.out.println("=== 测试1：缓存过期失效（EXPIRED）===");
////        cache.get("key1"); // 首次加载缓存
////        Thread.sleep(6000); // 等待6秒（超过5秒过期时间）
////        cache.get("key1"); // 再次访问，触发过期失效事件，然后重新加载
//
//        cache.get("key2"); // 先加载缓存
//        cache.get("key3"); // 先加载缓存
//        cache.invalidateAll(Lists.newArrayList("key2", "key3"));
//
//        System.out.println("1111");
//    }


}
