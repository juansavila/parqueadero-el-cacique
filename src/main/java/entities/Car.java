package entities;

public class Car extends Vehicle {

    public static final String PLATE_PATTERN = "[A-Z]{3}[0-9]{3}";

    public Car(String plate, boolean electric) {
        super(plate, electric);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.CAR;
    }

    @Override
    public SpotType getSpotType() {
        return SpotType.CAR;
    }

    @Override
    public String getPlatePattern() {
        return PLATE_PATTERN;
    }

    @Override
    public long getFractionValue() {
        return 1200;
    }

    @Override
    public long getMaxPer24Hours() {
        return 25000;
    }
}
