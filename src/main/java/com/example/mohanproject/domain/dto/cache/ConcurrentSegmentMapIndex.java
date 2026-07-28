package com.example.mohanproject.domain.dto.cache;

import org.apache.commons.lang3.StringUtils;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.stream.Collectors;

/**
 * @author 墨寒
 * @email:technical@cai-inc.com
 * @create 2025-11-17 13:54:04
 * @description: 缓存Key分段存储索引
 */
public class ConcurrentSegmentMapIndex {
    /**
     * 常量配置
     */
    public static final String WILDCARD = "*";
    /**
     * 存储完整Key的标识
     */
    private static final String KEYS = "_keys";
    /**
     * 防止递归溢出
     */
    private static final int MAX_RECURSION_DEPTH = 10;
    /**
     * 防止超长Key
     */
    private static final int MAX_KEY_LENGTH = 512;
    /**
     * 默认分隔符":"
     */
    public static final String DEFAULT_SEPARATOR = ":";

    /**
     * 空字符串 占位符
     */
    public static final String DEFAULT_PLACEHOLDER = "_";

    /**
     * 核心成员（无额外锁）
     */
    private final ConcurrentHashMap<String, Object> rootMap = new ConcurrentHashMap<>();

    /**
     * 分隔符
     */
    private final String separator;

    /**
     * 构造方法
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:04:32
     * @description 构造方法 带分隔符
     *
     * @return
     */
    public ConcurrentSegmentMapIndex(String separator) {
        if (!validateSeparator(separator)){
            separator = DEFAULT_SEPARATOR;
        }
        this.separator = separator;
    }

    /**
     * 基础校验
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:05:05
     * @description 基础校验
     * @return
     */
    private Boolean validateSeparator(String separator) {
        if (separator == null || separator.trim().isEmpty()) {
            return Boolean.FALSE;
        }
        if (separator.contains(WILDCARD) || KEYS.equals(separator)) {
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }

    /**
     * key 校验
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:06:04
     * @param key
     * @description key 校验
     * @return Boolean
     */
    private Boolean validateKey(String key) {
        if (key == null || StringUtils.isBlank(key)) {
            return Boolean.FALSE;
        }
        if (key.length() > MAX_KEY_LENGTH) {
            return Boolean.FALSE;
        }
        return Boolean.TRUE;
    }

    /**
     * 幂等插入操作
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:06:36
     * @description 幂等插入操作
     * @param key
     * @return Boolean
     */
    public Boolean insert(String key) {
        if (!validateKey(key)){
            return Boolean.FALSE;
        }
        String trimmedKey = key.trim();
        String[] segments = splitKey(trimmedKey);

        if (segments.length == 0) {
            return Boolean.FALSE;
        }

        ConcurrentHashMap<String, Object> currentMap = rootMap;
        for (int i = 0; i < segments.length; i++) {
            String segmentKey = segments[i];

            // 确保当前层级存在
            currentMap.putIfAbsent(segmentKey, new ConcurrentHashMap<>());
            Object nextObj = currentMap.get(segmentKey);
            if (!(nextObj instanceof ConcurrentHashMap)) {
                return false;
            }
            currentMap = (ConcurrentHashMap<String, Object>) nextObj;

            // 最后一层：添加完整Key（幂等）
            if (i == segments.length - 1) {
                Set<String> keySet = (Set<String>) currentMap.computeIfAbsent(KEYS, k -> new ConcurrentSkipListSet<>());
                boolean isNew = keySet.add(trimmedKey);
                return isNew;
            }
        }
        return false;
    }

    /**
     * 批量插入
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:07:08
     * @description 批量插入
     * @param keys
     * @return Map<String, Boolean>
     */
    public Map<String, Boolean> batchInsert(Set<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return Collections.emptyMap();
        }
        keys = keys.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        Map<String, Boolean> result = new ConcurrentHashMap<>(keys.size());
        for (String key : keys) {
            if (!validateKey(key)){
                continue;
            }
            try {
                result.put(key, insert(key));
            } catch (IllegalArgumentException e) {
                result.put(key, false);
            }
        }
        return result;
    }

