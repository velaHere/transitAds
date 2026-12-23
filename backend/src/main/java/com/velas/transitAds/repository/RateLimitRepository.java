package com.velas.transitAds.repository;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Repository;

import java.util.List;

@Slf4j
@Repository
public class RateLimitRepository {

    private static final RedisScript<Long> RATE_LIMIT_SCRIPT =
            RedisScript.of(new ClassPathResource("rate_limit.lua"), Long.class);

    private final RedisTemplate<String, String> template;

    @Autowired
    public RateLimitRepository(RedisTemplate<String, String> template) {
        this.template = template;
    }

    public long checkAndIncrement(String key, long limit, long windowSeconds) {
        return template.execute(
                RATE_LIMIT_SCRIPT,
                List.of(key),
                String.valueOf(limit),
                String.valueOf(windowSeconds)
        );
    }

    public void reset(String key) {
        template.delete(key);
    }
}
