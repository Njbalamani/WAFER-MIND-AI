package com.wafermind.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.stereotype.Component;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "wafermind")
public class WaferMindProperties {
    private Jwt jwt = new Jwt();
    private Ai ai = new Ai();
    private Storage storage = new Storage();
    private Demo demo = new Demo();
    private Cors cors = new Cors();
    private RateLimit rateLimit = new RateLimit();
    private Jobs jobs = new Jobs();

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private String issuer = "wafermind-ai";
        private long expirationMinutes = 480;
    }

    @Getter
    @Setter
    public static class Ai {
        private String baseUrl = "http://localhost:8000";
        private int connectTimeoutMs = 3000;
        private int readTimeoutMs = 15000;
        private boolean enabled = true;
    }

    @Getter
    @Setter
    public static class Storage {
        private String root = "./data/uploads";
        private long maxImageBytes = 15_728_640;
    }

    @Getter
    @Setter
    public static class Demo {
        private boolean enabled = true;
        private String adminPassword = "ChangeMe!123";
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));
    }

    @Getter
    @Setter
    public static class RateLimit {
        private boolean enabled = true;
        private int requestsPerMinute = 240;
        private int loginRequestsPerMinute = 10;
    }

    @Getter
    @Setter
    public static class Jobs {
        private boolean equipmentRiskEnabled = true;
        private long equipmentRiskIntervalMs = 900_000;
    }
}