    // ==================== 2. 删除操作 ====================
    /**
     * 删除操作
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:07:39
     * @description 删除操作
     * @param key
     * @return Boolean
     */
    public Boolean delete(String key) {
        if (!validateKey(key)){
            return Boolean.FALSE;
        }
        String trimmedKey = key.trim();
        String[] segments = splitKey(trimmedKey);

        List<ConcurrentHashMap<String, Object>> parentMaps = new ArrayList<>();
        List<String> segmentPath = new ArrayList<>();
        ConcurrentHashMap<String, Object> currentMap = rootMap;
        boolean exists = true;

        for (String segmentKey : segments) {
            parentMaps.add(currentMap);
            segmentPath.add(segmentKey);

            Object nextObj = currentMap.get(segmentKey);
            if (!(nextObj instanceof ConcurrentHashMap)) {
                exists = false;
                break;
            }
            currentMap = (ConcurrentHashMap<String, Object>) nextObj;
        }

        if (exists) {
            Set<String> keySet = (Set<String>) currentMap.get(KEYS);
            if (keySet != null && keySet.remove(trimmedKey)) {
                if (keySet.isEmpty()) {
                    currentMap.remove(KEYS);
                }
                cleanEmptyLevels(parentMaps, segmentPath);
                return true;
            }
        }
        return false;
    }

    /**
     * 批量删除
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:08:14
     * @description 批量删除
     * @param keys
     * @return Map<String, Boolean>
     */
    public Map<String, Boolean> batchDelete(Collection<String> keys) {
        if (keys == null || keys.isEmpty()) {
            return Collections.emptyMap();
        }

        Map<String, Boolean> resultMap = new ConcurrentHashMap<>(keys.size());
        for (String key : keys) {
            try {
                boolean deleteSuccess = delete(key.trim());
                resultMap.put(key, deleteSuccess);
            } catch (Exception e) {
                resultMap.put(key, false);
            }
        }

        long successCount = resultMap.values().stream().filter(Boolean::booleanValue).count();
        return resultMap;
    }

    /**
     * 根据前缀 批量删除
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:09:18
     * @description 根据前缀 批量删除
     * @param prefix
     * @return Set<String>
     */
    public Set<String> batchDeleteByPrefix(String prefix) {
        if (prefix == null || prefix.trim().isEmpty()) {
            return Collections.emptySet();
        }
        if (WILDCARD.equals(prefix)){
            return Collections.emptySet();
        }
        String trimmedPrefix = prefix.trim();
        String[] prefixSegments = splitKey(trimmedPrefix);
        Set<String> matchedKeys = new CopyOnWriteArraySet<>();
        recursiveSearch(rootMap, prefixSegments, 0, matchedKeys);

        Set<String> deletedKeys = new CopyOnWriteArraySet<>();
        for (String key : matchedKeys) {
            if (delete(key)) {
                deletedKeys.add(key);
            }
        }
        return deletedKeys;
    }

    /**
     * 查询操作
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:09:58
     * @description 查询操作
     * @param prefix
     * @return Set<String>
     */
    public Set<String> fuzzySearch(String prefix) {
        if (prefix == null || prefix.trim().isEmpty()) {
            return Collections.emptySet();
        }
        String trimmedPrefix = prefix.trim();
        String[] prefixSegments = splitKey(trimmedPrefix);
        Set<String> result = new CopyOnWriteArraySet<>();

        recursiveSearch(rootMap, prefixSegments, 0, result);
        return result;
    }

    /**
     * key 是否存在
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:10:29
     * @description key 是否存在
     * @param key
     * @return
     */
    public Boolean exists(String key) {
        if (!validateKey(key)){
            return Boolean.FALSE;
        }
        String trimmedKey = key.trim();
        String[] segments = splitKey(trimmedKey);
        ConcurrentHashMap<String, Object> currentMap = rootMap;

        for (String segmentKey : segments) {
            Object nextObj = currentMap.get(segmentKey);
            if (!(nextObj instanceof ConcurrentHashMap)) {
                return false;
            }
            currentMap = (ConcurrentHashMap<String, Object>) nextObj;
        }

        Set<String> keySet = (Set<String>) currentMap.get(KEYS);
        return keySet != null && keySet.contains(trimmedKey);
    }

    /**
     * 获取所有key
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:12:18
     * @description 获取所有key
     * @return Set<String>
     */
    public Set<String> getAllKeys() {
        Set<String> allKeys = new CopyOnWriteArraySet<>();
        collectAllKeys(rootMap, allKeys, 0);
        return allKeys;
    }

    // ==================== 核心修复：Key拆分方法 ====================
    /**

     */
    /**
     * 拆分Key，仅保留有效非空词段
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:12:43
     * @description  拆分Key，仅保留有效非空词段
     * 示例：
     * - "user.1001.name" → ["user", "1001", "name"]
     * - "user..1001..name.." → ["user","_", "1001","_", "name"]
     * - ".user.1001.name." → ["_","user", "1001", "name","_"]
     * - "user" → ["user"]
     * @param key
     * @return String[]
     */
    public String[] splitKey(String key) {
        if (StringUtils.isEmpty(key)) {
            return null;
        }

        // 1. 按冒号分割，保留所有结果（包括首尾空串，不丢弃）
        String[] parts = StringUtils.splitByWholeSeparatorPreserveAllTokens(key, separator, -1);

        // 2. 遍历每个分割部分，将空串/多个空格替换为单个下划线
        for (int i = 0; i < parts.length; i++) {
            String part = parts[i];
            // 若为null/空串 → 直接替换为下划线；否则替换多个空格为单个下划线
            if (StringUtils.isBlank(part)) {
                parts[i] = DEFAULT_PLACEHOLDER;
            } else {
                // 替换多个连续空格为单个下划线（正则 \\s+ 匹配任意空白字符，+ 表示1个以上）
                parts[i] = part.replaceAll("\\s+", DEFAULT_PLACEHOLDER);
            }
        }

        return parts;
    }

