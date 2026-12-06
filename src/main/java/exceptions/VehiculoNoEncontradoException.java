package exceptions;

// La placa no corresponde a ningún vehículo que esté adentro
public class VehiculoNoEncontradoException extends ParqueaderoException {

    public VehiculoNoEncontradoException(String message) {
        super(message);
    }
}
