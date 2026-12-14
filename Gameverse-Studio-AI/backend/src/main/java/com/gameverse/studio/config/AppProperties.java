package com.gameverse.studio.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@ConfigurationProperties(prefix = "app")
@Getter
@Setter
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Ai ai = new Ai();
    private Storage storage = new Storage();
    private RateLimit rateLimit = new RateLimit();
    private Cors cors = new Cors();
    private Seed seed = new Seed();
    private BuildAdapter buildAdapter = new BuildAdapter();

    @Getter
    @Setter
    public static class Jwt {
        private String secret = "change-me-in-production-please-use-a-long-random-secret-value-1234567890";
        private long ttlMinutes = 720;
    }

    @Getter
    @Setter
    public static class Ai {
        private String baseUrl = "http://localhost:8000";
        private int timeoutSeconds = 20;
    }

    @Getter
    @Setter
    public static class Storage {
        private String dir = "./storage/assets";
        private String publicBase = "/api/assets";
    }

    @Getter
    @Setter
    public static class RateLimit {
        private boolean enabled = true;
        private int capacity = 600;
        private int windowSeconds = 60;
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));
    }

    @Getter
    @Setter
    public static class Seed {
        private boolean enabled = true;
        private String adminEmail = "admin@gameverse.studio";
        private String adminPassword = "Admin@12345";
        private String demoPassword = "Studio@12345";
    }

    @Getter
    @Setter
    public static class BuildAdapter {
        private String provider = "EXTERNAL_ADAPTER";
        private String webhookSecret = "local-build-webhook-secret";
    }
}
