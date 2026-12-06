package exceptions;

// No hay puestos libres para ese tipo de vehículo
public class SinCupoException extends ParqueaderoException {

    public SinCupoException(String message) {
        super(message);
    }
}
