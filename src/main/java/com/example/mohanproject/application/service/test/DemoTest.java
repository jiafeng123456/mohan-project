package com.example.mohanproject.application.service.test;

import com.google.common.collect.Lists;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class DemoTest {

    public static void main(String[] args) {
        List<String> filterQueries = Lists.newArrayList();
        Optional.ofNullable("").filter(StringUtils::hasText).ifPresent(
                t -> Optional.of(
                        a(t)
                                )
                        .ifPresent(filterQueries::add));

    }

    public static String a(String t){
        System.out.println(t);
        return t;
    }
}
