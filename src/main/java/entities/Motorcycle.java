package entities;

public class Motorcycle extends Vehicle {

    public static final String PLATE_PATTERN = "[A-Z]{3}[0-9]{2}[A-Z]";

    public Motorcycle(String plate, boolean electric) {
        super(plate, electric);
    }

    @Override
    public VehicleType getType() {
        return VehicleType.MOTORCYCLE;
    }

    @Override
    public SpotType getSpotType() {
        return SpotType.MOTORCYCLE;
    }

    @Override
    public String getPlatePattern() {
        return PLATE_PATTERN;
    }

    @Override
    public long getFractionValue() {
        return 600;
    }

    @Override
    public long getMaxPer24Hours() {
        return 10000;
    }
}
