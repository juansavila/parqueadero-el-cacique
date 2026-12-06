package exceptions;

// La fecha u hora no es válida
public class FechaInvalidaException extends ParqueaderoException {

    public FechaInvalidaException(String message) {
        super(message);
    }
}
