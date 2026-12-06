package exceptions;

// No hay puestos libres para ese tipo de vehículo
public class NoSpotAvailableException extends ParkingException {

    public NoSpotAvailableException(String message) {
        super(message);
    }
}
