package entities;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

/**
 * Totales del cierre de caja de un día (contado por fecha de salida).
 */
public class ResumenCierre {

    private final LocalDate fecha;
    private final Map<TipoVehiculo, Integer> cantidades = new EnumMap<>(TipoVehiculo.class);
    private final Map<TipoVehiculo, Long> valores = new EnumMap<>(TipoVehiculo.class);
    private int kwhDecimas;
    private long valorEnergia;

    public ResumenCierre(LocalDate fecha) {
        this.fecha = fecha;
        for (TipoVehiculo tipo : TipoVehiculo.values()) {
            cantidades.put(tipo, 0);
            valores.put(tipo, 0L);
        }
    }

    public void agregar(Ticket ticket, long valorEnergiaTicket) {
        TipoVehiculo tipo = ticket.getVehiculo().getTipo();
        cantidades.merge(tipo, 1, Integer::sum);
        valores.merge(tipo, ticket.getValor(), Long::sum);
        kwhDecimas += ticket.getKwhDecimas();
        valorEnergia += valorEnergiaTicket;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public int getCantidad(TipoVehiculo tipo) {
        return cantidades.get(tipo);
    }

    public long getValor(TipoVehiculo tipo) {
        return valores.get(tipo);
    }

    public int getKwhDecimas() {
        return kwhDecimas;
    }

    public long getValorEnergia() {
        return valorEnergia;
    }

    public int getCantidadTotal() {
        return cantidades.values().stream().mapToInt(Integer::intValue).sum();
    }

    public long getValorTotal() {
        return valores.values().stream().mapToLong(Long::longValue).sum();
    }
}
