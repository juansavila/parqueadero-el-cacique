package services;

import entities.DetalleCobro;
import entities.Ticket;
import entities.TipoCupo;
import entities.TipoVehiculo;
import exceptions.ParqueaderoException;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface IParqueaderoService {

    // Carga los datos guardados y devuelve los avisos para el usuario (líneas dañadas, archivo renombrado...)
    List<String> cargarDatos() throws ParqueaderoException;

    Ticket registrarEntrada(String placa, TipoVehiculo tipo, boolean electrico, LocalDateTime fechaHora)
            throws ParqueaderoException;

    DetalleCobro registrarSalida(String placa, LocalDateTime fechaHora, String kwhTexto) throws ParqueaderoException;

    Ticket anularRegistro(String placa, LocalDateTime fechaHora) throws ParqueaderoException;

    Path generarCierre(LocalDate fecha) throws ParqueaderoException;

    Optional<Ticket> buscarActivo(String placa);

    List<Ticket> listarActivos();

    int cuposLibres(TipoCupo tipoCupo);
}
