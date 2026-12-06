package ui;

import entities.DetalleCobro;
import entities.Ticket;
import entities.TipoCupo;
import entities.TipoVehiculo;
import exceptions.ParqueaderoException;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.CheckBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.control.TitledPane;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import repositories.CierreRepository;
import repositories.ErrorLogRepository;
import repositories.TicketRepository;
import services.CalculadoraCobroImpl;
import services.IParqueaderoService;
import services.ParqueaderoServiceImpl;
import utils.Validaciones;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Capa de presentación: una sola ventana. Solo habla con IParqueaderoService.
 */
public class ParqueaderoApp extends Application {

    private static final String TITULO = "Parqueadero El Cacique";

    private IParqueaderoService service;

    // Fecha y hora
    private final RadioButton rbHoraPc = new RadioButton("Usar la hora del computador");
    private final RadioButton rbHoraManual = new RadioButton("Escribir fecha y hora:");
    private final TextField txtFechaManual = new TextField();

    // Entrada
    private final TextField txtPlacaEntrada = new TextField();
    private final ComboBox<TipoVehiculo> cbTipo = new ComboBox<>(FXCollections.observableArrayList(TipoVehiculo.values()));
    private final CheckBox chkElectrico = new CheckBox("Eléctrico (convenio Alcaldía)");

    // Salida / anulación
    private final TextField txtPlacaSalida = new TextField();
    private final Label lblVehiculoSalida = new Label();
    private final TextField txtKwh = new TextField();

    // Cierre
    private final DatePicker dpCierre = new DatePicker(LocalDate.now());

    // Estado
    private final Label lblCuposCarro = new Label();
    private final Label lblCuposMoto = new Label();
    private final TableView<Ticket> tabla = new TableView<>();
    private final TextArea txtDetalle = new TextArea();

