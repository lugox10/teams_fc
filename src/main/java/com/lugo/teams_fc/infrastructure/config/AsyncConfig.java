package com.lugo.teams_fc.infrastructure.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.context.annotation.Bean;
import java.util.concurrent.Executor;

@Configuration
@EnableAsync
public class AsyncConfig {

    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);  // Hilos mínimos
        executor.setMaxPoolSize(5);   // Hilos máximos
        executor.setQueueCapacity(100); // Cola para tareas en espera
        executor.setThreadNamePrefix("Async-");
        executor.initialize();
        return executor;
    }
}