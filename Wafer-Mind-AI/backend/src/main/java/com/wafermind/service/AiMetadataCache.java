package com.wafermind.service;

import com.wafermind.ai.AiClient;
import com.wafermind.ai.AiUnavailableException;
import com.wafermind.util.Json;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;

@Service
public class AiMetadataCache {
    private static final Logger log = LoggerFactory.getLogger(AiMetadataCache.class);
    private static final String KEY = "wafermind:ai:models";

    private final StringRedisTemplate redis;
    private final AiClient aiClient;
    private final Json json;

    public AiMetadataCache(StringRedisTemplate redis, AiClient aiClient, Json json) {
        this.redis = redis;
        this.aiClient = aiClient;
        this.json = json;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> models() {
        try {
            String cached = redis.opsForValue().get(KEY);
            if (cached != null) {
                return json.convert(json.parse(cached), Map.class);
            }
        } catch (Exception e) {
            log.debug("Redis cache unavailable for AI models: {}", e.getMessage());
        }
        try {
            Map<String, Object> models = aiClient.models();
            try {
                redis.opsForValue().set(KEY, json.write(models), Duration.ofSeconds(60));
            } catch (Exception e) {
                log.debug("Redis cache write skipped: {}", e.getMessage());
            }
            return models;
        } catch (AiUnavailableException e) {
            return Map.of("models", java.util.List.of(), "status", "unavailable", "message", e.getMessage());
        }
    }
}
