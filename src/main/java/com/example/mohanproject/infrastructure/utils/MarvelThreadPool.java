package com.example.mohanproject.infrastructure.utils;

import com.google.common.base.Throwables;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.annotation.PreDestroy;
import java.util.Objects;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * <p>
 * Description:
 * </p>
 *
 * @author 白起 Created on 19/5/7 上午11:22.
 * <p>
 * Copyright (c) 2019 政采云有限公司
 * </p>
 */
@Slf4j
public class MarvelThreadPool extends ThreadPoolExecutor {

    /**
     * The minimum priority that a thread can have.
     */
    public static final int MIN_PRIORITY = 1;
    /**
     * The default priority that is assigned to a thread.
     */
    public static final int NORM_PRIORITY = 5;
    /**
     * The maximum priority that a thread can have.
     */
    public static final int MAX_PRIORITY = 10;
    private static final AtomicInteger threadNum = new AtomicInteger(1);
    /**
     * 核心线程池大小
     */
    private static int corePoolSize = 10;
    /**
     * 最大20
     */
    private static int maximumPoolSize = 50;
    /**
     * 线程空闲存活时间(s)
     */
    private static long keepAliveTime = 5L;
    /**
     * 线程池任务队列长度
     */
    private static int queueLength = 1000;
    //    private static DistributionThreadPool INSTANCE = new DistributionThreadPool();
    private static volatile MarvelThreadPool INSTANCE;
    private static ThreadLocal<Integer> priorityThreadLocal = new ThreadLocal<>();

    private MarvelThreadPool() {
        super(corePoolSize, maximumPoolSize, keepAliveTime, TimeUnit.SECONDS, new LinkedBlockingDeque<>(queueLength),
            r -> {
                Thread thread = new Thread(r);
                thread
                    .setPriority(Objects.isNull(priorityThreadLocal.get()) ? NORM_PRIORITY : priorityThreadLocal.get());
                thread.setName(String.format("marvel异步线程池%d - %s - %d",
                    thread.getPriority(), Thread.currentThread().getName(), threadNum.getAndDecrement()));
                return thread;
            }, new MarvelRewriteCallerRunsPolicy());
    }

    public static MarvelThreadPool getPriorityInstance(int priority) {
        synchronized (MarvelThreadPool.class) {
            priorityThreadLocal.remove();
            if (priority > MAX_PRIORITY) {
                priority = MAX_PRIORITY;
            }
            if (priority < MIN_PRIORITY) {
                priority = MIN_PRIORITY;
            }
            priorityThreadLocal.set(priority);
        }
        return getInstance();
    }

    public static MarvelThreadPool getInstance() {
        MarvelThreadPool result = INSTANCE;
        if (null == result) {
            synchronized (MarvelThreadPool.class) {
                result = INSTANCE;
                if (null == result) {
                    INSTANCE = result = new MarvelThreadPool();
                }
            }
        }
        return result;
    }

    @Override
    public Future<?> submit(Runnable task) {
        try {
            // traceId显示传入
            return super.submit(() -> {
                try {
                    task.run();
                } catch (Exception e) {
                    log.warn("[DistributionThreadPool-Error], cause:{}",
                        Throwables.getStackTraceAsString(e));
                    throw e;
                } finally {
                }
            });
        } catch (Exception e) {
            log.warn("[DistributionThreadPool-Error], cause:{}",
                Throwables.getStackTraceAsString(e));
            return super.submit(task);
        }
    }

    @Override
    protected void beforeExecute(Thread t, Runnable r) {
        /**
         * 线程池需要执行的任务数
         */
        long taskCount = getTaskCount();
        /**
         * 线程池在运行过程中已完成的任务数
         */
        long completedTaskCount = getCompletedTaskCount();
        /**
         * 曾经创建过的最大线程数
         */
        long largestPoolSize = getLargestPoolSize();
        /**
         * 线程池里的线程数量
         */
        long poolSize = getPoolSize();
        /**
         * 线程池里活跃的线程数量
         */
        long activeCount = getActiveCount();

        int waitingQueueSize = getQueue().size();

        log.info("async-executor monitor. taskCount:{}, completedTaskCount:{}, largestPoolSize:{}, poolSize:{}, "
                + "activeCount:{}, waitingQueueSize:{}",
            taskCount, completedTaskCount, largestPoolSize, poolSize, activeCount, waitingQueueSize);
        super.beforeExecute(t, r);
    }

    @Override
    protected void afterExecute(Runnable r, Throwable t) {
        super.afterExecute(r, t);
        if (t != null) {
            log.error("[DistributionThreadPool-Error]异步线程执行发生异常", t);
        }
    }


    @Override
    @PreDestroy
    protected void terminated() {
        super.terminated();
        log.info("线程池已完成的任务数量:{},线程池曾经创建过的最大线程数量:{},线程池中的线程数量:{},线程池中活动的线程数量:{}", getCompletedTaskCount(),
            getLargestPoolSize(), getPoolSize(), getActiveCount());
    }

    /**
     * 线程池已经无法处理,重写饱和策略,跟CallerRunsPolicy一样,超出后需要调用者自己的线程处理,多了记录日志
     */
    @Component
    private static class MarvelRewriteCallerRunsPolicy implements RejectedExecutionHandler {

        @Override
        public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
            log.info("线程池需要处理的任务已经超过任务队列长度,需要当前的工作线程自行处理当前任务");
            if (!executor.isShutdown()) {
                r.run();
            }
        }
    }
}
