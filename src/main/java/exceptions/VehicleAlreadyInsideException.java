package exceptions;

// El vehículo ya está registrado adentro
public class VehicleAlreadyInsideException extends ParkingException {

    public VehicleAlreadyInsideException(String message) {
        super(message);
    }
}
