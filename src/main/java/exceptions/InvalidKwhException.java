package exceptions;

// La cantidad de kWh no es válida
public class InvalidKwhException extends ParkingException {

    public InvalidKwhException(String message) {
        super(message);
    }
}
