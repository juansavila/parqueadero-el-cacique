package repositories;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * datos/errores.log: una línea por cada registro descartado, sin borrar lo anterior.
 */
public class ErrorLogRepository {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss");

    private final Path archivo;

    public ErrorLogRepository(Path carpeta) {
        this.archivo = carpeta.resolve("errores.log");
    }

    public void registrar(String nombreArchivo, int numeroLinea, String motivo) {
        String linea = "[" + LocalDateTime.now().format(FORMATO) + "] " + nombreArchivo
                + " línea " + numeroLinea + ": " + motivo;
        try (BufferedWriter bw = Files.newBufferedWriter(archivo, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            bw.write(linea);
            bw.newLine();
        } catch (IOException e) {
            // Si ni siquiera se puede escribir el log, no se detiene la aplicación
            System.err.println("No se pudo escribir en errores.log: " + e.getMessage());
        }
    }
}
