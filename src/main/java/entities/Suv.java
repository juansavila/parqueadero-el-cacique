package entities;

/**
 * Camioneta: "es un carro grande". Ocupa puesto de carro (lo hereda)
 * pero paga más y no tiene convenio eléctrico.
 */
public class Suv extends Car {

    public Suv(String plate) {
        // El convenio eléctrico no aplica a camionetas
        super(plate, false);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.SUV;
    }

    @Override
    public long getFractionValue() {
        // 25 % más que un carro
        return super.getFractionValue() * 125 / 100;
    }

    @Override
    public long getMaxPer24Hours() {
        return 30000;
    }
}
