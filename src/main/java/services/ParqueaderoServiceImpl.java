package services;

import entities.DetalleCobro;
import entities.EstadoTicket;
import entities.ResumenCierre;
import entities.Ticket;
import entities.TipoCupo;
import entities.TipoVehiculo;
import entities.Vehiculo;
import exceptions.FechaInvalidaException;
import exceptions.KwhInvalidoException;
import exceptions.ParqueaderoException;
import exceptions.SinCupoException;
import exceptions.VehiculoNoEncontradoException;
import exceptions.VehiculoYaAdentroException;
import repositories.CierreRepository;
import repositories.TicketRepository;
import utils.Validaciones;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

public class ParqueaderoServiceImpl implements IParqueaderoService {

    private final TicketRepository ticketRepository;
    private final CierreRepository cierreRepository;
    private final ICalculadoraCobro calculadora;

    public ParqueaderoServiceImpl(TicketRepository ticketRepository, CierreRepository cierreRepository,
                                  ICalculadoraCobro calculadora) {
        this.ticketRepository = ticketRepository;
        this.cierreRepository = cierreRepository;
        this.calculadora = calculadora;
    }

    @Override
    public List<String> cargarDatos() throws ParqueaderoException {
        ticketRepository.cargar();
        return ticketRepository.getAdvertencias();
    }

    @Override
    public Ticket registrarEntrada(String placa, TipoVehiculo tipo, boolean electrico, LocalDateTime fechaHora)
            throws ParqueaderoException {
        Vehiculo vehiculo = Validaciones.crearVehiculo(tipo, placa, electrico);
        if (buscarActivo(vehiculo.getPlaca()).isPresent()) {
            throw new VehiculoYaAdentroException("El vehículo " + vehiculo.getPlaca() + " ya está adentro.");
        }
        validarNoSeCruzaConVisitaAnterior(vehiculo.getPlaca(), fechaHora);
        if (cuposLibres(vehiculo.getTipoCupo()) <= 0) {
            throw new SinCupoException("No hay puestos libres de " + vehiculo.getTipoCupo().name().toLowerCase() + ".");
        }

        Ticket ticket = new Ticket(ticketRepository.generarId(), vehiculo, fechaHora);
        ticketRepository.agregar(ticket);
        guardarORevertir();
        return ticket;
    }

    @Override
    public DetalleCobro registrarSalida(String placa, LocalDateTime fechaHora, String kwhTexto)
            throws ParqueaderoException {
        Ticket ticket = obtenerActivo(placa);
        validarPosteriorAlIngreso(ticket, fechaHora, "La salida");

        int kwh = Validaciones.parsearKwh(kwhTexto);
        if (kwh > 0 && !ticket.getVehiculo().isElectrico()) {
            throw new KwhInvalidoException("El vehículo " + ticket.getVehiculo().getPlaca()
                    + " no es eléctrico, no puede tener kWh.");
        }

        DetalleCobro detalle = calculadora.calcular(ticket.getVehiculo(), ticket.getIngreso(), fechaHora, kwh);
        ticket.cerrar(fechaHora, kwh, detalle.getTotal());
        guardarORevertir();
        return detalle;
    }

    @Override
    public Ticket anularRegistro(String placa, LocalDateTime fechaHora) throws ParqueaderoException {
        Ticket ticket = obtenerActivo(placa);
        validarPosteriorAlIngreso(ticket, fechaHora, "La anulación");
        ticket.anular(fechaHora);
        guardarORevertir();
        return ticket;
    }

    @Override
    public Path generarCierre(LocalDate fecha) throws ParqueaderoException {
        ResumenCierre resumen = new ResumenCierre(fecha);
        for (Ticket t : ticketRepository.listarTodos()) {
            // Se cuenta por el día de salida; los anulados y los activos no cuentan
            if (t.getEstado() == EstadoTicket.CERRADO && t.getSalida().toLocalDate().equals(fecha)) {
                resumen.agregar(t, t.getKwhDecimas() * 900L / 10);
            }
        }
        return cierreRepository.guardar(resumen);
    }

    @Override
    public Optional<Ticket> buscarActivo(String placa) {
        String normalizada = Validaciones.normalizarPlaca(placa);
        return ticketRepository.listarTodos().stream()
                .filter(Ticket::isActivo)
                .filter(t -> t.getVehiculo().getPlaca().equals(normalizada))
                .findFirst();
    }

    @Override
    public List<Ticket> listarActivos() {
        return ticketRepository.listarTodos().stream().filter(Ticket::isActivo).collect(Collectors.toList());
    }

    @Override
    public int cuposLibres(TipoCupo tipoCupo) {
        long ocupados = listarActivos().stream()
                .filter(t -> t.getVehiculo().getTipoCupo() == tipoCupo)
                .count();
        return tipoCupo.getCapacidad() - (int) ocupados;
    }

    // ===================== Ayudantes =====================

    private Ticket obtenerActivo(String placa) throws VehiculoNoEncontradoException {
        return buscarActivo(placa).orElseThrow(() -> new VehiculoNoEncontradoException(
                "La placa '" + placa + "' no está adentro del parqueadero."));
    }

    private void validarPosteriorAlIngreso(Ticket ticket, LocalDateTime fechaHora, String accion)
            throws FechaInvalidaException {
        if (fechaHora.isBefore(ticket.getIngreso())) {
            throw new FechaInvalidaException(accion + " (" + fechaHora.format(Ticket.FORMATO_FECHA)
                    + ") no puede ser antes del ingreso (" + ticket.getIngreso().format(Ticket.FORMATO_FECHA) + ").");
        }
    }

    // Un vehículo no puede volver a entrar antes de la hora en que salió la vez anterior
    private void validarNoSeCruzaConVisitaAnterior(String placa, LocalDateTime fechaHora) throws FechaInvalidaException {
        for (Ticket t : ticketRepository.listarTodos()) {
            if (t.getVehiculo().getPlaca().equals(placa) && t.getEstado() == EstadoTicket.CERRADO
                    && fechaHora.isBefore(t.getSalida())) {
                throw new FechaInvalidaException("El vehículo " + placa + " salió el "
                        + t.getSalida().format(Ticket.FORMATO_FECHA) + "; no puede entrar antes de esa hora.");
            }
        }
    }

    // Si no se pudo escribir el archivo, se vuelve al último estado guardado
    private void guardarORevertir() throws ParqueaderoException {
        try {
            ticketRepository.guardar();
        } catch (ParqueaderoException e) {
            ticketRepository.cargar();
            throw e;
        }
    }
}
