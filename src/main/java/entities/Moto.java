package entities;

public class Moto extends Vehiculo {

    public static final String PATRON_PLACA = "[A-Z]{3}[0-9]{2}[A-Z]";

    public Moto(String placa, boolean electrico) {
        super(placa, electrico);
    }

    @Override
    public TipoVehiculo getTipo() {
        return TipoVehiculo.MOTO;
    }

    @Override
    public TipoCupo getTipoCupo() {
        return TipoCupo.MOTO;
    }

    @Override
    public String getPatronPlaca() {
        return PATRON_PLACA;
    }

    @Override
    public long getValorFraccion() {
        return 600;
    }

    @Override
    public long getMaximoPor24Horas() {
        return 10000;
    }
}
