package ui;

import entities.ChargeDetail;
import entities.SpotType;
import entities.Ticket;
import entities.VehicleType;
import exceptions.ParkingException;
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
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import repositories.ClosingRepository;
import repositories.ErrorLogRepository;
import repositories.TicketRepository;
import services.FeeCalculatorImpl;
import services.IParkingService;
import services.ParkingServiceImpl;
import utils.Validations;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Capa de presentación: una sola ventana. Solo habla con IParkingService.
 */
public class ParkingApp extends Application {

    private static final String TITLE = "Parqueadero El Cacique";

    private IParkingService service;

    // Fecha y hora
    private final RadioButton rbComputerTime = new RadioButton("Usar la hora del computador");
    private final RadioButton rbManualTime = new RadioButton("Escribir fecha y hora:");
    private final TextField txtManualDate = new TextField();

    // Entrada
    private final TextField txtEntryPlate = new TextField();
    private final ComboBox<VehicleType> cbType = new ComboBox<>(FXCollections.observableArrayList(VehicleType.values()));
    private final CheckBox chkElectric = new CheckBox("Eléctrico (convenio Alcaldía)");

    // Salida / anulación
    private final TextField txtExitPlate = new TextField();
    private final Label lblExitVehicle = new Label();
    private final TextField txtKwh = new TextField();

    // Cierre
    private final DatePicker dpClosing = new DatePicker(LocalDate.now());

    // Estado
    private final Label lblCarSpots = new Label();
    private final Label lblMotorcycleSpots = new Label();
    private final TableView<Ticket> table = new TableView<>();
    private final TextArea txtDetail = new TextArea();

    @Override
    public void start(Stage stage) {
        // La aplicación nunca se cierra por un error: cualquier excepción inesperada se muestra
        Thread.currentThread().setUncaughtExceptionHandler((t, e) ->
                showError("Ocurrió un error inesperado: " + e));

        Path folder = Paths.get("datos");
        TicketRepository ticketRepository = new TicketRepository(folder, new ErrorLogRepository(folder));
        service = new ParkingServiceImpl(ticketRepository, new ClosingRepository(folder), new FeeCalculatorImpl());

        BorderPane root = new BorderPane();
        root.setPadding(new Insets(12));
        root.setTop(createHeader());
        root.setLeft(createForms());
        root.setCenter(createTable());
        root.setRight(createDetailPanel());

        stage.setTitle(TITLE);
        stage.setScene(new Scene(root, 1200, 680));
        stage.show();

        loadData();
    }

    // ===================== Construcción de la pantalla =====================

    private VBox createHeader() {
        Label title = new Label(TITLE);
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");
        lblCarSpots.setStyle("-fx-font-size: 15px;");
        lblMotorcycleSpots.setStyle("-fx-font-size: 15px;");
        HBox spots = new HBox(30, lblCarSpots, lblMotorcycleSpots);
        VBox box = new VBox(6, title, spots);
        box.setPadding(new Insets(0, 0, 10, 0));
        return box;
    }

    private VBox createForms() {
        // --- Fecha y hora ---
        ToggleGroup group = new ToggleGroup();
        rbComputerTime.setToggleGroup(group);
        rbManualTime.setToggleGroup(group);
        rbComputerTime.setSelected(true);
        txtManualDate.setPromptText("dd/MM/yyyy HH:mm");
        txtManualDate.disableProperty().bind(rbComputerTime.selectedProperty());
        TitledPane datePane = new TitledPane("Fecha y hora de la operación",
                new VBox(6, rbComputerTime, rbManualTime, txtManualDate));
        datePane.setCollapsible(false);

        // --- Entrada ---
        txtEntryPlate.setPromptText("ABC123 o ABC12D");
        cbType.setValue(VehicleType.CAR);
        // Una camioneta no puede tener convenio eléctrico: se desactiva la casilla
        cbType.valueProperty().addListener((obs, oldValue, newValue) -> {
            boolean isSuv = newValue == VehicleType.SUV;
            if (isSuv) {
                chkElectric.setSelected(false);
            }
            chkElectric.setDisable(isSuv);
        });
        Button btnEntry = new Button("Registrar entrada");
        btnEntry.setMaxWidth(Double.MAX_VALUE);
        btnEntry.setOnAction(e -> registerEntry());
        GridPane entryGrid = new GridPane();
        entryGrid.setHgap(8);
        entryGrid.setVgap(6);
        entryGrid.addRow(0, new Label("Placa:"), txtEntryPlate);
        entryGrid.addRow(1, new Label("Tipo:"), cbType);
        entryGrid.add(chkElectric, 1, 2);
        entryGrid.add(btnEntry, 0, 3, 2, 1);
        TitledPane entryPane = new TitledPane("Entrada", entryGrid);
        entryPane.setCollapsible(false);

        // --- Salida y anulación ---
        txtExitPlate.setPromptText("Placa del vehículo adentro");
        txtKwh.setPromptText("kWh cargados (ej: 12,5)");
        txtKwh.setDisable(true);
        txtExitPlate.textProperty().addListener((obs, oldValue, newValue) -> updateExitVehicle());
        Button btnExit = new Button("Registrar salida y cobrar");
        btnExit.setMaxWidth(Double.MAX_VALUE);
        btnExit.setOnAction(e -> registerExit());
        Button btnVoid = new Button("Anular registro");
        btnVoid.setMaxWidth(Double.MAX_VALUE);
        btnVoid.setOnAction(e -> voidEntry());
        GridPane exitGrid = new GridPane();
        exitGrid.setHgap(8);
        exitGrid.setVgap(6);
        exitGrid.addRow(0, new Label("Placa:"), txtExitPlate);
        exitGrid.add(lblExitVehicle, 1, 1);
        exitGrid.addRow(2, new Label("kWh:"), txtKwh);
        exitGrid.add(btnExit, 0, 3, 2, 1);
        exitGrid.add(btnVoid, 0, 4, 2, 1);
        TitledPane exitPane = new TitledPane("Salida / anulación", exitGrid);
        exitPane.setCollapsible(false);

        // --- Cierre ---
        Button btnClosing = new Button("Generar cierre de caja");
        btnClosing.setOnAction(e -> generateClosing());
        TitledPane closingPane = new TitledPane("Cierre de caja", new HBox(8, dpClosing, btnClosing));
        closingPane.setCollapsible(false);

        VBox box = new VBox(10, datePane, entryPane, exitPane, closingPane);
        box.setPrefWidth(340);
        box.setPadding(new Insets(0, 12, 0, 0));
        return box;
    }

