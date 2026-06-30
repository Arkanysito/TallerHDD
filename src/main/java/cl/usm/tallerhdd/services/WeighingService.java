package cl.usm.tallerhdd.services;

import cl.usm.tallerhdd.entities.RegistroPesaje;
import cl.usm.tallerhdd.entities.WeighingState;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface WeighingService {
    
    RegistroPesaje createWeighing(String packageId, String scaleId, double weightKg);
    
    RegistroPesaje updateWeighingState(String id, WeighingState targetState);
    
    List<RegistroPesaje> getWeighings(LocalDateTime start, LocalDateTime end);
    
    Optional<RegistroPesaje> getWeighingById(String id);
}
