package entities;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

/**
 * Totales del cierre de caja de un día (contado por fecha de salida).
 */
public class DailyClosing {

    private final LocalDate date;
    private final Map<VehicleType, Integer> counts = new EnumMap<>(VehicleType.class);
    private final Map<VehicleType, Long> amounts = new EnumMap<>(VehicleType.class);
    private int kwhTenths;
    private long energyAmount;

    public DailyClosing(LocalDate date) {
        this.date = date;
        for (VehicleType type : VehicleType.values()) {
            counts.put(type, 0);
            amounts.put(type, 0L);
        }
    }

    public void add(Ticket ticket, long ticketEnergyAmount) {
        VehicleType type = ticket.getVehicle().getType();
        counts.merge(type, 1, Integer::sum);
        amounts.merge(type, ticket.getAmount(), Long::sum);
        kwhTenths += ticket.getKwhTenths();
        energyAmount += ticketEnergyAmount;
    }

    public LocalDate getDate() {
        return date;
    }

    public int getCount(VehicleType type) {
        return counts.get(type);
    }

    public long getAmount(VehicleType type) {
        return amounts.get(type);
    }

    public int getKwhTenths() {
        return kwhTenths;
    }

    public long getEnergyAmount() {
        return energyAmount;
    }

    public int getTotalCount() {
        return counts.values().stream().mapToInt(Integer::intValue).sum();
    }

    public long getTotalAmount() {
        return amounts.values().stream().mapToLong(Long::longValue).sum();
    }
}
