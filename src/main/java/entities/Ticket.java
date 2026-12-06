package entities;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Un registro de entrada al parqueadero (recibo T-0001, T-0002, ...).
 */
public class Ticket {

    public static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/uuuu HH:mm");
    public static final String SEPARATOR = ";";
    public static final String EMPTY = "-";

    // First: Attributes
    private final String id;
    private final Vehicle vehicle;
    private final LocalDateTime entryTime;
    private LocalDateTime exitTime;
    private int kwhTenths;      // kWh guardados en décimas (12.5 kWh -> 125) para no perder precisión
    private long amount;
    private TicketStatus status;

    // Second: Constructors
    public Ticket(String id, Vehicle vehicle, LocalDateTime entryTime) {
        this.id = id;
        this.vehicle = vehicle;
        this.entryTime = entryTime;
        this.status = TicketStatus.ACTIVE;
    }

    // Usado al leer el archivo, cuando el ticket ya tenía salida
    public Ticket(String id, Vehicle vehicle, LocalDateTime entryTime, LocalDateTime exitTime,
                  int kwhTenths, long amount, TicketStatus status) {
        this.id = id;
        this.vehicle = vehicle;
        this.entryTime = entryTime;
        this.exitTime = exitTime;
        this.kwhTenths = kwhTenths;
        this.amount = amount;
        this.status = status;
    }

    // Third: Business methods
    public void close(LocalDateTime exitTime, int kwhTenths, long amount) {
        this.exitTime = exitTime;
        this.kwhTenths = kwhTenths;
        this.amount = amount;
        this.status = TicketStatus.CLOSED;
    }

    public void voidTicket(LocalDateTime voidTime) {
        this.exitTime = voidTime;
        this.kwhTenths = 0;
        this.amount = 0;
        this.status = TicketStatus.VOIDED;
    }

    public boolean isActive() {
        return status == TicketStatus.ACTIVE;
    }

    // Convierte el ticket en la línea que se guarda en datos/tickets.csv
    public String toLine() {
        String exitText = isActive() ? EMPTY : exitTime.format(DATE_FORMAT);
        String kwhText = isActive() ? EMPTY : formatKwh(kwhTenths);
        String amountText = isActive() ? EMPTY : String.valueOf(amount);
        return String.join(SEPARATOR,
                id,
                vehicle.getPlate(),
                vehicle.getType().getCode(),
                vehicle.isElectric() ? "S" : "N",
                entryTime.format(DATE_FORMAT),
                exitText,
                kwhText,
                amountText,
                status.getCode());
    }

    // Siempre con un decimal y punto, sin importar la configuración regional
    public static String formatKwh(int kwhTenths) {
        return String.format(Locale.ROOT, "%d.%d", kwhTenths / 10, kwhTenths % 10);
    }

    // Getters
    public String getId() {
        return id;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public LocalDateTime getEntryTime() {
        return entryTime;
    }

    public LocalDateTime getExitTime() {
        return exitTime;
    }

    public int getKwhTenths() {
        return kwhTenths;
    }

    public long getAmount() {
        return amount;
    }

    public TicketStatus getStatus() {
        return status;
    }
}
