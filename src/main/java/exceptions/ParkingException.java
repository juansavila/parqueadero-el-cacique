package exceptions;

/**
 * Excepción base de todos los errores de negocio del parqueadero.
 * La interfaz gráfica las atrapa y muestra el mensaje al usuario.
 */
public class ParkingException extends Exception {

    public ParkingException(String message) {
        super(message);
    }
}
