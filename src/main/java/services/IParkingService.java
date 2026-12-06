package services;

import entities.ChargeDetail;
import entities.SpotType;
import entities.Ticket;
import entities.VehicleType;
import exceptions.ParkingException;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IParkingService {

    // Carga los datos guardados y devuelve los avisos para el usuario (líneas dañadas, archivo renombrado...)
    List<String> loadData() throws ParkingException;

    Ticket registerEntry(String plate, VehicleType type, boolean electric, LocalDateTime dateTime)
            throws ParkingException;

    ChargeDetail registerExit(String plate, LocalDateTime dateTime, String kwhText) throws ParkingException;

    Ticket voidEntry(String plate, LocalDateTime dateTime) throws ParkingException;

    Path generateClosing(LocalDate date) throws ParkingException;

    Optional<Ticket> findActive(String plate);

    List<Ticket> listActive();

    int freeSpots(SpotType spotType);
}
