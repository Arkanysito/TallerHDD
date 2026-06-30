package cl.usm.tallerhdd.entities;

public enum WeighingState {
    INGRESADO,
    PESADO,
    APROBADO,
    RECHAZADO,
    DESPACHADO;

    public boolean isValidTransition(WeighingState target) {
        return switch (this) {
            case INGRESADO -> target == PESADO;
            case PESADO -> target == APROBADO || target == RECHAZADO;
            case APROBADO, RECHAZADO -> target == DESPACHADO;
            case DESPACHADO -> false;
        };
    }
}
