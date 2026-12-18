package pt.isep.hotel4you.gui;

import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import pt.isep.hotel4you.domain.MagneticCard;
import pt.isep.hotel4you.service.HotelFacade;

/**
 * Controller of the client window after the card login (H4Y-201). The side menu has only
 * "Entradas" and "Sugestões/Reclamações", never a staff function. "Entradas" opens first.
 * "Sugestões/Reclamações" shows only for a card of a reservation.
 */
public class ClientMainController {

    /** The page of the menu option "Entradas". */
    static final String ENTRIES_SCREEN = "my-card.fxml";

    /** The page of the menu option "Sugestões/Reclamações". */
    static final String FEEDBACK_SCREEN = "reservation-feedback.fxml";

    private final HotelFacade facade;

    @FXML
    private Label cardLabel;

    @FXML
    private Button entriesButton;

    @FXML
    private Button feedbackButton;

    @FXML
    private StackPane contentPane;

    /**
     * Creates the controller.
     *
     * @param facade the facade for the client screens
     */
    public ClientMainController(HotelFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        MagneticCard card = HotelApp.currentCard;
        cardLabel.setText("Cartão n.º " + card.getNumber());
        feedbackButton.managedProperty().bind(feedbackButton.visibleProperty());
        feedbackButton.setVisible(card.getReservationId() != null);
        onEntriesClicked();
    }

    @FXML
    private void onEntriesClicked() {
        openScreen(ENTRIES_SCREEN, entriesButton);
    }

    @FXML
    private void onFeedbackClicked() {
        openScreen(FEEDBACK_SCREEN, feedbackButton);
    }

    private void openScreen(String fxmlName, Button menuButton) {
        contentPane.getChildren().setAll(new ScreenLoader(facade).load(fxmlName));
        for (Button button : List.of(entriesButton, feedbackButton)) {
            MainController.markSelected(button.getStyleClass(), button == menuButton);
        }
    }

    @FXML
    private void onLogoutClicked() {
        HotelApp.currentCard = null;
        contentPane.getScene().setRoot(new ScreenLoader(facade).load("login.fxml"));
    }
}
