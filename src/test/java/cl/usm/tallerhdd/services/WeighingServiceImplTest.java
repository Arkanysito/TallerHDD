package cl.usm.tallerhdd.services;

import cl.usm.tallerhdd.entities.RegistroPesaje;
import cl.usm.tallerhdd.entities.ScaleSpecification;
import cl.usm.tallerhdd.entities.WeighingState;
import cl.usm.tallerhdd.entities.WeightCategory;
import cl.usm.tallerhdd.exceptions.BusinessRuleException;
import cl.usm.tallerhdd.exceptions.IllegalWeighingStateException;
import cl.usm.tallerhdd.repositories.RegistroPesajeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WeighingServiceImplTest {

    @Mock
    private RegistroPesajeRepository repository;

    @Mock
    private ExternalScaleClient scaleClient;

    private WeighingServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new WeighingServiceImpl(repository, scaleClient);
    }

    @Test
    void createWeighing_success() {
        // Arrange
        String packageId = "PKG123";
        String scaleId = "102"; // Even ID, not prime
        double weightKg = 13.37; // 13.37 / 1.337 = 10 Sansas -> LIVIANO

        ScaleSpecification spec = ScaleSpecification.builder()
                .id(scaleId)
                .maxCapacity(150.0)
                .build();

        when(scaleClient.getScaleSpecifications(scaleId)).thenReturn(spec);
        when(repository.save(any(RegistroPesaje.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        RegistroPesaje result = service.createWeighing(packageId, scaleId, weightKg);

        // Assert
        assertNotNull(result);
        assertEquals(packageId, result.getPackageId());
        assertEquals(scaleId, result.getScaleId());
        assertEquals(10.0, result.getWeightSansas(), 0.001);
        assertEquals(WeightCategory.LIVIANO, result.getWeightCategory());
        assertEquals(WeighingState.INGRESADO, result.getStatus());
        assertTrue(result.getStateHistory().containsKey(WeighingState.INGRESADO.name()));
        verify(repository, times(1)).save(any(RegistroPesaje.class));
    }

    @Test
    void createWeighing_exceedsCapacity_throwsException() {
        // Arrange
        String scaleId = "102";
        ScaleSpecification spec = ScaleSpecification.builder()
                .id(scaleId)
                .maxCapacity(10.0)
                .build();

        when(scaleClient.getScaleSpecifications(scaleId)).thenReturn(spec);

        // Act & Assert
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                service.createWeighing("PKG123", scaleId, 15.0)
        );
        assertTrue(ex.getMessage().contains("excede la capacidad maxima"));
    }

    @Test
    void createWeighing_negativeWeight_throwsException() {
        // Act & Assert
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                service.createWeighing("PKG123", "102", -5.0)
        );
        assertEquals("El peso debe ser mayor a cero.", ex.getMessage());
    }

    @Test
    void validateRestrictions_nightTimeHeavyPackage_throwsException() {
        // Arrange: Heavy package (>50 Sansas), Night time (22:00)
        String scaleId = "102"; // Even, not prime
        WeightCategory category = WeightCategory.PESADO;
        LocalDateTime nightTime = LocalDateTime.of(2026, 6, 29, 22, 0); // 22:00

        // Act & Assert
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                service.validateRestrictions(scaleId, category, nightTime)
        );
        assertTrue(ex.getMessage().contains("horario nocturno"));
    }

    @Test
    void validateRestrictions_dayTimeHeavyPackage_success() {
        // Arrange: Heavy package, Day time (10:00), not prime scale
        String scaleId = "102";
        WeightCategory category = WeightCategory.PESADO;
        LocalDateTime dayTime = LocalDateTime.of(2026, 6, 29, 10, 0); // 10:00

        // Act & Assert: Should not throw any exception
        assertDoesNotThrow(() -> service.validateRestrictions(scaleId, category, dayTime));
    }

    @Test
    void validateRestrictions_primeScaleOddDayHeavyPackage_throwsException() {
        // Arrange: Heavy package, Prime scale (101), Odd day (29th of June)
        String scaleId = "101"; // 101 is prime
        WeightCategory category = WeightCategory.PESADO;
        LocalDateTime oddDayDayTime = LocalDateTime.of(2026, 6, 29, 10, 0); // 10:00, June 29 (Odd day)

        // Act & Assert
        BusinessRuleException ex = assertThrows(BusinessRuleException.class, () ->
                service.validateRestrictions(scaleId, category, oddDayDayTime)
        );
        assertTrue(ex.getMessage().toLowerCase().contains("balanza con id primo"));
    }

    @Test
    void validateRestrictions_primeScaleEvenDayHeavyPackage_success() {
        // Arrange: Heavy package, Prime scale (101), Even day (28th of June), Day time
        String scaleId = "101";
        WeightCategory category = WeightCategory.PESADO;
        LocalDateTime evenDayDayTime = LocalDateTime.of(2026, 6, 28, 10, 0); // 10:00, June 28 (Even day)

        // Act & Assert
        assertDoesNotThrow(() -> service.validateRestrictions(scaleId, category, evenDayDayTime));
    }

    @Test
    void updateWeighingState_validTransition_success() {
        // Arrange
        String id = "REC1";
        RegistroPesaje record = RegistroPesaje.builder()
                .id(id)
                .scaleId("102")
                .packageId("PKG")
                .weightSansas(20.0)
                .weightCategory(WeightCategory.MEDIANO)
                .status(WeighingState.INGRESADO)
                .stateHistory(new HashMap<>())
                .build();
        record.getStateHistory().put(WeighingState.INGRESADO.name(), LocalDateTime.now().minusHours(1));

        when(repository.findById(id)).thenReturn(Optional.of(record));
        when(repository.save(any(RegistroPesaje.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // Act: INGRESADO -> PESADO
        RegistroPesaje result = service.updateWeighingState(id, WeighingState.PESADO);

        // Assert
        assertEquals(WeighingState.PESADO, result.getStatus());
        assertTrue(result.getStateHistory().containsKey(WeighingState.PESADO.name()));
        verify(repository, times(1)).save(record);
    }

    @Test
    void updateWeighingState_invalidTransition_throwsException() {
        // Arrange
        String id = "REC1";
        RegistroPesaje record = RegistroPesaje.builder()
                .id(id)
                .status(WeighingState.INGRESADO)
                .build();

        when(repository.findById(id)).thenReturn(Optional.of(record));

        // Act & Assert: INGRESADO -> APROBADO (invalid transition)
        IllegalWeighingStateException ex = assertThrows(IllegalWeighingStateException.class, () ->
                service.updateWeighingState(id, WeighingState.APROBADO)
        );
        assertTrue(ex.getMessage().contains("Transicion no permitida"));
    }

    @Test
    void getWeighings_dateRangeFilter() {
        // Arrange
        LocalDateTime start = LocalDateTime.of(2026, 6, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 6, 30, 23, 59);
        when(repository.findByCreatedAtBetween(start, end)).thenReturn(List.of(new RegistroPesaje()));

        // Act
        List<RegistroPesaje> results = service.getWeighings(start, end);

        // Assert
        assertEquals(1, results.size());
        verify(repository, times(1)).findByCreatedAtBetween(start, end);
    }

    @Test
    void getWeighings_dateAfterFilter() {
        // Arrange
        LocalDateTime start = LocalDateTime.of(2026, 6, 1, 0, 0);
        when(repository.findByCreatedAtAfter(start)).thenReturn(List.of(new RegistroPesaje()));

        // Act
        List<RegistroPesaje> results = service.getWeighings(start, null);

        // Assert
        assertEquals(1, results.size());
        verify(repository, times(1)).findByCreatedAtAfter(start);
    }

    @Test
    void getWeighings_noFilter_findAll() {
        // Arrange
        when(repository.findAll()).thenReturn(List.of(new RegistroPesaje()));

        // Act
        List<RegistroPesaje> results = service.getWeighings(null, null);

        // Assert
        assertEquals(1, results.size());
        verify(repository, times(1)).findAll();
    }
}
