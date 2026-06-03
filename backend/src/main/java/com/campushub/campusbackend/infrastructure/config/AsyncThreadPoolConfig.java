package com.campushub.campusbackend.infrastructure.config;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

/**
 * 异步任务线程池配置。
 * <p>
 * 将所有异步线程池配置集中管理，支持通过 application.yml 动态配置参数，
 * 便于后续扩展更多线程池或调优性能参数。
 * <p>
 * 配置示例（application.yml）：
 * <pre>
 * async:
 *   thread-pool:
 *     view-count:
 *       core-pool-size: 2
 *       max-pool-size: 4
 *       queue-capacity: 100
 * </pre>
 */
@Configuration
@EnableAsync
@EnableConfigurationProperties(AsyncThreadPoolProperties.class)
public class AsyncThreadPoolConfig {

    private final AsyncThreadPoolProperties properties;

    public AsyncThreadPoolConfig(AsyncThreadPoolProperties properties) {
        this.properties = properties;
    }

    /**
     * 浏览量更新线程池。
     * <p>
     * 用于异步更新内容浏览量，降低 GET detail 接口延迟。
     * 拒绝策略：CallerRunsPolicy（队列满时降级为同步执行，保证不丢失任务）。
     */
    @Bean(name = "viewCountExecutor")
    public Executor viewCountExecutor() {
        return createExecutor(
            properties.getThreadPool().getViewCount(),
            "view-count-"
        );
    }

    /**
     * 创建线程池执行器的通用方法。
     *
     * @param config 线程池配置
     * @param threadNamePrefix 线程名前缀
     * @return 配置好的线程池执行器
     */
    private Executor createExecutor(AsyncThreadPoolProperties.ThreadPoolConfig config, String threadNamePrefix) {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(config.getCorePoolSize());
        executor.setMaxPoolSize(config.getMaxPoolSize());
        executor.setQueueCapacity(config.getQueueCapacity());
        executor.setThreadNamePrefix(threadNamePrefix);
        executor.setWaitForTasksToCompleteOnShutdown(config.isWaitForTasksToCompleteOnShutdown());
        executor.setAwaitTerminationSeconds(config.getAwaitTerminationSeconds());
        
        // 拒绝策略：队列满时，在主线程中同步执行任务，保证不丢失
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        
        executor.initialize();
        return executor;
    }
}
