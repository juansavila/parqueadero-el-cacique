package entities;

/**
 * Vehículo genérico del parqueadero. No se puede instanciar:
 * siempre es un Carro, una Camioneta o una Moto.
 */
public abstract class Vehiculo implements ITarifa {

    // First: Attributes
    private final String placa;
    private final boolean electrico;

    // Second: Constructors
    protected Vehiculo(String placa, boolean electrico) {
        this.placa = placa;
        this.electrico = electrico;
    }

    // Third: Abstract methods (cada subclase responde distinto)
    public abstract TipoVehiculo getTipo();

    public abstract TipoCupo getTipoCupo();

    // Expresión regular que debe cumplir la placa (ya normalizada)
    public abstract String getPatronPlaca();

    // Fourth: Methods
    @Override
    public boolean aplicaConvenioElectrico() {
        return electrico;
    }

    // Getters
    public String getPlaca() {
        return placa;
    }

    public boolean isElectrico() {
        return electrico;
    }

    @Override
    public String toString() {
        return getTipo() + " " + placa + (electrico ? " (eléctrico)" : "");
    }
}
