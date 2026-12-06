package repositories;

import entities.DailyClosing;
import entities.Ticket;
import entities.VehicleType;
import exceptions.DataFileException;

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
public class ClosingRepository {

    private static final DateTimeFormatter NAME_FORMAT = DateTimeFormatter.ofPattern("uuuu-MM-dd");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    private final Path folder;

    public ClosingRepository(Path folder) {
        this.folder = folder;
    }

    public Path save(DailyClosing closing) throws DataFileException {
        List<String> lines = new ArrayList<>();
        lines.add("CIERRE;" + closing.getDate().format(DATE_FORMAT));
        for (VehicleType type : VehicleType.values()) {
            lines.add(type.getCode() + ";" + closing.getCount(type) + ";" + closing.getAmount(type));
        }
        lines.add("ENERGIA;" + Ticket.formatKwh(closing.getKwhTenths()) + ";" + closing.getEnergyAmount());
        lines.add("TOTAL;" + closing.getTotalCount() + ";" + closing.getTotalAmount());

        Path file = folder.resolve("cierre_" + closing.getDate().format(NAME_FORMAT) + ".txt");
        try {
            Files.createDirectories(folder);
            Files.write(file, lines, StandardCharsets.UTF_8);
            return file;
        } catch (IOException e) {
            throw new DataFileException("No se pudo guardar el cierre de caja: " + e.getMessage());
        }
    }
}
