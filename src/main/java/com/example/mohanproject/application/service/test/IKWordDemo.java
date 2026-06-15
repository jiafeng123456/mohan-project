package com.example.mohanproject.application.service.test;

import com.google.common.collect.Sets;
import org.springframework.util.CollectionUtils;

import java.util.*;

public class IKWordDemo {


    public static void main(String[] args) {
        Set<String> instanceGroupFinalA = Sets.newHashSet("ZJGZP");
        Set<String> instanceGroupFinalB = Sets.newHashSet("ZJGZP");
        Set<String> instanceGroupFinalC = Sets.newHashSet("ZJGZP");

        Set<String> targetIndexCodes = calculateIntersection(instanceGroupFinalA, instanceGroupFinalB, instanceGroupFinalC);
        System.out.println(targetIndexCodes.toString());
    }

    @SafeVarargs
    public static <T> Set<T> calculateIntersection(Collection<T>... collections) {
        // 1. 第一步：过滤掉null或空的集合
        List<Collection<T>> validCollections = new ArrayList<>();
        if (collections != null) {
            for (Collection<T> coll : collections) {
                // 排除null 或 空集合（isEmpty()为true）
                if (coll != null && !coll.isEmpty()) {
                    validCollections.add(coll);
                }
            }
        }

        // 2. 处理过滤后的结果
        Set<T> intersection = new HashSet<>();
        int validCount = validCollections.size();

        // 2.1 无有效集合 → 返回空Set
        if (validCount == 0) {
            return intersection;
        }

        // 2.2 仅1个有效集合 → 返回该集合的副本（避免外部修改原集合）
        if (validCount == 1) {
            intersection.addAll(validCollections.get(0));
            return intersection;
        }

        // 2.3 多个有效集合 → 依次取交集
        // 以第一个集合为初始交集
        intersection.addAll(validCollections.get(0));
        // 遍历剩余集合，逐步求交集
        for (int i = 1; i < validCount; i++) {
            Collection<T> currentColl = validCollections.get(i);
            // 保留同时存在于intersection和currentColl中的元素
            intersection.retainAll(currentColl);
            // 提前终止：如果交集已空，无需继续计算
            if (intersection.isEmpty()) {
                break;
            }
        }

        return intersection;
    }

    private static Set<String> collectionsIntersection(Set<String> result, Set<String> others) {
        if (CollectionUtils.isEmpty(others)) {
            return result;
        }
        if (CollectionUtils.isEmpty(result)) {
            return others;
        }
        return Sets.newHashSet(Sets.intersection(result, others));
    }
}
