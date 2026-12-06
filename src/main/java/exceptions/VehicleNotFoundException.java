package exceptions;

// La placa no corresponde a ningún vehículo que esté adentro
public class VehicleNotFoundException extends ParkingException {

    public VehicleNotFoundException(String message) {
        super(message);
    }
}
