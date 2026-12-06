package exceptions;

/**
 * Excepción base de todos los errores de negocio del parqueadero.
 * La interfaz gráfica las atrapa y muestra el mensaje al usuario.
 */
public class ParqueaderoException extends Exception {

    public ParqueaderoException(String message) {
        super(message);
    }
}
