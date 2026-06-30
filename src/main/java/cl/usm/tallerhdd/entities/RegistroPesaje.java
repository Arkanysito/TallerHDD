package cl.usm.tallerhdd.entities;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

@Getter
@Setter
@ToString
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Document(collection = "registros_pesaje")
public class RegistroPesaje implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    private String id;

    private String scaleId;
    private String packageId;
    
    private double weightSansas;
    private WeightCategory weightCategory;
    private WeighingState status;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Builder.Default
    private Map<String, LocalDateTime> stateHistory = new HashMap<>();
}
