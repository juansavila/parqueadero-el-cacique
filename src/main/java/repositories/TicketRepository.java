package repositories;

import entities.SpotType;
import entities.Ticket;
import entities.TicketStatus;
import entities.Vehicle;
import entities.VehicleType;
import exceptions.DataFileException;
import exceptions.InvalidLineException;
import exceptions.ParkingException;
import utils.Validations;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Persistencia de los tickets en datos/tickets.csv.
 * El consecutivo de recibos se guarda aparte (datos/consecutivo.txt) para que
 * nunca se repita un número, aunque se dañe una línea o se apague el computador.
 */
public class TicketRepository {

    public static final String HEADER = "ID;PLACA;TIPO;ELECTRICO;INGRESO;SALIDA;KWH;VALOR;ESTADO";
    private static final String FILE_NAME = "tickets.csv";
    private static final Pattern ID_PATTERN = Pattern.compile("T-(\\d{4,})");
    private static final DateTimeFormatter RENAME_FORMAT = DateTimeFormatter.ofPattern("uuuuMMddHHmmss");

    private final Path folder;
    private final Path file;
    private final Path counterFile;
    private final ErrorLogRepository errorLog;

    private final List<Ticket> tickets = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();
    private int lastNumber = 0;

    public TicketRepository(Path folder, ErrorLogRepository errorLog) {
        this.folder = folder;
        this.file = folder.resolve(FILE_NAME);
        this.counterFile = folder.resolve("consecutivo.txt");
        this.errorLog = errorLog;
    }

    // ===================== Carga =====================

    public void load() throws DataFileException {
        tickets.clear();
        warnings.clear();
        try {
            Files.createDirectories(folder);
            lastNumber = readCounter();
            if (Files.exists(file)) {
                readFile();
            }
            save(); // crea el archivo si no existía (o uno nuevo si se renombró)
        } catch (IOException e) {
            throw new DataFileException("No se pudo abrir la carpeta de datos: " + e.getMessage());
        }
    }

    private void readFile() throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        boolean headerRead = false;
        Set<String> ids = new HashSet<>();
        Set<String> platesInside = new HashSet<>();
        Map<SpotType, Integer> occupied = new EnumMap<>(SpotType.class);
        int discarded = 0;

