package entities;

// Tipo de vehículo. "code" es como se escribe en tickets.csv (formato obligatorio)
public enum VehicleType {
    CAR("CARRO"),
    SUV("CAMIONETA"),
    MOTORCYCLE("MOTO");

    private final String code;

    VehicleType(String code) {
        this.code = code;
    }

    public String getCode() {
        return code;
    }

    // Busca el tipo a partir del texto del archivo; null si no existe
    public static VehicleType fromCode(String code) {
        for (VehicleType type : values()) {
            if (type.code.equals(code)) {
                return type;
            }
        }
        return null;
    }

    @Override
    public String toString() {
        return code;
    }
}
