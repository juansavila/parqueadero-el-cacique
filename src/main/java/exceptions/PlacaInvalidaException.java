package exceptions;

// La placa no tiene el formato correcto para el tipo de vehículo
public class PlacaInvalidaException extends ParqueaderoException {

    public PlacaInvalidaException(String message) {
        super(message);
    }
}
