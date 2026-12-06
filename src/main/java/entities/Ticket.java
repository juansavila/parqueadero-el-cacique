package entities;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Un registro de entrada al parqueadero (recibo T-0001, T-0002, ...).
 */
public class Ticket {

    public static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    public static final String SEPARADOR = ";";
    public static final String VACIO = "-";

    // First: Attributes
    private final String id;
    private final Vehiculo vehiculo;
    private final LocalDateTime ingreso;
    private LocalDateTime salida;
    private int kwhDecimas;      // kWh guardados en décimas (12.5 kWh -> 125) para no perder precisión
    private long valor;
    private EstadoTicket estado;

    // Second: Constructors
    public Ticket(String id, Vehiculo vehiculo, LocalDateTime ingreso) {
        this.id = id;
        this.vehiculo = vehiculo;
        this.ingreso = ingreso;
        this.estado = EstadoTicket.ACTIVO;
    }

    // Usado al leer el archivo, cuando el ticket ya tenía salida
    public Ticket(String id, Vehiculo vehiculo, LocalDateTime ingreso, LocalDateTime salida,
                  int kwhDecimas, long valor, EstadoTicket estado) {
        this.id = id;
        this.vehiculo = vehiculo;
        this.ingreso = ingreso;
        this.salida = salida;
        this.kwhDecimas = kwhDecimas;
        this.valor = valor;
        this.estado = estado;
    }

    // Third: Business methods
    public void cerrar(LocalDateTime salida, int kwhDecimas, long valor) {
        this.salida = salida;
        this.kwhDecimas = kwhDecimas;
        this.valor = valor;
        this.estado = EstadoTicket.CERRADO;
    }

    public void anular(LocalDateTime horaAnulacion) {
        this.salida = horaAnulacion;
        this.kwhDecimas = 0;
        this.valor = 0;
        this.estado = EstadoTicket.ANULADO;
    }

    public boolean isActivo() {
        return estado == EstadoTicket.ACTIVO;
    }

    // Convierte el ticket en la línea que se guarda en datos/tickets.csv
    public String toLine() {
        String txtSalida = isActivo() ? VACIO : salida.format(FORMATO_FECHA);
        String txtKwh = isActivo() ? VACIO : formatearKwh(kwhDecimas);
        String txtValor = isActivo() ? VACIO : String.valueOf(valor);
        return String.join(SEPARADOR,
                id,
                vehiculo.getPlaca(),
                vehiculo.getTipo().name(),
                vehiculo.isElectrico() ? "S" : "N",
                ingreso.format(FORMATO_FECHA),
                txtSalida,
                txtKwh,
                txtValor,
                estado.name());
    }

    // Siempre con un decimal y punto, sin importar la configuración regional
    public static String formatearKwh(int kwhDecimas) {
        return String.format(Locale.ROOT, "%d.%d", kwhDecimas / 10, kwhDecimas % 10);
    }

    // Getters
    public String getId() {
        return id;
    }

    public Vehiculo getVehiculo() {
        return vehiculo;
    }

    public LocalDateTime getIngreso() {
        return ingreso;
    }

    public LocalDateTime getSalida() {
        return salida;
    }

    public int getKwhDecimas() {
        return kwhDecimas;
    }

    public long getValor() {
        return valor;
    }

    public EstadoTicket getEstado() {
        return estado;
    }
}
