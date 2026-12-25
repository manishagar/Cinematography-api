package com.cinematography.adminapi.cinematography.config;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableAsync
public class OtpAsyncConfig {

    @Value("${microservice.security.otp.async.core-pool-size:2}")
    private int corePoolSize;

    @Value("${microservice.security.otp.async.max-pool-size:4}")
    private int maxPoolSize;

    @Value("${microservice.security.otp.async.queue-capacity:50}")
    private int queueCapacity;

    @Value("${microservice.security.otp.async.keep-alive-seconds:60}")
    private int keepAliveSeconds;

    @Value("${microservice.security.otp.async.await-termination-seconds:30}")
    private int awaitTerminationSeconds;

    @Bean(name = "otpEmailExecutor")
    public Executor otpEmailExecutor() {

        ThreadPoolTaskExecutor executor =
                new ThreadPoolTaskExecutor();

        executor.setCorePoolSize(corePoolSize);

        executor.setMaxPoolSize(maxPoolSize);

        executor.setQueueCapacity(queueCapacity);

        executor.setKeepAliveSeconds(keepAliveSeconds);

        executor.setThreadNamePrefix("otp-email-");

        executor.setWaitForTasksToCompleteOnShutdown(true);

        executor.setAwaitTerminationSeconds(
                awaitTerminationSeconds);

        executor.setRejectedExecutionHandler(
                new ThreadPoolExecutor.AbortPolicy());

        executor.initialize();

        return executor;
    }
}