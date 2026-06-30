package cl.usm.tallerhdd.services;

import cl.usm.tallerhdd.entities.ScaleSpecification;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

@ExtendWith(MockitoExtension.class)
class ExternalScaleClientTest {

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    private ObjectMapper objectMapper;
    private ExternalScaleClient client;
    private MockRestServiceServer mockServer;
    private final String apiUrl = "http://localhost:8080/api/external/scales";

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        
        // Mock Redis value operations
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);

        // Bind MockRestServiceServer to a RestClient.Builder
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();

        client = new ExternalScaleClient(builder, redisTemplate, objectMapper, apiUrl);
    }

    @Test
    void getScaleSpecifications_success() throws Exception {
        // Arrange
        String scaleId = "101";
        ScaleSpecification spec = ScaleSpecification.builder()
                .id(scaleId)
                .name("Balanza Central Sur")
                .brand("SansaScale-Pro")
                .maxCapacity(150.0)
                .build();
        String jsonResponse = objectMapper.writeValueAsString(spec);

        mockServer.expect(requestTo(apiUrl + "/" + scaleId))
                .andRespond(withSuccess(jsonResponse, MediaType.APPLICATION_JSON));

        // Act
        ScaleSpecification result = client.getScaleSpecifications(scaleId);

        // Assert
        assertNotNull(result);
        assertEquals("Balanza Central Sur", result.getName());
        mockServer.verify();
        verify(valueOperations, times(1)).set(eq("scale:" + scaleId), anyString(), any());
    }

    @Test
    void getScaleSpecifications_retryThenSuccess() throws Exception {
        // Arrange
        String scaleId = "101";
        ScaleSpecification spec = ScaleSpecification.builder()
                .id(scaleId)
                .name("Balanza Central Sur")
                .build();
        String jsonResponse = objectMapper.writeValueAsString(spec);

        // Expect two failures and then a success
        mockServer.expect(requestTo(apiUrl + "/" + scaleId))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        mockServer.expect(requestTo(apiUrl + "/" + scaleId))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        mockServer.expect(requestTo(apiUrl + "/" + scaleId))
                .andRespond(withSuccess(jsonResponse, MediaType.APPLICATION_JSON));

        // Act
        ScaleSpecification result = client.getScaleSpecifications(scaleId);

        // Assert
        assertNotNull(result);
        assertEquals("Balanza Central Sur", result.getName());
        mockServer.verify();
        verify(valueOperations, times(1)).set(eq("scale:" + scaleId), anyString(), any());
    }

    @Test
    void getScaleSpecifications_failsAndFallbackToCache() throws Exception {
        // Arrange
        String scaleId = "101";
        ScaleSpecification spec = ScaleSpecification.builder()
                .id(scaleId)
                .name("Cached Scale")
                .build();
        String jsonCache = objectMapper.writeValueAsString(spec);

        // All 4 attempts (1 initial + 3 retries) fail
        for (int i = 0; i < 4; i++) {
            mockServer.expect(requestTo(apiUrl + "/" + scaleId))
                    .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        }

        when(valueOperations.get("scale:" + scaleId)).thenReturn(jsonCache);

        // Act
        ScaleSpecification result = client.getScaleSpecifications(scaleId);

        // Assert
        assertNotNull(result);
        assertEquals("Cached Scale", result.getName());
        mockServer.verify();
        verify(valueOperations, times(1)).get("scale:" + scaleId);
    }

    @Test
    void getScaleSpecifications_failsNoCacheFallbackToDefault() throws Exception {
        // Arrange
        String scaleId = "101";

        // All attempts fail
        for (int i = 0; i < 4; i++) {
            mockServer.expect(requestTo(apiUrl + "/" + scaleId))
                    .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));
        }

        // Cache returns null
        when(valueOperations.get("scale:" + scaleId)).thenReturn(null);
        // Default spec in Redis also returns null (triggers creation and save)
        when(valueOperations.get("scale:-1")).thenReturn(null);

        // Act
        ScaleSpecification result = client.getScaleSpecifications(scaleId);

        // Assert
        assertNotNull(result);
        assertEquals("-1", result.getId());
        assertEquals("Balanza por Defecto", result.getName());
        mockServer.verify();
        verify(valueOperations, times(1)).set(eq("scale:-1"), anyString());
    }
}