    // ==================== 其他辅助方法 ====================
    /**
     * 词段级的通配符匹配
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:15:19
     * @description 词段级的通配符匹配
     * @return boolean
     */
    private boolean matches(String currentSegment, String querySegment) {
        if (WILDCARD.equals(querySegment)) {
            return true;
        } else if (querySegment.endsWith(WILDCARD)) {
            return currentSegment.startsWith(querySegment.substring(0, querySegment.length() - 1));
        } else if (querySegment.startsWith(WILDCARD)) {
            return currentSegment.endsWith(querySegment.substring(1));
        } else {
            return currentSegment.equals(querySegment);
        }
    }

    /**
     * 清除空层级
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:20:36
     * @description 清除空层级
     * @param parentMaps
     * @param segmentPath
     */
    private void cleanEmptyLevels(List<ConcurrentHashMap<String, Object>> parentMaps, List<String> segmentPath) {
        for (int i = parentMaps.size() - 1; i >= 0; i--) {
            ConcurrentHashMap<String, Object> parentMap = parentMaps.get(i);
            String segment = segmentPath.get(i);
            Object childObj = parentMap.get(segment);

            if (!(childObj instanceof ConcurrentHashMap)) {
                break;
            }
            ConcurrentHashMap<String, Object> childMap = (ConcurrentHashMap<String, Object>) childObj;

            if (childMap.isEmpty()) {
                parentMap.remove(segment);
            } else {
                break;
            }
        }
    }

    /**
     * 基于词段的递归式模糊查询
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 10:22:15
     * @description 基于词段的递归式模糊查询
     * @param currentMap
     * @param querySegments
     * @param index
     * @param result
     */
    private void recursiveSearch(ConcurrentHashMap<String, Object> currentMap, String[] querySegments, int index, Set<String> result) {
        if (index > MAX_RECURSION_DEPTH) {
            return;
        }
        if (index >= querySegments.length) {
            collectAllKeys(currentMap, result, index);
            return;
        }

        String querySeg = querySegments[index];
        for (Map.Entry<String, Object> entry : currentMap.entrySet()) {
            String currentSeg = entry.getKey();
            if (KEYS.equals(currentSeg)) {
                continue;
            }
            Object value = entry.getValue();
            if (value instanceof ConcurrentHashMap && matches(currentSeg, querySeg)) {
                recursiveSearch((ConcurrentHashMap<String, Object>) value, querySegments, index + 1, result);
            }
        }
    }


    private void collectAllKeys(ConcurrentHashMap<String, Object> currentMap, Set<String> result, int depth) {
        if (depth > MAX_RECURSION_DEPTH) {
            return;
        }
        Set<String> keySet = (Set<String>) currentMap.get(KEYS);
        if (keySet != null) {
            result.addAll(keySet);
        }
        for (Map.Entry<String, Object> entry : currentMap.entrySet()) {
            if (KEYS.equals(entry.getKey()) || !(entry.getValue() instanceof ConcurrentHashMap)) {
                continue;
            }
            collectAllKeys((ConcurrentHashMap<String, Object>) entry.getValue(), result, depth + 1);
        }
    }

    /**
     * 获取分隔符
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 13:49:10
     * @description 获取分隔符
     * @return String
     */
    public String getSeparator() {
        return separator;
    }

    /**
     * 获取分隔符
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 13:49:10
     * @description 获取分隔符
     * @return String
     */
    public String getDefaultPlaceholder() {
        return DEFAULT_PLACEHOLDER;
    }

    /**
     * 获取分隔符
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 13:49:10
     * @description 获取分隔符
     * @return String
     */
    public String getWildcard() {
        return WILDCARD;
    }

    /**
     * 清空key索引
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 13:49:22
     * @description 清空key索引
     * @return
     */
    public void clear() {
        rootMap.clear();
    }

    /**
     * 获取key 数量
     * @author 墨寒
     * @email technical@cai-inc.com
     * @create 2025-11-17 13:49:41
     * @description 获取key 数量
     * @return int
     */
    public int size() {
        return getAllKeys().size();
    }
}