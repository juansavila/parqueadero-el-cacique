package exceptions;

// La cantidad de kWh no es válida
public class KwhInvalidoException extends ParqueaderoException {

    public KwhInvalidoException(String message) {
        super(message);
    }
}
