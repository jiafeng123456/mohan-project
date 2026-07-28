package com.example.mohanproject.infrastructure.pool;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.RejectedExecutionHandler;
import java.util.concurrent.ThreadPoolExecutor;


/**
 * Date: 2021/5/23
 * <p>
 * Description: 任务拒绝策略
 *
 * @author liuWangjie
 * @author zikai
 */
@Slf4j
public class TaskDiscardPolicy implements RejectedExecutionHandler {

    @Override
    public void rejectedExecution(Runnable r, ThreadPoolExecutor executor) {
        log.error("runnable:{},completedTaskCount:{},activeCount:{},taskCount:{}",
                r.toString(),
                executor.getCompletedTaskCount(),
                executor.getActiveCount(),
                executor.getTaskCount());
    }
}