package cl.usm.tallerhdd.services;

import cl.usm.tallerhdd.entities.ScaleSpecification;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Slf4j
@Service
public class ExternalScaleClient {

    private final RestClient restClient;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final String apiUrl;

    @Autowired
    public ExternalScaleClient(
            StringRedisTemplate redisTemplate,
            @Value("${external.scale.api.url}") String apiUrl) {
        this(RestClient.builder(), redisTemplate, new ObjectMapper(), apiUrl);
    }

    ExternalScaleClient(
            RestClient.Builder restClientBuilder,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            String apiUrl) {
        this.restClient = restClientBuilder.build();
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.apiUrl = apiUrl;
    }

    public ScaleSpecification getScaleSpecifications(String scaleId) {
        String url = apiUrl + "/" + scaleId;
        int maxRetries = 3;
        long delayMs = 500; // Start with 500ms

        Exception lastException = null;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                log.info("Attempting to fetch scale specifications for id: {} (Attempt {})", scaleId, attempt + 1);
                ScaleSpecification spec = restClient.get()
                        .uri(url)
                        .retrieve()
                        .body(ScaleSpecification.class);
                if (spec != null) {
                    saveToCache(scaleId, spec);
                    return spec;
                }
            } catch (Exception ex) {
                lastException = ex;
                log.warn("Failed to fetch scale specs. Error: {}", ex.getMessage());
                if (attempt < maxRetries) {
                    try {
                        Thread.sleep(delayMs);
                    } catch (InterruptedException ie) {
                        Thread.currentThread().interrupt();
                        throw new RuntimeException("Retry interrupted", ie);
                    }
                    delayMs *= 2; // Exponential backoff
                }
            }
        }

        log.warn("External API call failed for scale ID {} after {} retries. Applying fallback logic.", scaleId, maxRetries);
        return getFromCacheOrFallback(scaleId);
    }

    private void saveToCache(String scaleId, ScaleSpecification spec) {
        try {
            String cacheKey = "scale:" + scaleId;
            String json = objectMapper.writeValueAsString(spec);
            redisTemplate.opsForValue().set(cacheKey, json, Duration.ofSeconds(120));
            log.info("Saved scale specifications for id {} to Redis cache.", scaleId);
        } catch (Exception e) {
            log.error("Failed to save scale specifications to Redis cache", e);
        }
    }

    private ScaleSpecification getFromCacheOrFallback(String scaleId) {
        try {
            String cacheKey = "scale:" + scaleId;
            String cachedJson = redisTemplate.opsForValue().get(cacheKey);
            if (cachedJson != null) {
                log.info("Found scale specifications for id {} in Redis cache.", scaleId);
                return objectMapper.readValue(cachedJson, ScaleSpecification.class);
            }
        } catch (Exception e) {
            log.error("Failed to read from Redis cache for scale ID {}", scaleId, e);
        }

        // Response does not exist in cache, load default specification from Redis with ID "-1"
        log.info("Scale specifications not found in cache. Loading default spec with ID '-1'.");
        return getDefaultScaleSpecification();
    }

    private ScaleSpecification getDefaultScaleSpecification() {
        String fallbackKey = "scale:-1";
        try {
            String fallbackJson = redisTemplate.opsForValue().get(fallbackKey);
            if (fallbackJson != null) {
                return objectMapper.readValue(fallbackJson, ScaleSpecification.class);
            }
        } catch (Exception e) {
            log.error("Failed to read default scale specification from Redis cache", e);
        }

        // If not found in Redis, construct it, save it, and return it
        ScaleSpecification defaultSpec = ScaleSpecification.builder()
                .id("-1")
                .name("Balanza por Defecto")
                .brand("SansaScale-Generic")
                .maxCapacity(200.0)
                .precision(0.1)
                .lastCalibrationOffset(0.0)
                .build();
        try {
            redisTemplate.opsForValue().set(fallbackKey, objectMapper.writeValueAsString(defaultSpec));
        } catch (Exception e) {
            log.error("Failed to save default scale specification to Redis", e);
        }
        return defaultSpec;
    }
}
