package com.picture.picturebacked.config;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.stereotype.Component;

import java.time.Duration;

@Component
public class CaffeineConfig {

    /**
     * 创建本地缓存
     * @return
     */
    public Cache<String, String> createLocalCaffeineCache() {

        return Caffeine.newBuilder()
                .maximumSize(1000L)
                .expireAfterWrite(Duration.ofMinutes(5))
                .build();
    }
}
