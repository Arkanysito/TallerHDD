package cl.usm.tallerhdd.controllers;

import cl.usm.tallerhdd.entities.*;
import cl.usm.tallerhdd.services.WeighingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WeighingControllerTest {

    private WeighingController weighingController;

    @Mock
    private WeighingService weighingService;

    @BeforeEach
    void setUp() {
        this.weighingController = new WeighingController(weighingService);
    }

    @Test
    void createWeighing_success() {
        // Arrange
        CreateWeighingRequest request = new CreateWeighingRequest("PKG123", "102", 13.37);
        RegistroPesaje record = RegistroPesaje.builder()
                .id("REC-1")
                .packageId("PKG123")
                .scaleId("102")
                .weightSansas(10.0)
                .weightCategory(WeightCategory.LIVIANO)
                .status(WeighingState.INGRESADO)
                .createdAt(LocalDateTime.now())
                .stateHistory(new HashMap<>())
                .build();

        when(weighingService.createWeighing("PKG123", "102", 13.37)).thenReturn(record);

        // Act
        ResponseEntity<WeighingResponse> response = weighingController.createWeighing(request);

        // Assert
        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("REC-1", response.getBody().getId());
        assertEquals(WeighingState.INGRESADO, response.getBody().getStatus());
    }

    @Test
    void updateWeighingState_success() {
        // Arrange
        UpdateWeighingStateRequest request = new UpdateWeighingStateRequest(WeighingState.PESADO);
        RegistroPesaje record = RegistroPesaje.builder()
                .id("REC-1")
                .status(WeighingState.PESADO)
                .build();

        when(weighingService.updateWeighingState("REC-1", WeighingState.PESADO)).thenReturn(record);

        // Act
        ResponseEntity<WeighingResponse> response = weighingController.updateWeighingState("REC-1", request);

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(WeighingState.PESADO, response.getBody().getStatus());
    }

    @Test
    void getWeighings_success() {
        // Arrange
        RegistroPesaje record = RegistroPesaje.builder().id("REC-1").status(WeighingState.INGRESADO).build();
        LocalDateTime start = LocalDateTime.now();
        LocalDateTime end = LocalDateTime.now().plusDays(1);
        when(weighingService.getWeighings(start, end)).thenReturn(List.of(record));

        // Act
        ResponseEntity<List<WeighingResponse>> response = weighingController.getWeighings(start, end);

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().size());
        assertEquals("REC-1", response.getBody().get(0).getId());
    }

    @Test
    void getWeighingById_found() {
        // Arrange
        RegistroPesaje record = RegistroPesaje.builder().id("REC-1").status(WeighingState.INGRESADO).build();
        when(weighingService.getWeighingById("REC-1")).thenReturn(Optional.of(record));

        // Act
        ResponseEntity<WeighingResponse> response = weighingController.getWeighingById("REC-1");

        // Assert
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("REC-1", response.getBody().getId());
    }

    @Test
    void getWeighingById_notFound() {
        // Arrange
        when(weighingService.getWeighingById("REC-1")).thenReturn(Optional.empty());

        // Act
        ResponseEntity<WeighingResponse> response = weighingController.getWeighingById("REC-1");

        // Assert
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertNull(response.getBody());
    }
}
