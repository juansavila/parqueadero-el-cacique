package exceptions;

// Error al leer o escribir un archivo de datos
public class DataFileException extends ParkingException {

    public DataFileException(String message) {
        super(message);
    }
}
