package cl.usm.tallerhdd.controllers;

import cl.usm.tallerhdd.entities.CreateWeighingRequest;
import cl.usm.tallerhdd.entities.RegistroPesaje;
import cl.usm.tallerhdd.entities.UpdateWeighingStateRequest;
import cl.usm.tallerhdd.entities.WeighingResponse;
import cl.usm.tallerhdd.services.WeighingService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/weighings")
public class WeighingController {

    private final WeighingService weighingService;

    public WeighingController(WeighingService weighingService) {
        this.weighingService = weighingService;
    }

    @PostMapping
    public ResponseEntity<WeighingResponse> createWeighing(@RequestBody @Valid CreateWeighingRequest request) {
        RegistroPesaje record = weighingService.createWeighing(
                request.getPackageId(),
                request.getScaleId(),
                request.getWeightKg()
        );
        return new ResponseEntity<>(WeighingResponse.fromEntity(record), HttpStatus.CREATED);
    }

    @PutMapping("/{id}/state")
    public ResponseEntity<WeighingResponse> updateWeighingState(
            @PathVariable String id,
            @RequestBody @Valid UpdateWeighingStateRequest request) {
        RegistroPesaje record = weighingService.updateWeighingState(id, request.getStatus());
        return ResponseEntity.ok(WeighingResponse.fromEntity(record));
    }

    @GetMapping
    public ResponseEntity<List<WeighingResponse>> getWeighings(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {
        List<RegistroPesaje> records = weighingService.getWeighings(start, end);
        List<WeighingResponse> response = records.stream()
                .map(WeighingResponse::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<WeighingResponse> getWeighingById(@PathVariable String id) {
        return weighingService.getWeighingById(id)
                .map(record -> ResponseEntity.ok(WeighingResponse.fromEntity(record)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
