package exceptions;

// El vehículo ya está registrado adentro
public class VehiculoYaAdentroException extends ParqueaderoException {

    public VehiculoYaAdentroException(String message) {
        super(message);
    }
}