    @Override
    public void start(Stage stage) {
        // La aplicación nunca se cierra por un error: cualquier excepción inesperada se muestra
        Thread.currentThread().setUncaughtExceptionHandler((t, e) ->
                mostrarError("Ocurrió un error inesperado: " + e));

        Path carpeta = Paths.get("datos");
        TicketRepository ticketRepository = new TicketRepository(carpeta, new ErrorLogRepository(carpeta));
        service = new ParqueaderoServiceImpl(ticketRepository, new CierreRepository(carpeta), new CalculadoraCobroImpl());

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));
        root.setTop(crearEncabezado());
        root.setLeft(crearFormularios());
        root.setCenter(crearTabla());
        root.setRight(crearPanelDetalle());

        stage.setTitle(TITULO);
        stage.setScene(new Scene(root, 1200, 680));
        stage.show();

        cargarDatos();
    }

    // ===================== Construcción de la pantalla =====================

    private VBox crearEncabezado() {
        Label titulo = new Label(TITULO);
        titulo.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        lblCuposCarro.setStyle("-fx-font-size: 15px;");
        lblCuposMoto.setStyle("-fx-font-size: 15px;");
        HBox cupos = new HBox(30, lblCuposCarro, lblCuposMoto);
        VBox box = new VBox(6, titulo, cupos);
        box.setPadding(new Insets(0, 0, 10, 0));
        return box;
    }

    private VBox crearFormularios() {
        // --- Fecha y hora ---
        ToggleGroup grupo = new ToggleGroup();
        rbHoraPc.setToggleGroup(grupo);
        rbHoraManual.setToggleGroup(grupo);
        rbHoraPc.setSelected(true);
        txtFechaManual.setPromptText("dd/MM/yyyy HH:mm");
        txtFechaManual.disableProperty().bind(rbHoraPc.selectedProperty());
        TitledPane paneFecha = new TitledPane("Fecha y hora de la operación",
                new VBox(6, rbHoraPc, rbHoraManual, txtFechaManual));
        paneFecha.setCollapsible(false);

        // --- Entrada ---
        txtPlacaEntrada.setPromptText("ABC123 o ABC12D");
        cbTipo.setValue(TipoVehiculo.CARRO);
        // Una camioneta no puede tener convenio eléctrico: se desactiva la casilla
        cbTipo.valueProperty().addListener((obs, viejo, nuevo) -> {
            boolean esCamioneta = nuevo == TipoVehiculo.CAMIONETA;
            if (esCamioneta) {
                chkElectrico.setSelected(false);
            }
            chkElectrico.setDisable(esCamioneta);
        });
        Button btnEntrada = new Button("Registrar entrada");
        btnEntrada.setMaxWidth(Double.MAX_VALUE);
        btnEntrada.setOnAction(e -> registrarEntrada());
        GridPane gEntrada = new GridPane();
        gEntrada.setHgap(8);
        gEntrada.setVgap(6);
        gEntrada.addRow(0, new Label("Placa:"), txtPlacaEntrada);
        gEntrada.addRow(1, new Label("Tipo:"), cbTipo);
        gEntrada.add(chkElectrico, 1, 2);
        gEntrada.add(btnEntrada, 0, 3, 2, 1);
        TitledPane paneEntrada = new TitledPane("Entrada", gEntrada);
        paneEntrada.setCollapsible(false);

        // --- Salida y anulación ---
        txtPlacaSalida.setPromptText("Placa del vehículo adentro");
        txtKwh.setPromptText("kWh cargados (ej: 12,5)");
        txtKwh.setDisable(true);
        txtPlacaSalida.textProperty().addListener((obs, viejo, nuevo) -> actualizarVehiculoSalida());
        Button btnSalida = new Button("Registrar salida y cobrar");
        btnSalida.setMaxWidth(Double.MAX_VALUE);
        btnSalida.setOnAction(e -> registrarSalida());
        Button btnAnular = new Button("Anular registro");
        btnAnular.setMaxWidth(Double.MAX_VALUE);
        btnAnular.setOnAction(e -> anularRegistro());
        GridPane gSalida = new GridPane();
        gSalida.setHgap(8);
        gSalida.setVgap(6);
        gSalida.addRow(0, new Label("Placa:"), txtPlacaSalida);
        gSalida.add(lblVehiculoSalida, 1, 1);
        gSalida.addRow(2, new Label("kWh:"), txtKwh);
        gSalida.add(btnSalida, 0, 3, 2, 1);
        gSalida.add(btnAnular, 0, 4, 2, 1);
        TitledPane paneSalida = new TitledPane("Salida / anulación", gSalida);
        paneSalida.setCollapsible(false);

        // --- Cierre ---
        Button btnCierre = new Button("Generar cierre de caja");
        btnCierre.setOnAction(e -> generarCierre());
        TitledPane paneCierre = new TitledPane("Cierre de caja", new HBox(8, dpCierre, btnCierre));
        paneCierre.setCollapsible(false);

        VBox box = new VBox(10, paneFecha, paneEntrada, paneSalida, paneCierre);
        box.setPrefWidth(340);
        box.setPadding(new Insets(0, 12, 0, 0));
        return box;
    }

    private VBox crearTabla() {
        tabla.getColumns().add(columna("Recibo", t -> t.getId()));
        tabla.getColumns().add(columna("Placa", t -> t.getVehiculo().getPlaca()));
        tabla.getColumns().add(columna("Tipo", t -> t.getVehiculo().getTipo().name()));
        tabla.getColumns().add(columna("Eléctrico", t -> t.getVehiculo().isElectrico() ? "Sí" : "No"));
        tabla.getColumns().add(columna("Ingreso", t -> t.getIngreso().format(Ticket.FORMATO_FECHA)));
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        tabla.setPlaceholder(new Label("No hay vehículos adentro"));
        // Al seleccionar un vehículo se llena la placa para la salida
        tabla.getSelectionModel().selectedItemProperty().addListener((obs, viejo, nuevo) -> {
            if (nuevo != null) {
                txtPlacaSalida.setText(nuevo.getVehiculo().getPlaca());
            }
        });
        Label titulo = new Label("Vehículos adentro");
        titulo.setStyle("-fx-font-weight: bold;");
        VBox box = new VBox(6, titulo, tabla);
        VBox.setVgrow(tabla, javafx.scene.layout.Priority.ALWAYS);
        return box;
    }

    private VBox crearPanelDetalle() {
        txtDetalle.setEditable(false);
        txtDetalle.setWrapText(true);
        txtDetalle.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 13px;");
        Label titulo = new Label("Detalle de la cuenta");
        titulo.setStyle("-fx-font-weight: bold;");
        VBox box = new VBox(6, titulo, txtDetalle);
        box.setPrefWidth(320);
        box.setPadding(new Insets(0, 0, 0, 12));
        VBox.setVgrow(txtDetalle, javafx.scene.layout.Priority.ALWAYS);
        box.setAlignment(Pos.TOP_LEFT);
        return box;
    }

    private TableColumn<Ticket, String> columna(String titulo, java.util.function.Function<Ticket, String> valor) {
        TableColumn<Ticket, String> col = new TableColumn<>(titulo);
        col.setCellValueFactory(c -> new SimpleStringProperty(valor.apply(c.getValue())));
        return col;
    }

    // ===================== Acciones =====================

    private void cargarDatos() {
        try {
            List<String> avisos = service.cargarDatos();
            if (!avisos.isEmpty()) {
                mostrarAviso(String.join("\n\n", avisos));
            }
        } catch (ParqueaderoException e) {
            mostrarError(e.getMessage());
        }
        refrescar();
    }

    private void registrarEntrada() {
        try {
            Ticket ticket = service.registrarEntrada(txtPlacaEntrada.getText(), cbTipo.getValue(),
                    chkElectrico.isSelected(), leerFechaHora());
            txtDetalle.setText("Entrada registrada\n\nRecibo:  " + ticket.getId()
                    + "\nVehículo: " + ticket.getVehiculo()
                    + "\nIngreso: " + ticket.getIngreso().format(Ticket.FORMATO_FECHA));
            txtPlacaEntrada.clear();
            refrescar();
        } catch (ParqueaderoException e) {
            mostrarError(e.getMessage());
        }
    }

    private void registrarSalida() {
        try {
            Optional<Ticket> ticket = service.buscarActivo(txtPlacaSalida.getText());
            DetalleCobro detalle = service.registrarSalida(txtPlacaSalida.getText(), leerFechaHora(), txtKwh.getText());
            txtDetalle.setText(formatearDetalle(ticket.orElseThrow(), detalle));
            txtPlacaSalida.clear();
            txtKwh.clear();
            refrescar();
        } catch (ParqueaderoException e) {
            mostrarError(e.getMessage());
        }
    }

    private void anularRegistro() {
        Optional<Ticket> ticket = service.buscarActivo(txtPlacaSalida.getText());
        if (ticket.isEmpty()) {
            mostrarError("La placa '" + txtPlacaSalida.getText() + "' no está adentro del parqueadero.");
            return;
        }
        Alert confirmar = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Anular el recibo " + ticket.get().getId() + " de " + ticket.get().getVehiculo().getPlaca()
                        + "? Se libera el puesto y no se cobra nada.", ButtonType.YES, ButtonType.NO);
        confirmar.setHeaderText(null);
        confirmar.setTitle(TITULO);
        if (confirmar.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            Ticket anulado = service.anularRegistro(txtPlacaSalida.getText(), leerFechaHora());
            txtDetalle.setText("Registro anulado\n\nRecibo:  " + anulado.getId()
                    + "\nVehículo: " + anulado.getVehiculo()
                    + "\nAnulado: " + anulado.getSalida().format(Ticket.FORMATO_FECHA));
            txtPlacaSalida.clear();
            refrescar();
        } catch (ParqueaderoException e) {
            mostrarError(e.getMessage());
        }
    }

    private void generarCierre() {
        if (dpCierre.getValue() == null) {
            mostrarError("Seleccione el día del cierre.");
            return;
        }
        try {
            Path archivo = service.generarCierre(dpCierre.getValue());
            mostrarAviso("Cierre de caja generado en:\n" + archivo.toAbsolutePath());
        } catch (ParqueaderoException e) {
            mostrarError(e.getMessage());
        }
    }

    // ===================== Ayudantes =====================

    private LocalDateTime leerFechaHora() throws ParqueaderoException {
        if (rbHoraPc.isSelected()) {
            return LocalDateTime.now().withSecond(0).withNano(0);
        }
        return Validaciones.parsearFecha(txtFechaManual.getText());
    }

    // El campo kWh solo se habilita si la placa corresponde a un eléctrico que está adentro
    private void actualizarVehiculoSalida() {
        Optional<Ticket> ticket = service.buscarActivo(txtPlacaSalida.getText());
        boolean electrico = ticket.map(t -> t.getVehiculo().isElectrico()).orElse(false);
        txtKwh.setDisable(!electrico);
        if (!electrico) {
            txtKwh.clear();
        }
        lblVehiculoSalida.setText(ticket.map(t -> t.getId() + " - " + t.getVehiculo()).orElse(
                txtPlacaSalida.getText().isBlank() ? "" : "No está adentro"));
    }

    private void refrescar() {
        tabla.setItems(FXCollections.observableArrayList(service.listarActivos()));
        lblCuposCarro.setText("Puestos libres carros/camionetas: " + service.cuposLibres(TipoCupo.CARRO)
                + " de " + TipoCupo.CARRO.getCapacidad());
        lblCuposMoto.setText("Puestos libres motos: " + service.cuposLibres(TipoCupo.MOTO)
                + " de " + TipoCupo.MOTO.getCapacidad());
        actualizarVehiculoSalida();
    }

    private String formatearDetalle(Ticket ticket, DetalleCobro d) {
        long horas = d.getMinutos() / 60;
        long minutos = d.getMinutos() % 60;
        StringBuilder sb = new StringBuilder();
        sb.append("Recibo:     ").append(ticket.getId()).append('\n');
        sb.append("Vehículo:   ").append(ticket.getVehiculo()).append('\n');
        sb.append("Ingreso:    ").append(ticket.getIngreso().format(Ticket.FORMATO_FECHA)).append('\n');
        sb.append("Salida:     ").append(ticket.getSalida().format(Ticket.FORMATO_FECHA)).append("\n\n");
        sb.append("Tiempo:     ").append(horas).append(" h ").append(minutos).append(" min\n");
        sb.append("Fracciones: ").append(d.getFracciones()).append('\n');
        sb.append("Nocturnas:  ").append(d.getFraccionesNocturnas()).append("\n\n");
        sb.append("Parqueo:    ").append(pesos(d.getParqueoSinDescuento())).append('\n');
        sb.append("Descuento:  -").append(pesos(d.getDescuento())).append('\n');
        sb.append("Energía:    ").append(pesos(d.getValorEnergia()))
                .append(" (").append(Ticket.formatearKwh(d.getKwhDecimas())).append(" kWh)\n");
        sb.append("--------------------------\n");
        sb.append("TOTAL:      ").append(pesos(d.getTotal()));
        return sb.toString();
    }

    private String pesos(long valor) {
        DecimalFormatSymbols simbolos = new DecimalFormatSymbols();
        simbolos.setGroupingSeparator('.');
        return "$" + new DecimalFormat("#,##0", simbolos).format(valor);
    }

    private void mostrarError(String mensaje) {
        Runnable r = () -> {
            Alert alert = new Alert(Alert.AlertType.ERROR, mensaje, ButtonType.OK);
            alert.setHeaderText(null);
            alert.setTitle(TITULO);
            alert.showAndWait();
        };
        if (Platform.isFxApplicationThread()) {
            r.run();
        } else {
            Platform.runLater(r);
        }
    }

    private void mostrarAviso(String mensaje) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, mensaje, ButtonType.OK);
        alert.setHeaderText(null);
        alert.setTitle(TITULO);
        alert.showAndWait();
    }
}
