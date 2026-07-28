package com.example.mohanproject.infrastructure.utils;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONReader;
import com.alibaba.fastjson2.TypeReference;
import lombok.extern.slf4j.Slf4j;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Date: 2023/7/17
 * <p>
 * Description: json工具
 *
 * @author 绿竹
 */
@Slf4j(topic = "[marvel-merchant-sass]-JsonUtil")
public class JsonUtil {


    private JsonUtil() {
    }

    public static String toJson(Object obj) {
        if (Objects.isNull(obj)){
            return null;
        }
        try {
            return JSON.toJSONString(obj);
        } catch (Exception e) {
            log.error("JsonUtil.toJson error:{}", obj.toString(), e);
            throw new RuntimeException("json解析错误");
        }
    }


    public static <T> T toObject(String json, Class<T> clazz) {
        try {
            return JSON.parseObject(json, clazz);
        } catch (Exception e) {
            log.error("JsonUtil.fromJson error:{}", json, e);
            throw new RuntimeException("json解析错误");
        }
    }


    public static <T> T toObject(String json, Class<T> clazz, JSONReader.Feature... features) {
        try {
            return JSON.parseObject(json, clazz, features);
        } catch (Exception e) {
            log.error("JsonUtil.fromJson error:{}", json, e);
            throw new RuntimeException("json解析错误");
        }
    }

    public static <K, V> Map<K, V> toMap(String json) {
        try {
            return JSON.parseObject(json, new TypeReference<HashMap<K, V>>() {
            });
        } catch (Exception e) {
            log.error("JsonUtil.fromJson error:{}", json, e);
            throw new RuntimeException("json解析错误");
        }
    }


    public static <T> List<T> toList(String json, Class<T> clazz) {
        try {
            return JSON.parseArray(json, clazz);
        } catch (Exception e) {
            log.error("JsonUtil.toList error:{}", json, e);
            throw new RuntimeException("json解析错误");
        }
    }

}
