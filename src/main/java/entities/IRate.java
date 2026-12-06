package entities;

/**
 * Lo que necesita la calculadora para cobrar un vehículo.
 * Cada tipo de vehículo define su propia tarifa.
 */
public interface IRate {

    // Valor de una fracción de 15 minutos en horario diurno
    long getFractionValue();

    // Máximo a cobrar por cada bloque de 24 horas
    long getMaxPer24Hours();

    // true si se le aplica el descuento del convenio eléctrico
    boolean appliesElectricAgreement();
}
