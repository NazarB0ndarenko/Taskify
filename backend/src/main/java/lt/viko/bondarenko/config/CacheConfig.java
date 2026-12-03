package lt.viko.bondarenko.config;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import lombok.extern.slf4j.Slf4j;
import lt.viko.bondarenko.dto.project.response.ProjectStatisticsDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.Cache;
import org.springframework.cache.annotation.CachingConfigurer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.interceptor.CacheErrorHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext.SerializationPair;

import java.time.Duration;

/**
 * Redis-backed Spring Cache. Only the project statistics are cached ({@link #PROJECT_STATISTICS}, keyed by
 * project id). Entries are evicted when the project's tasks or members change and expire after a TTL anyway,
 * because "overdue" depends on the clock.
 * <p>
 * Caching runs outside the transaction advice, so a cache hit does not open a database transaction. When Redis
 * is unavailable the error is logged and the value is computed as if there were no cache.
 */
@Slf4j
@Configuration
@EnableCaching(order = Ordered.HIGHEST_PRECEDENCE)
public class CacheConfig implements CachingConfigurer {

    public static final String PROJECT_STATISTICS = "projectStatistics";

    @Bean
    RedisCacheManagerBuilderCustomizer projectStatisticsCache(
            @Value("${app.cache.project-statistics-ttl:5m}") Duration ttl) {
        return builder -> builder.withCacheConfiguration(PROJECT_STATISTICS,
                RedisCacheConfiguration.defaultCacheConfig()
                        .entryTtl(ttl)
                        .disableCachingNullValues()
                        .serializeValuesWith(SerializationPair.fromSerializer(statisticsSerializer())));
    }

    /**
     * Stores the DTO as plain JSON for exactly this type (no class names in Redis), so unknown fields from an
     * older or newer version are ignored instead of failing.
     */
    public static Jackson2JsonRedisSerializer<ProjectStatisticsDto> statisticsSerializer() {
        ObjectMapper mapper = JsonMapper.builder()
                .addModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS)
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
        return new Jackson2JsonRedisSerializer<>(mapper, ProjectStatisticsDto.class);
    }

    @Override
    public CacheErrorHandler errorHandler() {
        return new CacheErrorHandler() {
            @Override
            public void handleCacheGetError(RuntimeException e, Cache cache, Object key) {
                log.warn("Cache '{}' read failed for key {}, computing without cache: {}", cache.getName(), key,
                        e.getMessage());
            }

            @Override
            public void handleCachePutError(RuntimeException e, Cache cache, Object key, Object value) {
                log.warn("Cache '{}' write failed for key {}: {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCacheEvictError(RuntimeException e, Cache cache, Object key) {
                log.warn("Cache '{}' evict failed for key {}: {}", cache.getName(), key, e.getMessage());
            }

            @Override
            public void handleCacheClearError(RuntimeException e, Cache cache) {
                log.warn("Cache '{}' clear failed: {}", cache.getName(), e.getMessage());
            }
        };
    }
}
