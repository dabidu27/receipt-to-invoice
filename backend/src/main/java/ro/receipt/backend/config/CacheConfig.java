package ro.receipt.backend.config;

import com.github.benmanes.caffeine.cache.Caffeine;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCache;
import org.springframework.cache.support.SimpleCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;
import java.util.List;

//Manually configure the cache, to build 2 different caches
//By default, every cache will use the properties defined in application.properties
//In invoicePdfs we store byte arrays, which are larger, so we need to store fewer of them to not use to much RAM
//So we manually build them to set different properties for each cache
//This Bean will be insert for @Cacheable and @CacheEvict annotated methods
@Configuration
public class CacheConfig {

    @Bean
    public CacheManager cacheManager(){

        SimpleCacheManager manager = new SimpleCacheManager();
        manager.setCaches(List.of(
                new CaffeineCache("invoiceSummaries", Caffeine.newBuilder().maximumSize(1000).expireAfterWrite(Duration.ofHours(12)).build()),
                new CaffeineCache("invoicePdfs", Caffeine.newBuilder().maximumSize(100).expireAfterWrite(Duration.ofHours(12)).build()),
                //And we also had the anaf cache
                new CaffeineCache("anafFirms", Caffeine.newBuilder().maximumSize(1000).expireAfterWrite(Duration.ofHours(12)).build()))
        );

        return manager;
    }

}
