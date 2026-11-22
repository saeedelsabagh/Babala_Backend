package com.babala.backend.config;
import org.springframework.context.annotation.*;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
@Configuration
public class AccountMailConfig {
 @Bean("accountMailExecutor") public ThreadPoolTaskExecutor accountMailExecutor() {
  var executor=new ThreadPoolTaskExecutor();executor.setCorePoolSize(2);executor.setMaxPoolSize(2);executor.setQueueCapacity(50);executor.setThreadNamePrefix("account-mail-");return executor;
 }
}
