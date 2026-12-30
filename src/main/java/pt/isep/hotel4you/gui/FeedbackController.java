package pt.isep.hotel4you.gui;

import java.time.format.DateTimeFormatter;
import java.util.function.Function;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.util.StringConverter;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.ClientReservation;
import pt.isep.hotel4you.domain.Feedback;
import pt.isep.hotel4you.domain.FeedbackType;
import pt.isep.hotel4you.service.HotelFacade;

/**
 * Screen where the reception registers a suggestion or a complaint of a client (H4Y-111). A
 * complaint can name a reservation of the client (H4Y-192).
 */
public class FeedbackController {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final HotelFacade facade;
    @FXML private Label typeLabel;
    @FXML private ComboBox<FeedbackType> typeBox;
    @FXML private Label clientLabel;
    @FXML private ComboBox<Client> clientBox;
    @FXML private Label reservationLabel;
    @FXML private ComboBox<ClientReservation> reservationBox;
    @FXML private Label descriptionLabel;
    @FXML private TextArea descriptionArea;
    @FXML private Label messageLabel;

    /**
     * Creates the controller.
     *
     * @param facade the facade that registers the feedback
     */
    public FeedbackController(HotelFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        typeLabel.setLabelFor(typeBox);
        clientLabel.setLabelFor(clientBox);
        reservationLabel.setLabelFor(reservationBox);
        descriptionLabel.setLabelFor(descriptionArea);
        typeBox.getItems().setAll(FeedbackType.values());
        typeBox.setConverter(converter(FeedbackType::displayName));
        clientBox.setConverter(converter(FeedbackController::clientText));
        reservationBox.setConverter(converter(FeedbackController::reservationText));
        reservationBox.disableProperty().bind(typeBox.valueProperty()
                .isNotEqualTo(FeedbackType.COMPLAINT).or(clientBox.valueProperty().isNull()));
        reservationBox.disabledProperty().addListener((property, was, disabled) -> {
            if (disabled) {
                reservationBox.setValue(null);
            }
        });
        clientBox.valueProperty().addListener((property, old, client) -> loadReservations(client));
        try {
            clientBox.getItems().addAll(facade.listClients(HotelApp.currentUser));
        } catch (RuntimeException error) {
            showMessage(error.getMessage(), false);
        }
    }

    @FXML
    private void onNoClientClicked() {
        clientBox.getSelectionModel().clearSelection();
    }

    @FXML
    private void onNoReservationClicked() {
        reservationBox.setValue(null);
    }

    private void loadReservations(Client client) {
        reservationBox.setValue(null);
        reservationBox.getItems().clear();
        if (client == null) {
            return;
        }
        try {
            reservationBox.getItems().setAll(facade.listClientReservations(client, HotelApp.currentUser));
        } catch (RuntimeException error) {
            showMessage(error.getMessage(), false);
        }
    }

    @FXML
    private void onSaveFeedbackClicked() {
        showMessage("", false);
        Feedback feedback;
        try {
            feedback = facade.saveFeedback(clientBox.getValue(), reservationBox.getValue(),
                    typeBox.getValue(), descriptionArea.getText(), HotelApp.currentUser);
        } catch (RuntimeException error) {
            showMessage(error.getMessage(), false);
            return;
        }
        typeBox.getSelectionModel().clearSelection();
        clientBox.getSelectionModel().clearSelection();
        descriptionArea.clear();
        showMessage(confirmationText(feedback), true);
    }

    private void showMessage(String text, boolean success) {
        messageLabel.setText(text);
        messageLabel.getStyleClass().remove("message-success");
        if (success) {
            messageLabel.getStyleClass().add("message-success");
        }
    }

    /**
     * Makes a converter that shows the values of a box as text.
     *
     * @param <T> the type of the values
     * @param text gives the text of one value
     * @return the converter; no value gives an empty text
     */
    static <T> StringConverter<T> converter(Function<T, String> text) {
        return new StringConverter<>() {
            @Override
            public String toString(T value) {
                return value == null ? "" : text.apply(value);
            }

            @Override
            public T fromString(String value) {
                return null;
            }
        };
    }

    /**
     * Builds the text of one client in the list.
     *
     * @param client the client, or null for no client
     * @return the name and the document, or "Sem cliente"
     */
    static String clientText(Client client) {
        if (client == null) {
            return "Sem cliente";
        }
        return client.getName() + " (" + client.getDocument() + ")";
    }

    /**
     * Builds the text of one reservation in the list, with its state.
     *
     * @param reservation the reservation, or null for no reservation
     * @return the room, the dates and the state, or "Sem reserva"
     */
    static String reservationText(ClientReservation reservation) {
        if (reservation == null) {
            return "Sem reserva";
        }
        return "Quarto " + datesText(reservation) + " ("
                + ReservationsController.statusText(reservation.status()) + ")";
    }

    private static String datesText(ClientReservation reservation) {
        return reservation.roomNumber() + ", " + DATE.format(reservation.startDate()) + " a "
                + DATE.format(reservation.endDate());
    }

    /**
     * Builds the confirmation with the type, the date and time, the client and the reservation.
     *
     * @param feedback the saved feedback
     * @return the text to show
     */
    static String confirmationText(Feedback feedback) {
        String client = feedback.getClient() == null
                ? "Sem cliente."
                : "Cliente: " + feedback.getClient().getName() + ".";
        String reservation = feedback.getReservation() == null
                ? ""
                : " Reserva: quarto " + datesText(feedback.getReservation()) + ".";
        return feedback.getType().displayName() + " registada para o gestor, em "
                + DATE.format(feedback.getCreatedAt()) + " às " + TIME.format(feedback.getCreatedAt())
                + ". " + client + reservation;
    }
}
