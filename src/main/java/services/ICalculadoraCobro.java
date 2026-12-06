package services;

import entities.DetalleCobro;
import entities.Vehiculo;

import java.time.LocalDateTime;

public interface ICalculadoraCobro {

    DetalleCobro calcular(Vehiculo vehiculo, LocalDateTime ingreso, LocalDateTime salida, int kwhDecimas);
}
