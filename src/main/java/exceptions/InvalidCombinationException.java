package exceptions;

// La combinación de datos no es posible
public class InvalidCombinationException extends ParkingException {

    public InvalidCombinationException(String message) {
        super(message);
    }
}
