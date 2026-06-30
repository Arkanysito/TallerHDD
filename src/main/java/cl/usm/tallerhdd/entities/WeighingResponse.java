package cl.usm.tallerhdd.entities;

import lombok.*;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

@Getter
@Setter
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WeighingResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;
    private String scaleId;
    private String packageId;
    private double weightSansas;
    private double weightKg;
    private WeightCategory weightCategory;
    private WeighingState status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Map<String, LocalDateTime> stateHistory;

    public static WeighingResponse fromEntity(RegistroPesaje entity) {
        if (entity == null) return null;
        return WeighingResponse.builder()
                .id(entity.getId())
                .scaleId(entity.getScaleId())
                .packageId(entity.getPackageId())
                .weightSansas(entity.getWeightSansas())
                .weightKg(entity.getWeightSansas() * 1.337)
                .weightCategory(entity.getWeightCategory())
                .status(entity.getStatus())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .stateHistory(entity.getStateHistory())
                .build();
    }
}
