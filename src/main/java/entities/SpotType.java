package entities;

// Los puestos del parqueadero: las camionetas usan puesto de carro
public enum SpotType {
    CAR(40),
    MOTORCYCLE(25);

    private final int capacity;

    SpotType(int capacity) {
        this.capacity = capacity;
    }

    public int getCapacity() {
        return capacity;
    }
}
