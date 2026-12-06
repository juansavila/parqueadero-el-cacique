# Parqueadero El Cacique

Aplicación de escritorio en **Java + JavaFX** para controlar los cupos, cobrar y llevar el registro
del parqueadero "El Cacique" (Valledupar). Parcial final de Programación de Computadores II — UPC.

## Arquitectura en capas

```
src/main/java
├── Main.java            → punto de entrada (lanza la aplicación JavaFX)
├── ui/                  → capa de presentación (ventana JavaFX)
├── services/            → reglas de negocio (interfaces I*Service + implementaciones)
├── repositories/        → manejo de archivos de texto (tickets.csv, errores.log, cierres)
├── entities/            → modelo del dominio (Vehiculo, Carro, Camioneta, Moto, Ticket...)
├── exceptions/          → excepciones propias del negocio
└── utils/               → validaciones de placa, fecha y kWh
```

| Concepto | Dónde se ve |
|---|---|
| Clase abstracta | `Vehiculo` (no existe un "vehículo" a secas) |
| Interfaces | `ITarifa`, `IParqueaderoService`, `ICalculadoraCobro` |
| Herencia | `Carro`, `Moto` → `Vehiculo`; `Camioneta` → `Carro` (ocupa puesto de carro, paga más) |
| Polimorfismo | La calculadora cobra cualquier `Vehiculo` usando su tarifa, máximo y convenio |
| Encapsulamiento | Atributos privados; el estado del `Ticket` solo cambia con `cerrar()` / `anular()` |
| Excepciones propias | `ParqueaderoException` y sus subclases |
| Archivos | `datos/tickets.csv`, `datos/errores.log`, `datos/cierre_AAAA-MM-DD.txt` |

## Ejecutar

Requisitos: JDK 21 o superior y Maven (IntelliJ ya trae Maven).

```bash
mvn javafx:run
```

En IntelliJ: abrir la carpeta del proyecto (se detecta el `pom.xml`) y ejecutar `Main`.
