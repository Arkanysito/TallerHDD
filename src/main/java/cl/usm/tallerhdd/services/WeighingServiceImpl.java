package cl.usm.tallerhdd.services;

import cl.usm.tallerhdd.entities.RegistroPesaje;
import cl.usm.tallerhdd.entities.ScaleSpecification;
import cl.usm.tallerhdd.entities.WeighingState;
import cl.usm.tallerhdd.entities.WeightCategory;
import cl.usm.tallerhdd.exceptions.BusinessRuleException;
import cl.usm.tallerhdd.exceptions.IllegalWeighingStateException;
import cl.usm.tallerhdd.repositories.RegistroPesajeRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class WeighingServiceImpl implements WeighingService {

    public static final double SANSA_CONVERSION_FACTOR = 1.337;

    private final RegistroPesajeRepository repository;
    private final ExternalScaleClient scaleClient;

    public WeighingServiceImpl(RegistroPesajeRepository repository, ExternalScaleClient scaleClient) {
        this.repository = repository;
        this.scaleClient = scaleClient;
    }

    @Override
    public RegistroPesaje createWeighing(String packageId, String scaleId, double weightKg) {
        log.info("Creating weighing record for package: {}, scale: {}, weight: {} kg", packageId, scaleId, weightKg);

        if (weightKg <= 0) {
            throw new BusinessRuleException("El peso debe ser mayor a cero.");
        }

        // Fetch scale specifications and validate capacity
        ScaleSpecification scaleSpec = scaleClient.getScaleSpecifications(scaleId);
        if (weightKg > scaleSpec.getMaxCapacity()) {
            throw new BusinessRuleException(String.format(
                    "El peso del paquete (%.2f kg) excede la capacidad maxima de la balanza (%.2f kg)",
                    weightKg, scaleSpec.getMaxCapacity()));
        }

        // Convert weight to Sansas
        double weightSansas = weightKg / SANSA_CONVERSION_FACTOR;
        WeightCategory category = WeightCategory.fromWeight(weightSansas);

        LocalDateTime now = LocalDateTime.now();

        // Validate Business Rules for heavy packages at registration
        validateRestrictions(scaleId, category, now);

        // Build weighing record
        RegistroPesaje record = RegistroPesaje.builder()
                .packageId(packageId)
                .scaleId(scaleId)
                .weightSansas(weightSansas)
                .weightCategory(category)
                .status(WeighingState.INGRESADO)
                .createdAt(now)
                .updatedAt(now)
                .stateHistory(new HashMap<>())
                .build();

        record.getStateHistory().put(WeighingState.INGRESADO.name(), now);

        return repository.save(record);
    }

    @Override
    public RegistroPesaje updateWeighingState(String id, WeighingState targetState) {
        log.info("Updating weighing record id: {} to state: {}", id, targetState);

        RegistroPesaje record = repository.findById(id)
                .orElseThrow(() -> new BusinessRuleException("Registro de pesaje no encontrado con id: " + id));

        // Check if transition is valid according to state machine rules
        if (!record.getStatus().isValidTransition(targetState)) {
            throw new IllegalWeighingStateException(String.format(
                    "Transicion no permitida desde %s hacia %s",
                    record.getStatus(), targetState));
        }

        LocalDateTime now = LocalDateTime.now();

        // If transitioning to PESADO, we re-validate rules
        if (targetState == WeighingState.PESADO) {
            validateRestrictions(record.getScaleId(), record.getWeightCategory(), now);
        }

        record.setStatus(targetState);
        record.setUpdatedAt(now);
        record.getStateHistory().put(targetState.name(), now);

        return repository.save(record);
    }

    @Override
    public List<RegistroPesaje> getWeighings(LocalDateTime start, LocalDateTime end) {
        log.info("Fetching weighing records between {} and {}", start, end);
        if (start != null && end != null) {
            return repository.findByCreatedAtBetween(start, end);
        } else if (start != null) {
            return repository.findByCreatedAtAfter(start);
        } else {
            return repository.findAll();
        }
    }

    @Override
    public Optional<RegistroPesaje> getWeighingById(String id) {
        return repository.findById(id);
    }

    // Helper method to validate processing rules for heavy packages
    public void validateRestrictions(String scaleId, WeightCategory category, LocalDateTime dateTime) {
        if (category == WeightCategory.PESADO) {
            // Rule 1: Night-time restriction (between 20:00 and 06:00)
            LocalTime time = dateTime.toLocalTime();
            int hour = time.getHour();
            if (hour >= 20 || hour < 6) {
                throw new BusinessRuleException(
                        "No se permite pesar ni procesar paquetes calificados como Pesados en horario nocturno (entre las 20:00 y las 06:00 horas del servidor).");
            }

            // Rule 2: Prime Scale + odd calendar day restriction
            if (isScaleIdPrime(scaleId)) {
                int dayOfMonth = dateTime.getDayOfMonth();
                if (dayOfMonth % 2 != 0) {
                    throw new BusinessRuleException(String.format(
                            "La balanza con ID primo %s no puede registrar paquetes Pesados en dias calendario impares (%d).",
                            scaleId, dayOfMonth));
                }
            }
        }
    }

    private boolean isScaleIdPrime(String scaleId) {
        try {
            int id = Integer.parseInt(scaleId);
            return isPrime(id);
        } catch (NumberFormatException e) {
            return false;
        }
    }

    private boolean isPrime(int n) {
        if (n <= 1) return false;
        if (n == 2 || n == 3) return true;
        if (n % 2 == 0 || n % 3 == 0) return false;
        for (int i = 5; i * i <= n; i += 6) {
            if (n % i == 0 || n % (i + 2) == 0) return false;
        }
        return true;
    }
}
