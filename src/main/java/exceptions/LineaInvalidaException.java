package exceptions;

// Una línea del archivo está dañada
public class LineaInvalidaException extends ParqueaderoException {

    public LineaInvalidaException(String message) {
        super(message);
    }
}