    private VBox createTable() {
        table.getColumns().add(column("Recibo", t -> t.getId()));
        table.getColumns().add(column("Placa", t -> t.getVehicle().getPlate()));
        table.getColumns().add(column("Tipo", t -> t.getVehicle().getType().getCode()));
        table.getColumns().add(column("Eléctrico", t -> t.getVehicle().isElectric() ? "Sí" : "No"));
        table.getColumns().add(column("Ingreso", t -> t.getEntryTime().format(Ticket.DATE_FORMAT)));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY_FLEX_LAST_COLUMN);
        table.setPlaceholder(new Label("No hay vehículos adentro"));
        // Al seleccionar un vehículo se llena la placa para la salida
        table.getSelectionModel().selectedItemProperty().addListener((obs, oldValue, newValue) -> {
            if (newValue != null) {
                txtExitPlate.setText(newValue.getVehicle().getPlate());
            }
        });
        Label title = new Label("Vehículos adentro");
        title.setStyle("-fx-font-weight: bold;");
        VBox box = new VBox(6, title, table);
        VBox.setVgrow(table, Priority.ALWAYS);
        return box;
    }

    private VBox createDetailPanel() {
        txtDetail.setEditable(false);
        txtDetail.setWrapText(true);
        txtDetail.setStyle("-fx-font-family: 'Consolas', monospace; -fx-font-size: 13px;");
        Label title = new Label("Detalle de la cuenta");
        title.setStyle("-fx-font-weight: bold;");
        VBox box = new VBox(6, title, txtDetail);
        box.setPrefWidth(320);
        box.setPadding(new Insets(0, 0, 0, 12));
        VBox.setVgrow(txtDetail, Priority.ALWAYS);
        box.setAlignment(Pos.TOP_LEFT);
        return box;
    }

    private TableColumn<Ticket, String> column(String title, Function<Ticket, String> value) {
        TableColumn<Ticket, String> col = new TableColumn<>(title);
        col.setCellValueFactory(c -> new SimpleStringProperty(value.apply(c.getValue())));
        return col;
    }

    // ===================== Acciones =====================

    private void loadData() {
        try {
            List<String> warnings = service.loadData();
            if (!warnings.isEmpty()) {
                showInfo(String.join("\n\n", warnings));
            }
        } catch (ParkingException e) {
            showError(e.getMessage());
        }
        refresh();
    }

    private void registerEntry() {
        try {
            Ticket ticket = service.registerEntry(txtEntryPlate.getText(), cbType.getValue(),
                    chkElectric.isSelected(), readDateTime());
            txtDetail.setText("Entrada registrada\n\nRecibo:  " + ticket.getId()
                    + "\nVehículo: " + ticket.getVehicle()
                    + "\nIngreso: " + ticket.getEntryTime().format(Ticket.DATE_FORMAT));
            txtEntryPlate.clear();
            refresh();
        } catch (ParkingException e) {
            showError(e.getMessage());
        }
    }

    private void registerExit() {
        try {
            Optional<Ticket> ticket = service.findActive(txtExitPlate.getText());
            ChargeDetail detail = service.registerExit(txtExitPlate.getText(), readDateTime(), txtKwh.getText());
            txtDetail.setText(formatDetail(ticket.orElseThrow(), detail));
            txtExitPlate.clear();
            txtKwh.clear();
            refresh();
        } catch (ParkingException e) {
            showError(e.getMessage());
        }
    }

    private void voidEntry() {
        Optional<Ticket> ticket = service.findActive(txtExitPlate.getText());
        if (ticket.isEmpty()) {
            showError("La placa '" + txtExitPlate.getText() + "' no está adentro del parqueadero.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Anular el recibo " + ticket.get().getId() + " de " + ticket.get().getVehicle().getPlate()
                        + "? Se libera el puesto y no se cobra nada.", ButtonType.YES, ButtonType.NO);
        confirm.setHeaderText(null);
        confirm.setTitle(TITLE);
        if (confirm.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) {
            return;
        }
        try {
            Ticket voided = service.voidEntry(txtExitPlate.getText(), readDateTime());
            txtDetail.setText("Registro anulado\n\nRecibo:  " + voided.getId()
                    + "\nVehículo: " + voided.getVehicle()
                    + "\nAnulado: " + voided.getExitTime().format(Ticket.DATE_FORMAT));
            txtExitPlate.clear();
            refresh();
        } catch (ParkingException e) {
            showError(e.getMessage());
        }
    }

    private void generateClosing() {
        if (dpClosing.getValue() == null) {
            showError("Seleccione el día del cierre.");
            return;
        }
        try {
            Path file = service.generateClosing(dpClosing.getValue());
            showInfo("Cierre de caja generado en:\n" + file.toAbsolutePath());
        } catch (ParkingException e) {
            showError(e.getMessage());
        }
    }

    // ===================== Ayudantes =====================

    private LocalDateTime readDateTime() throws ParkingException {
        if (rbComputerTime.isSelected()) {
            return LocalDateTime.now().withSecond(0).withNano(0);
        }
        return Validations.parseDate(txtManualDate.getText());
    }

    // El campo kWh solo se habilita si la placa corresponde a un eléctrico que está adentro
    private void updateExitVehicle() {
        Optional<Ticket> ticket = service.findActive(txtExitPlate.getText());
        boolean electric = ticket.map(t -> t.getVehicle().isElectric()).orElse(false);
        txtKwh.setDisable(!electric);
        if (!electric) {
            txtKwh.clear();
        }
        lblExitVehicle.setText(ticket.map(t -> t.getId() + " - " + t.getVehicle()).orElse(
                txtExitPlate.getText().isBlank() ? "" : "No está adentro"));
    }

    private void refresh() {
        table.setItems(FXCollections.observableArrayList(service.listActive()));
        lblCarSpots.setText("Puestos libres carros/camionetas: " + service.freeSpots(SpotType.CAR)
                + " de " + SpotType.CAR.getCapacity());
        lblMotorcycleSpots.setText("Puestos libres motos: " + service.freeSpots(SpotType.MOTORCYCLE)
                + " de " + SpotType.MOTORCYCLE.getCapacity());
        updateExitVehicle();
    }

    private String formatDetail(Ticket ticket, ChargeDetail d) {
        long hours = d.getMinutes() / 60;
        long minutes = d.getMinutes() % 60;
        StringBuilder sb = new StringBuilder();
        sb.append("Recibo:     ").append(ticket.getId()).append('\n');
        sb.append("Vehículo:   ").append(ticket.getVehicle()).append('\n');
        sb.append("Ingreso:    ").append(ticket.getEntryTime().format(Ticket.DATE_FORMAT)).append('\n');
        sb.append("Salida:     ").append(ticket.getExitTime().format(Ticket.DATE_FORMAT)).append("\n\n");
        sb.append("Tiempo:     ").append(hours).append(" h ").append(minutes).append(" min\n");
        sb.append("Fracciones: ").append(d.getFractions()).append('\n');
        sb.append("Nocturnas:  ").append(d.getNightFractions()).append("\n\n");
        sb.append("Parqueo:    ").append(pesos(d.getParkingBeforeDiscount())).append('\n');
        sb.append("Descuento:  -").append(pesos(d.getDiscount())).append('\n');
        sb.append("Energía:    ").append(pesos(d.getEnergyAmount()))
                .append(" (").append(Ticket.formatKwh(d.getKwhTenths())).append(" kWh)\n");
        sb.append("--------------------------\n");
        sb.append("TOTAL:      ").append(pesos(d.getTotal()));
        return sb.toString();
    }

    private String pesos(long value) {
        DecimalFormatSymbols symbols = new DecimalFormatSymbols();
        symbols.setGroupingSeparator('.');
        return "$" + new DecimalFormat("#,##0", symbols).format(value);
    }

    private void showError(String message) {
        Runnable r = () -> {
            Alert alert = new Alert(Alert.AlertType.ERROR, message, ButtonType.OK);
            alert.setHeaderText(null);
            alert.setTitle(TITLE);
            alert.showAndWait();
        };
        if (Platform.isFxApplicationThread()) {
            r.run();
        } else {
            Platform.runLater(r);
        }
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
        alert.setHeaderText(null);
        alert.setTitle(TITLE);
        alert.showAndWait();
    }
}
