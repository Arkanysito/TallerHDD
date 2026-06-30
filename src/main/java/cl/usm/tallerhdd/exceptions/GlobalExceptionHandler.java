package cl.usm.tallerhdd.exceptions;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalWeighingStateException.class)
    public ResponseEntity<Map<String, String>> handleIllegalWeighingState(IllegalWeighingStateException ex) {
        return ResponseEntity.badRequest().body(Map.of(
                "error", "Illegal State Transition",
                "message", ex.getMessage()
        ));
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<Map<String, String>> handleBusinessRule(BusinessRuleException ex) {
        return ResponseEntity.badRequest().body(Map.of(
                "error", "Business Rule Violation",
                "message", ex.getMessage()
        ));
    }
}
