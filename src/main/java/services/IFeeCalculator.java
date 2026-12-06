package services;

import entities.ChargeDetail;
import entities.Vehicle;

import java.time.LocalDateTime;

public interface IFeeCalculator {

    ChargeDetail calculate(Vehicle vehicle, LocalDateTime entryTime, LocalDateTime exitTime, int kwhTenths);
}
