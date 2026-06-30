package cl.usm.tallerhdd.entities;

public enum WeightCategory {
    LIVIANO,
    MEDIANO,
    PESADO;

    public static WeightCategory fromWeight(double weightSansas) {
        if (weightSansas <= 10.0) {
            return LIVIANO;
        } else if (weightSansas <= 50.0) {
            return MEDIANO;
        } else {
            return PESADO;
        }
    }
}
