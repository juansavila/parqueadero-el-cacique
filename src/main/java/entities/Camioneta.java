package entities;

/**
 * "Una camioneta es un carro grande": ocupa puesto de carro (lo hereda)
 * pero paga más y no tiene convenio eléctrico.
 */
public class Camioneta extends Carro {

    public Camioneta(String placa) {
        // El convenio eléctrico no aplica a camionetas
        super(placa, false);
    }

    @Override
    public TipoVehiculo getTipo() {
        return TipoVehiculo.CAMIONETA;
    }

    @Override
    public long getValorFraccion() {
        // 25 % más que un carro
        return super.getValorFraccion() * 125 / 100;
    }

    @Override
    public long getMaximoPor24Horas() {
        return 30000;
    }
}
