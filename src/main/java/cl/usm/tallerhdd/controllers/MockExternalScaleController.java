package cl.usm.tallerhdd.controllers;

import cl.usm.tallerhdd.entities.ScaleSpecification;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
@RequestMapping("/api/external/scales")
public class MockExternalScaleController {

    private final Map<String, Integer> failureCounter = new ConcurrentHashMap<>();

    @GetMapping("/{scaleId}")
    public ResponseEntity<ScaleSpecification> getScaleSpecification(@PathVariable String scaleId) {
        // Special test cases
        if ("fail".equalsIgnoreCase(scaleId)) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }

        // Simulate transient network errors (fails twice, succeeds on the 3rd attempt)
        if ("transient-fail".equalsIgnoreCase(scaleId)) {
            int attempts = failureCounter.merge(scaleId, 1, Integer::sum);
            if (attempts < 3) {
                return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).build();
            }
            failureCounter.remove(scaleId); // reset
        }

        // Standard mock specifications
        double maxCapacity = 150.0;
        if ("103".equals(scaleId)) {
            maxCapacity = 300.0; // Another prime
        } else if ("102".equals(scaleId)) {
            maxCapacity = 50.0; // Even number (not prime)
        }

        ScaleSpecification spec = ScaleSpecification.builder()
                .id(scaleId)
                .name("Balanza " + scaleId)
                .brand("SansaScale-Pro")
                .maxCapacity(maxCapacity)
                .precision(0.01)
                .lastCalibrationOffset(-0.05)
                .build();

        return ResponseEntity.ok(spec);
    }
}
