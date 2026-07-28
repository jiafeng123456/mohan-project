package com.example.mohanproject.infrastructure.pool;

import com.google.common.util.concurrent.*;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.*;

@SuppressWarnings("all")
@Slf4j
public enum ThreadPoolManager {
    // 360异步逻辑线程池
    ITEM_INSPECTION_START_PROCESS(1, 6, 5, 100, "item_360_start"),
    // 360商品处理线程池
    ITEM_INSPECTION_PROCESS(3, 6, 5, 2500, "item_360_inspection"),
    // 360打标线程池
    ITEM_INSPECTION_TAGGING_PROCESS(3, 6, 5, 2500, "item_360_inspection_tagging", new ThreadPoolExecutor.CallerRunsPolicy()),
    // 查询线程池
    QUERY(8, 20, 60, 50, "query_threadPool"),
    ;

    private final ThreadPoolExecutor threadPool;

    ListeningExecutorService coreExecutorService;

    /**
     * 构建线程池
     *
     * @param coreSize  核心线程数
     * @param maxSize   最大线程数
     * @param aliveTime 最大存活多少秒
     * @param queueSize 队列大小
     * @param name      线程名称
     */
    ThreadPoolManager(int coreSize, int maxSize, int aliveTime, int queueSize, String name) {
        threadPool = new ThreadPoolExecutor(coreSize, maxSize, aliveTime, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(queueSize),
                new TaskThreadFactory(name),
                new TaskDiscardPolicy()
        );
        coreExecutorService = MoreExecutors.listeningDecorator(threadPool);
    }

    /**
     * 构建线程池
     *
     * @param coreSize  核心线程数
     * @param maxSize   最大线程数
     * @param aliveTime 最大存活多少秒
     * @param queueSize 队列大小
     * @param name      线程名称
     */
    ThreadPoolManager(int coreSize, int maxSize, int aliveTime, int queueSize, String name, RejectedExecutionHandler rejectedExecutionHandler) {
        threadPool = new ThreadPoolExecutor(coreSize, maxSize, aliveTime, TimeUnit.SECONDS,
                new ArrayBlockingQueue<>(queueSize),
                new TaskThreadFactory(name),
                rejectedExecutionHandler
        );
        coreExecutorService = MoreExecutors.listeningDecorator(threadPool);
    }

    /**
     * 手动向线程池中添加可返回任务
     *
     * @param task 任务
     * @param <T>  返回类型
     * @return 返回结果Future
     */
    public <T> ListenableFuture<T> submitTask(Callable<T> task) {
        return coreExecutorService.submit(task);
    }

    /**
     * 手动向线程池中添加可返回任务
     *
     * @param task 任务
     */
    public void executeTask(Runnable task) {
        coreExecutorService.execute(task);
    }

    public ThreadPoolExecutor getThreadPool() {
        return threadPool;
    }

    /**
     * 提供基于Guava的线程回调函数注册机制的方法
     *
     * @param task     执行task
     * @param callable 需要注册的回调函数
     * @param <T>      范型参数
     */
    public <T> void callBack(Callable<T> task, FutureCallback<T> callable) {
        ListenableFuture<T> future = this.submitTask(task);
        Futures.addCallback(future, callable, threadPool);
    }


}
