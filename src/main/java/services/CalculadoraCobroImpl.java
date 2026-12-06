package services;

import entities.DetalleCobro;
import entities.Vehiculo;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Aplica las reglas de cobro del parqueadero.
 */
public class CalculadoraCobroImpl implements ICalculadoraCobro {

    private static final int MINUTOS_FRACCION = 15;
    private static final int MINUTOS_GRATIS = 10;
    private static final int FRACCIONES_POR_24H = 24 * 60 / MINUTOS_FRACCION; // 96
    private static final int RECARGO_NOCTURNO_PORCENTAJE = 20;
    private static final int HORA_INICIO_NOCHE = 22;
    private static final int HORA_FIN_NOCHE = 6;     // hasta las 5:59
    private static final long VALOR_KWH = 900;
    private static final long REDONDEO = 50;

    @Override
    public DetalleCobro calcular(Vehiculo vehiculo, LocalDateTime ingreso, LocalDateTime salida, int kwhDecimas) {
        long minutos = ChronoUnit.MINUTES.between(ingreso, salida);

        int fracciones = 0;
        int nocturnas = 0;
        long parqueo = 0;

        // Los primeros 10 minutos son gratis; si se pasa, se cobra todo desde que entró
        if (minutos > MINUTOS_GRATIS) {
            fracciones = (int) ((minutos + MINUTOS_FRACCION - 1) / MINUTOS_FRACCION); // fracción que empieza se cobra
            long subtotalBloque = 0;
            for (int i = 0; i < fracciones; i++) {
                // Cada 24 horas desde el ingreso empieza un bloque nuevo con su propio máximo
                if (i > 0 && i % FRACCIONES_POR_24H == 0) {
                    parqueo += Math.min(subtotalBloque, vehiculo.getMaximoPor24Horas());
                    subtotalBloque = 0;
                }
                LocalDateTime inicioFraccion = ingreso.plusMinutes((long) i * MINUTOS_FRACCION);
                long valor = vehiculo.getValorFraccion();
                if (esNocturna(inicioFraccion)) {
                    valor = valor * (100 + RECARGO_NOCTURNO_PORCENTAJE) / 100;
                    nocturnas++;
                }
                subtotalBloque += valor;
            }
            parqueo += Math.min(subtotalBloque, vehiculo.getMaximoPor24Horas());
        }

        // Convenio eléctrico: mitad del parqueo, ya con recargos y máximos
        long descuento = vehiculo.aplicaConvenioElectrico() ? parqueo / 2 : 0;

        // Energía: $900 por kWh, sin descuento (kwhDecimas está en décimas)
        long energia = kwhDecimas * VALOR_KWH / 10;

        long total = redondearArriba(parqueo - descuento + energia);
        return new DetalleCobro(minutos, fracciones, nocturnas, parqueo, descuento, kwhDecimas, energia, total);
    }

    private boolean esNocturna(LocalDateTime inicio) {
        int hora = inicio.getHour();
        return hora >= HORA_INICIO_NOCHE || hora < HORA_FIN_NOCHE;
    }

    // Redondea hacia arriba al múltiplo de $50 (una sola vez, al final)
    private long redondearArriba(long valor) {
        return (valor + REDONDEO - 1) / REDONDEO * REDONDEO;
    }
}
