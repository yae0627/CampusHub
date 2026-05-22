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

    @Bean(destroyMethod = "shutdown") // 💡 确保 Tomcat 关闭时，线程池能够优雅退出，不留僵尸线程
    public ScheduledExecutorService orderTimeoutScheduler() {
        // 创建一个核心线程数为 4 的可调度线程池，并定制线程命名格式
        return Executors.newScheduledThreadPool(4, runnable -> {
            Thread thread = new Thread(runnable);
            thread.setName("campushub-timeout-worker-");
            thread.setDaemon(true); // 设为守护线程
            return thread;
        });
    }
}