package com.campushub.campusbackend.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.NestedConfigurationProperty;

/**
 * 异步线程池配置属性。
 * <p>
 * 从 application.yml 中读取所有线程池配置参数，支持动态调整。
 * <p>
 * 配置示例：
 * <pre>
 * async:
 *   thread-pool:
 *     view-count:
 *       core-pool-size: 2
 *       max-pool-size: 4
 *       queue-capacity: 100
 *       wait-for-tasks-to-complete-on-shutdown: true
 *       await-termination-seconds: 60
 * </pre>
 */
@ConfigurationProperties(prefix = "async")
public class AsyncThreadPoolProperties {

    private ThreadPool threadPool = new ThreadPool();

    public ThreadPool getThreadPool() {
        return threadPool;
    }

    public void setThreadPool(ThreadPool threadPool) {
        this.threadPool = threadPool;
    }

    /**
     * 线程池配置容器。
     */
    public static class ThreadPool {
        @NestedConfigurationProperty
        private ThreadPoolConfig viewCount = new ThreadPoolConfig();

        public ThreadPoolConfig getViewCount() {
            return viewCount;
        }

        public void setViewCount(ThreadPoolConfig viewCount) {
            this.viewCount = viewCount;
        }
    }

    /**
     * 单个线程池的配置参数。
     */
    public static class ThreadPoolConfig {
        /**
         * 核心线程数。
         */
        private int corePoolSize = 2;

        /**
         * 最大线程数。
         */
        private int maxPoolSize = 4;

        /**
         * 队列容量。
         */
        private int queueCapacity = 100;

        /**
         * 是否在 Spring 容器关闭时等待所有任务完成。
         */
        private boolean waitForTasksToCompleteOnShutdown = true;

        /**
         * 等待任务完成的最大时间（秒）。
         */
        private int awaitTerminationSeconds = 60;

        public int getCorePoolSize() {
            return corePoolSize;
        }

        public void setCorePoolSize(int corePoolSize) {
            this.corePoolSize = corePoolSize;
        }

        public int getMaxPoolSize() {
            return maxPoolSize;
        }

        public void setMaxPoolSize(int maxPoolSize) {
            this.maxPoolSize = maxPoolSize;
        }

        public int getQueueCapacity() {
            return queueCapacity;
        }

        public void setQueueCapacity(int queueCapacity) {
            this.queueCapacity = queueCapacity;
        }

        public boolean isWaitForTasksToCompleteOnShutdown() {
            return waitForTasksToCompleteOnShutdown;
        }

        public void setWaitForTasksToCompleteOnShutdown(boolean waitForTasksToCompleteOnShutdown) {
            this.waitForTasksToCompleteOnShutdown = waitForTasksToCompleteOnShutdown;
        }

        public int getAwaitTerminationSeconds() {
            return awaitTerminationSeconds;
        }

        public void setAwaitTerminationSeconds(int awaitTerminationSeconds) {
            this.awaitTerminationSeconds = awaitTerminationSeconds;
        }
    }
}
