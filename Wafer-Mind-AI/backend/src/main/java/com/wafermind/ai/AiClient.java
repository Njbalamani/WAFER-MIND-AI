package com.wafermind.ai;

import com.wafermind.ai.AiDtos.Classification;
import com.wafermind.ai.AiDtos.RecommendationResult;
import com.wafermind.ai.AiDtos.RiskResult;
import com.wafermind.ai.AiDtos.YieldResult;
import com.wafermind.config.WaferMindProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

@Component
public class AiClient {
    private static final Logger log = LoggerFactory.getLogger(AiClient.class);
    private final RestClient client;
    private final WaferMindProperties properties;

    public AiClient(RestClient aiRestClient, WaferMindProperties properties) {
        this.client = aiRestClient;
        this.properties = properties;
    }

    public boolean enabled() {
        return properties.getAi().isEnabled();
    }

    public Map<String, Object> health() {
        return get("/health", Map.class);
    }

    public Map<String, Object> models() {
        return get("/api/v1/models", Map.class);
    }

    public Classification classify(byte[] bytes, String filename, String contentType, String waferId) {
        ensureEnabled();
        try {
            MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", new ByteArrayResource(bytes) {
                @Override
                public String getFilename() {
                    return filename;
                }
            });
            if (waferId != null) {
                body.add("waferId", waferId);
            }
            return client.post()
                    .uri("/api/v1/inspect/classify")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(body)
                    .retrieve()
                    .body(Classification.class);
        } catch (RestClientException e) {
            throw failure("defect classification", e);
        }
    }

    public Map<String, Object> analyzePatterns(List<Map<String, Object>> defects, String waferId) {
        ensureEnabled();
        Map<String, Object> payload = new java.util.LinkedHashMap<>();
        payload.put("waferId", waferId);
        payload.put("defects", defects);
        return post("/api/v1/defects/patterns", payload, Map.class);
    }

    public YieldResult predictYield(Map<String, Object> features) {
        ensureEnabled();
        return post("/api/v1/yield/predict", Map.of("features", features), YieldResult.class);
    }

    public Map<String, Object> detectAnomalies(Map<String, Object> payload) {
        ensureEnabled();
        return post("/api/v1/process/anomaly", payload, Map.class);
    }

    public RiskResult equipmentRisk(Map<String, Object> payload) {
        ensureEnabled();
        return post("/api/v1/equipment/risk", payload, RiskResult.class);
    }

    public RecommendationResult recommend(Map<String, Object> payload) {
        ensureEnabled();
        return post("/api/v1/recommendations/process", payload, RecommendationResult.class);
    }

    private void ensureEnabled() {
        if (!properties.getAi().isEnabled()) {
            throw new AiUnavailableException("AI service integration is disabled by configuration.");
        }
    }

    private <T> T get(String path, Class<T> type) {
        try {
            return client.get().uri(path).retrieve().body(type);
        } catch (RestClientException e) {
            throw failure("AI health check", e);
        }
    }

    private <T> T post(String path, Object payload, Class<T> type) {
        try {
            return client.post().uri(path).contentType(MediaType.APPLICATION_JSON).body(payload)
                    .retrieve().body(type);
        } catch (RestClientException e) {
            throw failure("AI request " + path, e);
        }
    }

    private AiUnavailableException failure(String operation, Exception e) {
        log.warn("AI service call failed during {}: {}", operation, e.getMessage());
        return new AiUnavailableException("The AI service is currently unavailable. " + operation + " could not complete.", e);
    }
}
