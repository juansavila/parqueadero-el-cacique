package entities;

/**
 * Lo que necesita la calculadora para cobrar un vehículo.
 * Cada tipo de vehículo define su propia tarifa.
 */
public interface ITarifa {

    // Valor de una fracción de 15 minutos en horario diurno
    long getValorFraccion();

    // Máximo a cobrar por cada bloque de 24 horas
    long getMaximoPor24Horas();

    // true si se le aplica el descuento del convenio eléctrico
    boolean aplicaConvenioElectrico();
}
