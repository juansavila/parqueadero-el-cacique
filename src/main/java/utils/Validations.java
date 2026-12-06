package utils;

import entities.Car;
import entities.Motorcycle;
import entities.Suv;
import entities.Vehicle;
import entities.VehicleType;
import exceptions.InvalidCombinationException;
import exceptions.InvalidDateException;
import exceptions.InvalidKwhException;
import exceptions.InvalidPlateException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/**
 * Reglas para convertir el texto que escribe el portero (o que viene del archivo)
 * en datos válidos. La usan tanto la capa de servicios como la de repositorios.
 */
public final class Validations {

    public static final int MAX_KWH_TENTHS = 800; // 80.0 kWh

    private static final DateTimeFormatter STRICT_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private Validations() {
    }

    // "abc-123", "ABC 123" y "abc123" quedan como "ABC123"
    public static String normalizePlate(String text) {
        if (text == null) {
            return "";
        }
        return text.trim().toUpperCase(Locale.ROOT).replace("-", "").replaceAll("\\s+", "");
    }

    // Crea el vehículo correcto según el tipo (polimorfismo: el resto del programa solo ve Vehicle)
    public static Vehicle createVehicle(VehicleType type, String plateText, boolean electric)
            throws InvalidPlateException, InvalidCombinationException {
        if (type == null) {
            throw new InvalidCombinationException("Debe seleccionar el tipo de vehículo.");
        }
        String plate = normalizePlate(plateText);
        Vehicle vehicle;
        switch (type) {
            case CAR:
                vehicle = new Car(plate, electric);
                break;
            case MOTORCYCLE:
                vehicle = new Motorcycle(plate, electric);
                break;
            default:
                if (electric) {
                    throw new InvalidCombinationException(
                            "El convenio eléctrico es solo para carros y motos, no para camionetas.");
                }
                vehicle = new Suv(plate);
        }
        if (!plate.matches(vehicle.getPlatePattern())) {
            String example = type == VehicleType.MOTORCYCLE ? "ABC12D" : "ABC123";
            throw new InvalidPlateException("La placa '" + plateText + "' no es válida para "
                    + type.getCode().toLowerCase(Locale.ROOT) + ". Ejemplo: " + example + ".");
        }
        return vehicle;
    }

    // Convierte "dd/MM/yyyy HH:mm" en fecha, rechazando fechas imposibles como 31/02
    public static LocalDateTime parseDate(String text) throws InvalidDateException {
        try {
            return LocalDateTime.parse(text.trim(), STRICT_FORMAT);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new InvalidDateException("La fecha '" + text + "' no es válida. Use el formato dd/MM/yyyy HH:mm.");
        }
    }

    // Acepta "12", "12.5" o "12,5" (máximo un decimal y máximo 80). Devuelve décimas de kWh.
    public static int parseKwh(String text) throws InvalidKwhException {
        String clean = text == null ? "" : text.trim();
        if (clean.isEmpty()) {
            return 0;
        }
        if (!clean.matches("\\d{1,3}([.,]\\d)?")) {
            throw new InvalidKwhException("Los kWh '" + text + "' no son válidos. Escriba un número con máximo un decimal.");
        }
        String[] parts = clean.split("[.,]");
        int tenths = Integer.parseInt(parts[0]) * 10 + (parts.length > 1 ? Integer.parseInt(parts[1]) : 0);
        if (tenths > MAX_KWH_TENTHS) {
            throw new InvalidKwhException("Nadie carga más de 80 kWh.");
        }
        return tenths;
    }
}
