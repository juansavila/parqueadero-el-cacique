package services;

import entities.ChargeDetail;
import entities.DailyClosing;
import entities.SpotType;
import entities.Ticket;
import entities.TicketStatus;
import entities.Vehicle;
import entities.VehicleType;
import exceptions.InvalidDateException;
import exceptions.InvalidKwhException;
import exceptions.NoSpotAvailableException;
import exceptions.ParkingException;
import exceptions.VehicleAlreadyInsideException;
import exceptions.VehicleNotFoundException;
import repositories.ClosingRepository;
import repositories.TicketRepository;
import utils.Validations;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class ParkingServiceImpl implements IParkingService {

    private final TicketRepository ticketRepository;
    private final ClosingRepository closingRepository;
    private final IFeeCalculator calculator;

    public ParkingServiceImpl(TicketRepository ticketRepository, ClosingRepository closingRepository,
                              IFeeCalculator calculator) {
        this.ticketRepository = ticketRepository;
        this.closingRepository = closingRepository;
        this.calculator = calculator;
    }

    @Override
    public List<String> loadData() throws ParkingException {
        ticketRepository.load();
        return ticketRepository.getWarnings();
    }

    @Override
    public Ticket registerEntry(String plate, VehicleType type, boolean electric, LocalDateTime dateTime)
            throws ParkingException {
        Vehicle vehicle = Validations.createVehicle(type, plate, electric);
        if (findActive(vehicle.getPlate()).isPresent()) {
            throw new VehicleAlreadyInsideException("El vehículo " + vehicle.getPlate() + " ya está adentro.");
        }
        validateNoOverlapWithPreviousVisit(vehicle.getPlate(), dateTime);
        if (freeSpots(vehicle.getSpotType()) <= 0) {
            String spotName = vehicle.getSpotType() == SpotType.CAR ? "carros" : "motos";
            throw new NoSpotAvailableException("No hay puestos libres de " + spotName + ".");
        }

        Ticket ticket = new Ticket(ticketRepository.generateId(), vehicle, dateTime);
        ticketRepository.add(ticket);
        saveOrRollback();
        return ticket;
    }

    @Override
    public ChargeDetail registerExit(String plate, LocalDateTime dateTime, String kwhText)
            throws ParkingException {
        Ticket ticket = getActive(plate);
        validateAfterEntry(ticket, dateTime, "La salida");

        int kwh = Validations.parseKwh(kwhText);
        if (kwh > 0 && !ticket.getVehicle().isElectric()) {
            throw new InvalidKwhException("El vehículo " + ticket.getVehicle().getPlate()
                    + " no es eléctrico, no puede tener kWh.");
        }

        ChargeDetail detail = calculator.calculate(ticket.getVehicle(), ticket.getEntryTime(), dateTime, kwh);
        ticket.close(dateTime, kwh, detail.getTotal());
        saveOrRollback();
        return detail;
    }

    @Override
    public Ticket voidEntry(String plate, LocalDateTime dateTime) throws ParkingException {
        Ticket ticket = getActive(plate);
        validateAfterEntry(ticket, dateTime, "La anulación");
        ticket.voidTicket(dateTime);
        saveOrRollback();
        return ticket;
    }

    @Override
    public Path generateClosing(LocalDate date) throws ParkingException {
        DailyClosing closing = new DailyClosing(date);
        for (Ticket t : ticketRepository.findAll()) {
            // Se cuenta por el día de salida; los anulados y los activos no cuentan
            if (t.getStatus() == TicketStatus.CLOSED && t.getExitTime().toLocalDate().equals(date)) {
                closing.add(t, t.getKwhTenths() * 900L / 10);
            }
        }
        return closingRepository.save(closing);
    }

    @Override
    public Optional<Ticket> findActive(String plate) {
        String normalized = Validations.normalizePlate(plate);
        return ticketRepository.findAll().stream()
                .filter(Ticket::isActive)
                .filter(t -> t.getVehicle().getPlate().equals(normalized))
                .findFirst();
    }

    @Override
    public List<Ticket> listActive() {
        return ticketRepository.findAll().stream().filter(Ticket::isActive).collect(Collectors.toList());
    }

    @Override
    public int freeSpots(SpotType spotType) {
        long occupied = listActive().stream()
                .filter(t -> t.getVehicle().getSpotType() == spotType)
                .count();
        return spotType.getCapacity() - (int) occupied;
    }

    // ===================== Ayudantes =====================

    private Ticket getActive(String plate) throws VehicleNotFoundException {
        return findActive(plate).orElseThrow(() -> new VehicleNotFoundException(
                "La placa '" + plate + "' no está adentro del parqueadero."));
    }

    private void validateAfterEntry(Ticket ticket, LocalDateTime dateTime, String action)
            throws InvalidDateException {
        if (dateTime.isBefore(ticket.getEntryTime())) {
            throw new InvalidDateException(action + " (" + dateTime.format(Ticket.DATE_FORMAT)
                    + ") no puede ser antes del ingreso (" + ticket.getEntryTime().format(Ticket.DATE_FORMAT) + ").");
        }
    }

    // Un vehículo no puede volver a entrar antes de la hora en que salió la vez anterior
    private void validateNoOverlapWithPreviousVisit(String plate, LocalDateTime dateTime) throws InvalidDateException {
        for (Ticket t : ticketRepository.findAll()) {
            if (t.getVehicle().getPlate().equals(plate) && t.getStatus() == TicketStatus.CLOSED
                    && dateTime.isBefore(t.getExitTime())) {
                throw new InvalidDateException("El vehículo " + plate + " salió el "
                        + t.getExitTime().format(Ticket.DATE_FORMAT) + "; no puede entrar antes de esa hora.");
            }
        }
    }

    // Si no se pudo escribir el archivo, se vuelve al último estado guardado
    private void saveOrRollback() throws ParkingException {
        try {
            ticketRepository.save();
        } catch (ParkingException e) {
            ticketRepository.load();
            throw e;
        }
    }
}
