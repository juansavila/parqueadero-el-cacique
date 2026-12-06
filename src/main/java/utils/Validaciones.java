package utils;

import entities.Camioneta;
import entities.Carro;
import entities.Moto;
import entities.TipoVehiculo;
import entities.Vehiculo;
import exceptions.CombinacionInvalidaException;
import exceptions.FechaInvalidaException;
import exceptions.KwhInvalidoException;
import exceptions.PlacaInvalidaException;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.Locale;

/**
 * Reglas para convertir el texto que escribe el portero (o que viene del archivo)
 * en datos válidos. La usan tanto la capa de servicios como la de repositorios.
 */
public final class Validaciones {

    public static final int KWH_MAXIMO_DECIMAS = 800; // 80.0 kWh

    private static final DateTimeFormatter FORMATO_ESTRICTO =
            DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm").withResolverStyle(ResolverStyle.STRICT);

    private Validaciones() {
    }

    // "abc-123", "ABC 123" y "abc123" quedan como "ABC123"
    public static String normalizarPlaca(String texto) {
        if (texto == null) {
            return "";
        }
        return texto.trim().toUpperCase(Locale.ROOT).replace("-", "").replaceAll("\\s+", "");
    }

    // Crea el vehículo correcto según el tipo (polimorfismo: el resto del programa solo ve Vehiculo)
    public static Vehiculo crearVehiculo(TipoVehiculo tipo, String placaTexto, boolean electrico)
            throws PlacaInvalidaException, CombinacionInvalidaException {
        if (tipo == null) {
            throw new CombinacionInvalidaException("Debe seleccionar el tipo de vehículo.");
        }
        String placa = normalizarPlaca(placaTexto);
        Vehiculo vehiculo;
        switch (tipo) {
            case CARRO:
                vehiculo = new Carro(placa, electrico);
                break;
            case MOTO:
                vehiculo = new Moto(placa, electrico);
                break;
            default:
                if (electrico) {
                    throw new CombinacionInvalidaException(
                            "El convenio eléctrico es solo para carros y motos, no para camionetas.");
                }
                vehiculo = new Camioneta(placa);
        }
        if (!placa.matches(vehiculo.getPatronPlaca())) {
            String ejemplo = tipo == TipoVehiculo.MOTO ? "ABC12D" : "ABC123";
            throw new PlacaInvalidaException("La placa '" + placaTexto + "' no es válida para "
                    + tipo.name().toLowerCase(Locale.ROOT) + ". Ejemplo: " + ejemplo + ".");
        }
        return vehiculo;
    }

    // Convierte "dd/MM/yyyy HH:mm" en fecha, rechazando fechas imposibles como 31/02
    public static LocalDateTime parsearFecha(String texto) throws FechaInvalidaException {
        try {
            return LocalDateTime.parse(texto.trim(), FORMATO_ESTRICTO);
        } catch (DateTimeParseException | NullPointerException e) {
            throw new FechaInvalidaException("La fecha '" + texto + "' no es válida. Use el formato dd/MM/yyyy HH:mm.");
        }
    }

    // Acepta "12", "12.5" o "12,5" (máximo un decimal y máximo 80). Devuelve décimas de kWh.
    public static int parsearKwh(String texto) throws KwhInvalidoException {
        String limpio = texto == null ? "" : texto.trim();
        if (limpio.isEmpty()) {
            return 0;
        }
        if (!limpio.matches("\\d{1,3}([.,]\\d)?")) {
            throw new KwhInvalidoException("Los kWh '" + texto + "' no son válidos. Escriba un número con máximo un decimal.");
        }
        String[] partes = limpio.split("[.,]");
        int decimas = Integer.parseInt(partes[0]) * 10 + (partes.length > 1 ? Integer.parseInt(partes[1]) : 0);
        if (decimas > KWH_MAXIMO_DECIMAS) {
            throw new KwhInvalidoException("Nadie carga más de 80 kWh.");
        }
        return decimas;
    }
}
