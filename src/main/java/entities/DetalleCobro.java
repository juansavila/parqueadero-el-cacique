package entities;

/**
 * Desglose de la cuenta que se muestra al cobrar.
 */
public class DetalleCobro {

    private final long minutos;
    private final int fracciones;
    private final int fraccionesNocturnas;
    private final long parqueoSinDescuento;   // con recargos y máximos
    private final long descuento;             // convenio eléctrico
    private final int kwhDecimas;
    private final long valorEnergia;
    private final long total;                 // ya redondeado

    public DetalleCobro(long minutos, int fracciones, int fraccionesNocturnas, long parqueoSinDescuento,
                        long descuento, int kwhDecimas, long valorEnergia, long total) {
        this.minutos = minutos;
        this.fracciones = fracciones;
        this.fraccionesNocturnas = fraccionesNocturnas;
        this.parqueoSinDescuento = parqueoSinDescuento;
        this.descuento = descuento;
        this.kwhDecimas = kwhDecimas;
        this.valorEnergia = valorEnergia;
        this.total = total;
    }

    public long getMinutos() {
        return minutos;
    }

    public int getFracciones() {
        return fracciones;
    }

    public int getFraccionesNocturnas() {
        return fraccionesNocturnas;
    }

    public long getParqueoSinDescuento() {
        return parqueoSinDescuento;
    }

    public long getDescuento() {
        return descuento;
    }

    public long getParqueo() {
        return parqueoSinDescuento - descuento;
    }

    public int getKwhDecimas() {
        return kwhDecimas;
    }

    public long getValorEnergia() {
        return valorEnergia;
    }

    public long getTotal() {
        return total;
    }
}
