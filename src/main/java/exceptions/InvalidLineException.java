package exceptions;

// Una línea del archivo está dañada
public class InvalidLineException extends ParkingException {

    public InvalidLineException(String message) {
        super(message);
    }
}
