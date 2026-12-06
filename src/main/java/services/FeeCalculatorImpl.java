package services;

import entities.ChargeDetail;
import entities.Vehicle;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

/**
 * Aplica las reglas de cobro del parqueadero.
 */
public class FeeCalculatorImpl implements IFeeCalculator {

    private static final int FRACTION_MINUTES = 15;
    private static final int FREE_MINUTES = 10;
    private static final int FRACTIONS_PER_24H = 24 * 60 / FRACTION_MINUTES; // 96
    private static final int NIGHT_SURCHARGE_PERCENT = 20;
    private static final int NIGHT_START_HOUR = 22;
    private static final int NIGHT_END_HOUR = 6;     // hasta las 5:59
    private static final long KWH_PRICE = 900;
    private static final long ROUNDING = 50;

    @Override
    public ChargeDetail calculate(Vehicle vehicle, LocalDateTime entryTime, LocalDateTime exitTime, int kwhTenths) {
        long minutes = ChronoUnit.MINUTES.between(entryTime, exitTime);

        int fractions = 0;
        int nightFractions = 0;
        long parking = 0;

        // Los primeros 10 minutos son gratis; si se pasa, se cobra todo desde que entró
        if (minutes > FREE_MINUTES) {
            fractions = (int) ((minutes + FRACTION_MINUTES - 1) / FRACTION_MINUTES); // fracción que empieza se cobra
            long blockSubtotal = 0;
            for (int i = 0; i < fractions; i++) {
                // Cada 24 horas desde el ingreso empieza un bloque nuevo con su propio máximo
                if (i > 0 && i % FRACTIONS_PER_24H == 0) {
                    parking += Math.min(blockSubtotal, vehicle.getMaxPer24Hours());
                    blockSubtotal = 0;
                }
                LocalDateTime fractionStart = entryTime.plusMinutes((long) i * FRACTION_MINUTES);
                long value = vehicle.getFractionValue();
                if (isNight(fractionStart)) {
                    value = value * (100 + NIGHT_SURCHARGE_PERCENT) / 100;
                    nightFractions++;
                }
                blockSubtotal += value;
            }
            parking += Math.min(blockSubtotal, vehicle.getMaxPer24Hours());
        }

        // Convenio eléctrico: mitad del parqueo, ya con recargos y máximos
        long discount = vehicle.appliesElectricAgreement() ? parking / 2 : 0;

        // Energía: $900 por kWh, sin descuento (kwhTenths está en décimas)
        long energy = kwhTenths * KWH_PRICE / 10;

        long total = roundUp(parking - discount + energy);
        return new ChargeDetail(minutes, fractions, nightFractions, parking, discount, kwhTenths, energy, total);
    }

    private boolean isNight(LocalDateTime start) {
        int hour = start.getHour();
        return hour >= NIGHT_START_HOUR || hour < NIGHT_END_HOUR;
    }

    // Redondea hacia arriba al múltiplo de $50 (una sola vez, al final)
    private long roundUp(long value) {
        return (value + ROUNDING - 1) / ROUNDING * ROUNDING;
    }
}
