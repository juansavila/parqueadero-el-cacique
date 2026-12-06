package exceptions;

// La combinación de datos no es posible
public class CombinacionInvalidaException extends ParqueaderoException {

    public CombinacionInvalidaException(String message) {
        super(message);
    }
}
