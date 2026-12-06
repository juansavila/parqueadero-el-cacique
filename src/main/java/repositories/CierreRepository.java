package repositories;

import entities.ResumenCierre;
import entities.Ticket;
import entities.TipoVehiculo;
import exceptions.ArchivoException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Escribe datos/cierre_AAAA-MM-DD.txt
 */
public class CierreRepository {

    private static final DateTimeFormatter FORMATO_NOMBRE = DateTimeFormatter.ofPattern("uuuu-MM-dd");
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private final Path carpeta;

    public CierreRepository(Path carpeta) {
        this.carpeta = carpeta;
    }

    public Path guardar(ResumenCierre resumen) throws ArchivoException {
        List<String> lineas = new ArrayList<>();
        lineas.add("CIERRE;" + resumen.getFecha().format(FORMATO_FECHA));
        for (TipoVehiculo tipo : TipoVehiculo.values()) {
            lineas.add(tipo.name() + ";" + resumen.getCantidad(tipo) + ";" + resumen.getValor(tipo));
        }
        lineas.add("ENERGIA;" + Ticket.formatearKwh(resumen.getKwhDecimas()) + ";" + resumen.getValorEnergia());
        lineas.add("TOTAL;" + resumen.getCantidadTotal() + ";" + resumen.getValorTotal());

        Path archivo = carpeta.resolve("cierre_" + resumen.getFecha().format(FORMATO_NOMBRE) + ".txt");
        try {
            Files.createDirectories(carpeta);
            Files.write(archivo, lineas, StandardCharsets.UTF_8);
            return archivo;
        } catch (IOException e) {
            throw new ArchivoException("No se pudo guardar el cierre de caja: " + e.getMessage());
        }
    }
}
