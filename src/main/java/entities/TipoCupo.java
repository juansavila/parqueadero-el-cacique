package entities;

// Los puestos del parqueadero: las camionetas usan puesto de carro
public enum TipoCupo {
    CARRO(40),
    MOTO(25);

    private final int capacidad;

    TipoCupo(int capacidad) {
        this.capacidad = capacidad;
    }

    public int getCapacidad() {
        return capacidad;
    }
}
