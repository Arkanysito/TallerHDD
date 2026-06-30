package cl.usm.tallerhdd.entities;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class CreateWeighingRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "El ID del paquete no puede estar vacio")
    private String packageId;

    @NotBlank(message = "El ID de la balanza no puede estar vacio")
    private String scaleId;

    @Positive(message = "El peso en kilogramos debe ser mayor a cero")
    private double weightKg;
}
