package com.jodev.userservice.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableCaching
public class CacheConfig {

    private static final String USER_LIST_CACHE = "userListCache";
    private static final String USER_FILTER_CACHE = "userFilterCache";

    @Value("${cache.user-list.max-size:1000}")
    private int userListCacheMaxSize;

    @Value("${cache.user-list.expire-after-write:30}")
    private int userListCacheExpireAfterWrite;

    @Value("${cache.user-filter.max-size:500}")
    private int userFilterCacheMaxSize;

    @Value("${cache.user-filter.expire-after-write:15}")
    private int userFilterCacheExpireAfterWrite;

    @Bean
    public CacheManager cacheManager() {
        SimpleCacheManager cacheManager = new SimpleCacheManager();
        cacheManager.setCaches(List.of(
            buildCache(USER_LIST_CACHE, userListCacheMaxSize, userListCacheExpireAfterWrite),
            buildCache(USER_FILTER_CACHE, userFilterCacheMaxSize, userFilterCacheExpireAfterWrite)
        ));
        return cacheManager;
    }

    private CaffeineCache buildCache(String name, int maxSize, int expireAfterWrite) {
        return new CaffeineCache(name, Caffeine.newBuilder()
            .maximumSize(maxSize)
            .expireAfterWrite(Duration.ofMinutes(expireAfterWrite))
            .recordStats()
            .build());
    }
}