        for (int i = 0; i < lines.size(); i++) {
            int lineNumber = i + 1;
            String line = lines.get(i);
            if (i == 0 && line.startsWith("﻿")) {
                line = line.substring(1); // BOM de UTF-8
            }
            updateLastNumber(line); // incluso las líneas dañadas cuentan para el consecutivo
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            if (!headerRead) {
                if (!line.equals(HEADER)) {
                    renameInvalidFile(lines);
                    return;
                }
                headerRead = true;
                continue;
            }
            try {
                Ticket ticket = parseLine(line);
                if (!ids.add(ticket.getId())) {
                    throw new InvalidLineException("el recibo " + ticket.getId() + " está repetido");
                }
                if (ticket.isActive()) {
                    Vehicle v = ticket.getVehicle();
                    if (!platesInside.add(v.getPlate())) {
                        throw new InvalidLineException("la placa " + v.getPlate() + " ya está adentro en otro recibo");
                    }
                    int used = occupied.merge(v.getSpotType(), 1, Integer::sum);
                    if (used > v.getSpotType().getCapacity()) {
                        platesInside.remove(v.getPlate());
                        occupied.merge(v.getSpotType(), -1, Integer::sum);
                        throw new InvalidLineException("no hay cupo para " + v.getPlate());
                    }
                }
                tickets.add(ticket);
            } catch (ParkingException e) {
                discarded++;
                errorLog.log(FILE_NAME, lineNumber, e.getMessage());
            }
        }
        if (discarded > 0) {
            warnings.add(discarded + " línea(s) dañada(s) de tickets.csv no se cargaron. Ver datos/errores.log.");
        }
    }

    // Convierte una línea del archivo en un Ticket o explica por qué está dañada
    private Ticket parseLine(String line) throws ParkingException {
        String[] c = line.split(";", -1);
        if (c.length != 9) {
            throw new InvalidLineException("se esperaban 9 campos y hay " + c.length);
        }
        String id = c[0];
        if (!ID_PATTERN.matcher(id).matches()) {
            throw new InvalidLineException("ID '" + id + "' inválido");
        }
        VehicleType type = VehicleType.fromCode(c[2]);
        if (type == null) {
            throw new InvalidLineException("tipo '" + c[2] + "' inválido");
        }
        if (!c[3].equals("S") && !c[3].equals("N")) {
            throw new InvalidLineException("ELECTRICO debe ser S o N");
        }
        if (!c[1].equals(Validations.normalizePlate(c[1]))) {
            throw new InvalidLineException("placa '" + c[1] + "' no está normalizada");
        }
        Vehicle vehicle = Validations.createVehicle(type, c[1], c[3].equals("S"));
        LocalDateTime entryTime = Validations.parseDate(c[4]);
        TicketStatus status = TicketStatus.fromCode(c[8]);
        if (status == null) {
            throw new InvalidLineException("estado '" + c[8] + "' inválido");
        }

        if (status == TicketStatus.ACTIVE) {
            if (!c[5].equals(Ticket.EMPTY) || !c[6].equals(Ticket.EMPTY) || !c[7].equals(Ticket.EMPTY)) {
                throw new InvalidLineException("un ticket activo debe tener SALIDA, KWH y VALOR en '-'");
            }
            return new Ticket(id, vehicle, entryTime);
        }

        LocalDateTime exitTime = Validations.parseDate(c[5]);
        if (exitTime.isBefore(entryTime)) {
            throw new InvalidLineException("la salida es anterior al ingreso");
        }
        if (!c[6].matches("\\d{1,2}\\.\\d")) {
            throw new InvalidLineException("KWH '" + c[6] + "' debe tener un decimal y punto");
        }
        int kwh = Validations.parseKwh(c[6]);
        if (kwh > 0 && !vehicle.isElectric()) {
            throw new InvalidLineException("un vehículo no eléctrico no puede tener kWh");
        }
        if (!c[7].matches("\\d{1,9}")) {
            throw new InvalidLineException("VALOR '" + c[7] + "' inválido");
        }
        long amount = Long.parseLong(c[7]);
        if (status == TicketStatus.VOIDED && (kwh != 0 || amount != 0)) {
            throw new InvalidLineException("un ticket anulado debe tener kWh 0.0 y valor 0");
        }
        return new Ticket(id, vehicle, entryTime, exitTime, kwh, amount, status);
    }

    private void updateLastNumber(String line) {
        Matcher m = ID_PATTERN.matcher(line.trim());
        if (m.lookingAt()) {
            try {
                lastNumber = Math.max(lastNumber, Integer.parseInt(m.group(1)));
            } catch (NumberFormatException ignored) {
                // número absurdamente grande: se ignora
            }
        }
    }

    // El archivo no se sobrescribe: se renombra y se empieza uno nuevo
    private void renameInvalidFile(List<String> lines) throws IOException {
        lines.forEach(this::updateLastNumber);
        tickets.clear();
        String name = "tickets_invalido_" + LocalDateTime.now().format(RENAME_FORMAT) + ".csv";
        Files.move(file, folder.resolve(name));
        warnings.add("El encabezado de tickets.csv no era válido. El archivo se renombró como "
                + name + " y se empezó uno nuevo.");
    }

    // ===================== Escritura =====================

    // Se reescribe completo en un archivo temporal y luego se reemplaza (si se va la luz no queda a medias)
    public void save() throws DataFileException {
        Path temp = folder.resolve(FILE_NAME + ".tmp");
        try {
            Files.createDirectories(folder);
            try (BufferedWriter bw = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                bw.write(HEADER);
                bw.newLine();
                for (Ticket ticket : tickets) {
                    bw.write(ticket.toLine());
                    bw.newLine();
                }
            }
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new DataFileException("No se pudo guardar tickets.csv: " + e.getMessage());
        }
    }

    // Reserva el siguiente número de recibo y lo deja guardado de una vez
    public String generateId() throws DataFileException {
        lastNumber++;
        try {
            Files.createDirectories(folder);
            Files.writeString(counterFile, String.valueOf(lastNumber), StandardCharsets.UTF_8);
        } catch (IOException e) {
            lastNumber--;
            throw new DataFileException("No se pudo reservar el número de recibo: " + e.getMessage());
        }
        return String.format("T-%04d", lastNumber);
    }

    private int readCounter() {
        try {
            if (Files.exists(counterFile)) {
                return Integer.parseInt(Files.readString(counterFile, StandardCharsets.UTF_8).trim());
            }
        } catch (IOException | NumberFormatException e) {
            // Si está dañado se reconstruye con los IDs del archivo de tickets
        }
        return 0;
    }

    // ===================== Consultas =====================

    public void add(Ticket ticket) {
        tickets.add(ticket);
    }

    public List<Ticket> findAll() {
        return new ArrayList<>(tickets);
    }

    public List<String> getWarnings() {
        return new ArrayList<>(warnings);
    }
}
