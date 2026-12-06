package exceptions;

// La placa no tiene el formato correcto para el tipo de vehículo
public class InvalidPlateException extends ParkingException {

    public InvalidPlateException(String message) {
        super(message);
    }
}
