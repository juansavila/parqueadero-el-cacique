package entities;

public class Carro extends Vehiculo {

    public static final String PATRON_PLACA = "[A-Z]{3}[0-9]{3}";

    public Carro(String placa, boolean electrico) {
        super(placa, electrico);
    }

    @Override
    public TipoVehiculo getTipo() {
        return TipoVehiculo.CARRO;
    }

    @Override
    public TipoCupo getTipoCupo() {
        return TipoCupo.CARRO;
    }

    @Override
    public String getPatronPlaca() {
        return PATRON_PLACA;
    }

    @Override
    public long getValorFraccion() {
        return 1200;
    }

    @Override
    public long getMaximoPor24Horas() {
        return 25000;
    }
}
