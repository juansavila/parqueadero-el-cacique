package entities;

/**
 * Vehículo genérico del parqueadero. No se puede instanciar:
 * siempre es un Car, una Suv (camioneta) o una Motorcycle.
 */
public abstract class Vehicle implements IRate {

    // First: Attributes
    private final String plate;
    private final boolean electric;

    // Second: Constructors
    protected Vehicle(String plate, boolean electric) {
        this.plate = plate;
        this.electric = electric;
    }

    // Third: Abstract methods (cada subclase responde distinto)
    public abstract VehicleType getType();

    public abstract SpotType getSpotType();

    // Expresión regular que debe cumplir la placa (ya normalizada)
    public abstract String getPlatePattern();

    // Fourth: Methods
    @Override
    public boolean appliesElectricAgreement() {
        return electric;
    }

    // Getters
    public String getPlate() {
        return plate;
    }

    public boolean isElectric() {
        return electric;
    }

    @Override
    public String toString() {
        return getType().getCode() + " " + plate + (electric ? " (eléctrico)" : "");
    }
}
