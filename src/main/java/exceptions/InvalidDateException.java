package exceptions;

// La fecha u hora no es válida
public class InvalidDateException extends ParkingException {

    public InvalidDateException(String message) {
        super(message);
    }
}
