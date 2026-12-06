import javafx.application.Application;
import ui.ParkingApp;

/**
 * Punto de entrada. Se separa de la clase Application para que JavaFX
 * arranque sin problemas desde el classpath (IntelliJ / Maven).
 */
public class Main {

    public static void main(String[] args) {
        Application.launch(ParkingApp.class, args);
    }
}
