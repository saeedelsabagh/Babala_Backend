package com.babala.backend.config;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.cache.transaction.TransactionAwareCacheManagerProxy;
import org.springframework.context.annotation.*;
import java.time.Duration;
@Configuration @EnableCaching
public class CacheConfig {
    @Bean CacheManager cacheManager() {
        var manager=new CaffeineCacheManager("merchantSettings","categories");
        manager.setCaffeine(Caffeine.newBuilder().maximumSize(1000).expireAfterWrite(Duration.ofMinutes(5)));
        // Invalidate only after a successful commit; never cache mutable JPA entities.
        return new TransactionAwareCacheManagerProxy(manager);
    }
}
