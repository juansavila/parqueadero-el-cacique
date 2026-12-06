package exceptions;

// Error al leer o escribir un archivo de datos
public class ArchivoException extends ParqueaderoException {

    public ArchivoException(String message) {
        super(message);
    }
}
