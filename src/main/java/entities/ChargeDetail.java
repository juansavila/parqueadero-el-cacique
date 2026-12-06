package entities;

/**
 * Desglose de la cuenta que se muestra al cobrar.
 */
public class ChargeDetail {

    private final long minutes;
    private final int fractions;
    private final int nightFractions;
    private final long parkingBeforeDiscount;   // con recargos y máximos
    private final long discount;                // convenio eléctrico
    private final int kwhTenths;
    private final long energyAmount;
    private final long total;                   // ya redondeado

    public ChargeDetail(long minutes, int fractions, int nightFractions, long parkingBeforeDiscount,
                        long discount, int kwhTenths, long energyAmount, long total) {
        this.minutes = minutes;
        this.fractions = fractions;
        this.nightFractions = nightFractions;
        this.parkingBeforeDiscount = parkingBeforeDiscount;
        this.discount = discount;
        this.kwhTenths = kwhTenths;
        this.energyAmount = energyAmount;
        this.total = total;
    }

    public long getMinutes() {
        return minutes;
    }

    public int getFractions() {
        return fractions;
    }

    public int getNightFractions() {
        return nightFractions;
    }

    public long getParkingBeforeDiscount() {
        return parkingBeforeDiscount;
    }

    public long getDiscount() {
        return discount;
    }

    public long getParking() {
        return parkingBeforeDiscount - discount;
    }

    public int getKwhTenths() {
        return kwhTenths;
    }

    public long getEnergyAmount() {
        return energyAmount;
    }

    public long getTotal() {
        return total;
    }
}
