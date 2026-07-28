package com.example.mohanproject.infrastructure.utils;

import com.google.common.collect.Lists;
import lombok.experimental.UtilityClass;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * 分批执行工具
 * <p>PartitionUtil.java</p>
 * <p>Date: 2018-11-27 15:44</p>
 *
 * @author <a href="mailto:zhangdeyuan@cai-inc.com">古德</a>
 * @version 1.0.0
 */
@UtilityClass
@Slf4j
public class PartitionUtil {

    /**
     * 分批次执行
     */
    public <T> void partition(final List<T> dataList, final int pageSize, final Consumer<List<T>> consumer) {
        partition(dataList, pageSize).forEach(consumer);
    }

    /**
     * 分批次执行(多线程异步执行, 每{@code pageSize}条数据一个线程执行)
     */
    public <T> void asyncPartition(final List<T> dataList, final int pageSize, final Consumer<List<T>> consumer,
        Integer priority) {
        partition(dataList, pageSize).forEach(x ->
            MarvelThreadPool.getPriorityInstance(priority).submit(() -> consumer.accept(x)));

    }

    /**
     * 分批次执行(多线程并发执行, 每{@code pageSize}条数据一个线程执行)
     */
    public <T> void syncPartition(final List<T> dataList, final int pageSize, final Consumer<List<T>> consumer) {
        List<FutureTask> tasks = Lists.newArrayList();
        if (dataList.size() <= pageSize) {
            consumer.accept(dataList);
            return;
        }
        partition(dataList, pageSize).forEach(x -> {
                FutureTask<Void> task = new FutureTask<>(() -> {
                    consumer.accept(x);
                    return null;
                });
                MarvelThreadPool.getInstance().submit(task);
                tasks.add(task);
            }
        );
        tasks.forEach(x -> {
            try {
                x.get();
            } catch (InterruptedException | ExecutionException e) {
                log.warn("{}", e.getMessage());
            }
        });
    }

    /**
     * 指定线程优先级分批次执行(多线程并发执行, 每{@code pageSize}条数据一个线程执行)
     */
    public <T> void syncPartition(final List<T> dataList, final int pageSize, final Consumer<List<T>> consumer,
        Integer priority) {
        if (dataList.size() <= pageSize) {
            consumer.accept(dataList);
            return;
        }
        List<FutureTask> tasks = Lists.newArrayList();
        partition(dataList, pageSize).forEach(x -> {
                FutureTask<Void> task = new FutureTask<>(() -> {
                    consumer.accept(x);
                    return null;
                });
            MarvelThreadPool.getPriorityInstance(priority).submit(task);
                tasks.add(task);
            }
        );
        tasks.forEach(x -> {
            try {
                x.get();
            } catch (InterruptedException | ExecutionException e) {
                log.warn("{}", e.getMessage());
            }
        });
    }
    /**
     * 分批次执行
     */
    public <T> void partition(final Set<T> dataList, final int pageSize, final Consumer<Set<T>> consumer) {
        partition(dataList, pageSize).forEach(consumer);
    }

    public <T> Stream<List<T>> partition(final List<T> dataList, final int pageSize) {
        return IntStream
            .range(0, CollectionUtils.size(dataList))
            .boxed()
            .filter(t -> t % pageSize == 0)
            .map(t -> dataList.stream().skip(t).limit(pageSize).collect(Collectors.toList()));
    }

    public <T> Stream<Set<T>> partition(final Set<T> dataList, final int pageSize) {
        return IntStream
            .range(0, CollectionUtils.size(dataList))
            .boxed()
            .filter(t -> t % pageSize == 0)
            .map(t -> dataList.stream().skip(t).limit(pageSize).collect(Collectors.toSet()));
    }
}
