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

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm:ss");

    private final Path file;

    public ErrorLogRepository(Path folder) {
        this.file = folder.resolve("errores.log");
    }

    public void log(String fileName, int lineNumber, String reason) {
        String line = "[" + LocalDateTime.now().format(FORMAT) + "] " + fileName
                + " línea " + lineNumber + ": " + reason;
        try (BufferedWriter bw = Files.newBufferedWriter(file, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
            bw.write(line);
            bw.newLine();
        } catch (IOException e) {
            // Si ni siquiera se puede escribir el log, no se detiene la aplicación
            System.err.println("No se pudo escribir en errores.log: " + e.getMessage());
        }
    }
}
