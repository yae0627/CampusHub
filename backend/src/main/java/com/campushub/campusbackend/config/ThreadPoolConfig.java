package com.campushub.campusbackend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

/**
 * 平台治理核心：全系统统一的并发延迟调度线程池
 */
@Configuration
public class ThreadPoolConfig {

    /**
     * 创建订单超时调度线程池。
     * <p>
     * 核心线程数为 4，线程以守护模式运行，确保应用关闭时优雅退出。
     *
     * @return 可调度线程池
     */
    @Bean(destroyMethod = "shutdown")
    public ScheduledExecutorService orderTimeoutScheduler() {
        return Executors.newScheduledThreadPool(4, runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("campushub-timeout-worker-");
            thread.setDaemon(true); // 设为守护线程
            return thread;
        });
    }
}