package cl.usm.tallerhdd.entities;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class UpdateWeighingStateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "El estado destino no puede ser nulo")
    private WeighingState status;
}
