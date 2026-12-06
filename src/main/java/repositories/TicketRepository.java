package repositories;

import entities.EstadoTicket;
import entities.Ticket;
import entities.TipoCupo;
import entities.TipoVehiculo;
import entities.Vehiculo;
import exceptions.ArchivoException;
import exceptions.LineaInvalidaException;
import exceptions.ParqueaderoException;
import utils.Validaciones;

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

    public static final String ENCABEZADO = "ID;PLACA;TIPO;ELECTRICO;INGRESO;SALIDA;KWH;VALOR;ESTADO";
    private static final String NOMBRE_ARCHIVO = "tickets.csv";
    private static final Pattern PATRON_ID = Pattern.compile("T-(\\d{4,})");
    private static final DateTimeFormatter FORMATO_RENOMBRE = DateTimeFormatter.ofPattern("uuuuMMddHHmmss");

    private final Path carpeta;
    private final Path archivo;
    private final Path archivoConsecutivo;
    private final ErrorLogRepository errorLog;

    private final List<Ticket> tickets = new ArrayList<>();
    private final List<String> advertencias = new ArrayList<>();
    private int ultimoNumero = 0;

    public TicketRepository(Path carpeta, ErrorLogRepository errorLog) {
        this.carpeta = carpeta;
        this.archivo = carpeta.resolve(NOMBRE_ARCHIVO);
        this.archivoConsecutivo = carpeta.resolve("consecutivo.txt");
        this.errorLog = errorLog;
    }

    // ===================== Carga =====================

    public void cargar() throws ArchivoException {
        tickets.clear();
        advertencias.clear();
        try {
            Files.createDirectories(carpeta);
            ultimoNumero = leerConsecutivo();
            if (Files.exists(archivo)) {
                leerArchivo();
            }
            guardar(); // crea el archivo si no existía (o uno nuevo si se renombró)
        } catch (IOException e) {
            throw new ArchivoException("No se pudo abrir la carpeta de datos: " + e.getMessage());
        }
    }

    private void leerArchivo() throws IOException {
        List<String> lineas = Files.readAllLines(archivo, StandardCharsets.UTF_8);
        boolean encabezadoLeido = false;
        Set<String> ids = new HashSet<>();
        Set<String> placasAdentro = new HashSet<>();
        Map<TipoCupo, Integer> ocupados = new EnumMap<>(TipoCupo.class);
        int descartadas = 0;

        for (int i = 0; i < lineas.size(); i++) {
            int numeroLinea = i + 1;
            String linea = lineas.get(i);
            if (i == 0 && linea.startsWith("﻿")) {
                linea = linea.substring(1); // BOM de UTF-8
            }
            actualizarUltimoNumero(linea); // incluso las líneas dañadas cuentan para el consecutivo
            String limpia = linea.trim();
            if (limpia.isEmpty() || limpia.startsWith("#")) {
                continue;
            }
            if (!encabezadoLeido) {
                if (!linea.equals(ENCABEZADO)) {
                    renombrarInvalido(lineas);
                    return;
                }
                encabezadoLeido = true;
                continue;
            }
            try {
                Ticket ticket = parsearLinea(linea);
                if (!ids.add(ticket.getId())) {
                    throw new LineaInvalidaException("el recibo " + ticket.getId() + " está repetido");
                }
                if (ticket.isActivo()) {
                    Vehiculo v = ticket.getVehiculo();
                    if (!placasAdentro.add(v.getPlaca())) {
                        throw new LineaInvalidaException("la placa " + v.getPlaca() + " ya está adentro en otro recibo");
                    }
                    int usados = ocupados.merge(v.getTipoCupo(), 1, Integer::sum);
                    if (usados > v.getTipoCupo().getCapacidad()) {
                        placasAdentro.remove(v.getPlaca());
                        ocupados.merge(v.getTipoCupo(), -1, Integer::sum);
                        throw new LineaInvalidaException("no hay cupo para " + v.getPlaca());
                    }
                }
                tickets.add(ticket);
            } catch (ParqueaderoException e) {
                descartadas++;
                errorLog.registrar(NOMBRE_ARCHIVO, numeroLinea, e.getMessage());
            }
        }
        if (descartadas > 0) {
            advertencias.add(descartadas + " línea(s) dañada(s) de tickets.csv no se cargaron. Ver datos/errores.log.");
        }
    }

    // Convierte una línea del archivo en un Ticket o explica por qué está dañada
    private Ticket parsearLinea(String linea) throws ParqueaderoException {
        String[] c = linea.split(";", -1);
        if (c.length != 9) {
            throw new LineaInvalidaException("se esperaban 9 campos y hay " + c.length);
        }
        String id = c[0];
        if (!PATRON_ID.matcher(id).matches()) {
            throw new LineaInvalidaException("ID '" + id + "' inválido");
        }
        TipoVehiculo tipo;
        try {
            tipo = TipoVehiculo.valueOf(c[2]);
        } catch (IllegalArgumentException e) {
            throw new LineaInvalidaException("tipo '" + c[2] + "' inválido");
        }
        if (!c[3].equals("S") && !c[3].equals("N")) {
            throw new LineaInvalidaException("ELECTRICO debe ser S o N");
        }
        if (!c[1].equals(Validaciones.normalizarPlaca(c[1]))) {
            throw new LineaInvalidaException("placa '" + c[1] + "' no está normalizada");
        }
        Vehiculo vehiculo = Validaciones.crearVehiculo(tipo, c[1], c[3].equals("S"));
        LocalDateTime ingreso = Validaciones.parsearFecha(c[4]);
        EstadoTicket estado;
        try {
            estado = EstadoTicket.valueOf(c[8]);
        } catch (IllegalArgumentException e) {
            throw new LineaInvalidaException("estado '" + c[8] + "' inválido");
        }

        if (estado == EstadoTicket.ACTIVO) {
            if (!c[5].equals(Ticket.VACIO) || !c[6].equals(Ticket.VACIO) || !c[7].equals(Ticket.VACIO)) {
                throw new LineaInvalidaException("un ticket activo debe tener SALIDA, KWH y VALOR en '-'");
            }
            return new Ticket(id, vehiculo, ingreso);
        }

        LocalDateTime salida = Validaciones.parsearFecha(c[5]);
        if (salida.isBefore(ingreso)) {
            throw new LineaInvalidaException("la salida es anterior al ingreso");
        }
        if (!c[6].matches("\\d{1,2}\\.\\d")) {
            throw new LineaInvalidaException("KWH '" + c[6] + "' debe tener un decimal y punto");
        }
        int kwh = Validaciones.parsearKwh(c[6]);
        if (kwh > 0 && !vehiculo.isElectrico()) {
            throw new LineaInvalidaException("un vehículo no eléctrico no puede tener kWh");
        }
        long valor;
        if (!c[7].matches("\\d{1,9}")) {
            throw new LineaInvalidaException("VALOR '" + c[7] + "' inválido");
        }
        valor = Long.parseLong(c[7]);
        if (estado == EstadoTicket.ANULADO && (kwh != 0 || valor != 0)) {
            throw new LineaInvalidaException("un ticket anulado debe tener kWh 0.0 y valor 0");
        }
        return new Ticket(id, vehiculo, ingreso, salida, kwh, valor, estado);
    }

    private void actualizarUltimoNumero(String linea) {
        Matcher m = PATRON_ID.matcher(linea.trim());
        if (m.lookingAt()) {
            try {
                ultimoNumero = Math.max(ultimoNumero, Integer.parseInt(m.group(1)));
            } catch (NumberFormatException ignored) {
                // número absurdamente grande: se ignora
            }
        }
    }

    // El archivo no se sobrescribe: se renombra y se empieza uno nuevo
    private void renombrarInvalido(List<String> lineas) throws IOException {
        lineas.forEach(this::actualizarUltimoNumero);
        tickets.clear();
        String nombre = "tickets_invalido_" + LocalDateTime.now().format(FORMATO_RENOMBRE) + ".csv";
        Files.move(archivo, carpeta.resolve(nombre));
        advertencias.add("El encabezado de tickets.csv no era válido. El archivo se renombró como "
                + nombre + " y se empezó uno nuevo.");
    }

    // ===================== Escritura =====================

    // Se reescribe completo en un archivo temporal y luego se reemplaza (si se va la luz no queda a medias)
    public void guardar() throws ArchivoException {
        Path temporal = carpeta.resolve(NOMBRE_ARCHIVO + ".tmp");
        try {
            Files.createDirectories(carpeta);
            try (BufferedWriter bw = Files.newBufferedWriter(temporal, StandardCharsets.UTF_8)) {
                bw.write(ENCABEZADO);
                bw.newLine();
                for (Ticket ticket : tickets) {
                    bw.write(ticket.toLine());
                    bw.newLine();
                }
            }
            try {
                Files.move(temporal, archivo, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temporal, archivo, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new ArchivoException("No se pudo guardar tickets.csv: " + e.getMessage());
        }
    }

    // Reserva el siguiente número de recibo y lo deja guardado de una vez
    public String generarId() throws ArchivoException {
        ultimoNumero++;
        try {
            Files.createDirectories(carpeta);
            Files.writeString(archivoConsecutivo, String.valueOf(ultimoNumero), StandardCharsets.UTF_8);
        } catch (IOException e) {
            ultimoNumero--;
            throw new ArchivoException("No se pudo reservar el número de recibo: " + e.getMessage());
        }
        return String.format("T-%04d", ultimoNumero);
    }

    private int leerConsecutivo() {
        try {
            if (Files.exists(archivoConsecutivo)) {
                return Integer.parseInt(Files.readString(archivoConsecutivo, StandardCharsets.UTF_8).trim());
            }
        } catch (IOException | NumberFormatException e) {
            // Si está dañado se reconstruye con los IDs del archivo de tickets
        }
        return 0;
    }

    // ===================== Consultas =====================

    public void agregar(Ticket ticket) {
        tickets.add(ticket);
    }

    public List<Ticket> listarTodos() {
        return new ArrayList<>(tickets);
    }

    public List<String> getAdvertencias() {
        return new ArrayList<>(advertencias);
    }

    public Path getCarpeta() {
        return carpeta;
    }
}
