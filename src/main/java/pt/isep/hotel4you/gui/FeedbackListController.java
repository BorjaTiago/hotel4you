package pt.isep.hotel4you.gui;

import java.time.format.DateTimeFormatter;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.layout.VBox;
import pt.isep.hotel4you.domain.Feedback;
import pt.isep.hotel4you.domain.FeedbackType;
import pt.isep.hotel4you.service.HotelFacade;

/**
 * Screen where the manager reads the suggestions or the complaints of the clients (H4Y-131). The
 * pages {@code suggestions.fxml} and {@code complaints.fxml} use it. Each page gives its type in the
 * {@code userData} of its root (H4Y-193). Both pages show the reservation (H4Y-216).
 * The client page {@code reservation-feedback.fxml} gives {@code RESERVATION} and lists all the
 * feedback of the reservation of the logged-in card, with the type column (H4Y-201). Only this page
 * has the form where the client records a suggestion or a complaint (H4Y-216).
 */
public class FeedbackListController {
    /** The {@code userData} of the client page of the reservation of the card (H4Y-201). */
    static final String RESERVATION_PAGE = "RESERVATION";
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final HotelFacade facade;
    @FXML private VBox screenRoot;
    @FXML private Label listLabel;
    @FXML private TableView<Feedback> feedbackTable;
    @FXML private TableColumn<Feedback, String> typeColumn;
    @FXML private TableColumn<Feedback, String> descriptionColumn;
    @FXML private TableColumn<Feedback, String> createdAtColumn;
    @FXML private TableColumn<Feedback, String> clientColumn;
    @FXML private TableColumn<Feedback, String> reservationColumn;
    @FXML private Label typeLabel;
    @FXML private ComboBox<FeedbackType> typeBox;
    @FXML private Label descriptionLabel;
    @FXML private TextArea descriptionArea;
    @FXML private Label messageLabel;

    /**
     * Creates the controller.
     *
     * @param facade the facade that lists the feedback
     */
    public FeedbackListController(HotelFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        String page = (String) screenRoot.getUserData();
        FeedbackType type = RESERVATION_PAGE.equals(page) ? null : FeedbackType.valueOf(page);
        listLabel.setLabelFor(feedbackTable);
        feedbackTable.setPlaceholder(new Label(emptyText(type)));
        descriptionColumn.setCellValueFactory(
                data -> new SimpleStringProperty(data.getValue().getDescription()));
        createdAtColumn.setCellValueFactory(
                data -> new SimpleStringProperty(dateTimeText(data.getValue())));
        if (typeColumn != null) {
            typeColumn.setCellValueFactory(
                    data -> new SimpleStringProperty(data.getValue().getType().displayName()));
        }
        if (clientColumn != null) {
            clientColumn.setCellValueFactory(data -> new SimpleStringProperty(clientText(data.getValue())));
        }
        if (reservationColumn != null) {
            reservationColumn.setCellValueFactory(data -> new SimpleStringProperty(
                    FeedbackController.reservationText(data.getValue().getReservation())));
        }
        if (typeBox != null) {
            typeLabel.setLabelFor(typeBox);
            descriptionLabel.setLabelFor(descriptionArea);
            typeBox.getItems().setAll(FeedbackType.values());
            typeBox.setConverter(FeedbackController.converter(FeedbackType::displayName));
        }
        load(type);
    }

    private void load(FeedbackType type) {
        try {
            feedbackTable.getItems().setAll(type == null
                    ? facade.listCardFeedback(HotelApp.currentCard)
                    : facade.listFeedback(type, HotelApp.currentUser));
        } catch (RuntimeException error) {
            showMessage(error.getMessage(), false);
        }
    }

    @FXML
    private void onSaveCardFeedbackClicked() {
        FeedbackType type = typeBox.getValue();
        try {
            facade.saveCardFeedback(HotelApp.currentCard, type, descriptionArea.getText());
        } catch (RuntimeException error) {
            showMessage(error.getMessage(), false);
            return;
        }
        typeBox.setValue(null);
        descriptionArea.clear();
        load(null);
        // Last, so a failed reload cannot hide that the feedback is saved and make the client save it twice.
        showMessage(savedText(type), true);
    }

    private void showMessage(String text, boolean success) {
        messageLabel.setText(text);
        MessageStyle.markSuccess(messageLabel.getStyleClass(), success);
    }

    /**
     * Builds the message after the client saves a feedback (H4Y-216).
     *
     * @param type the saved type
     * @return for example "Sugestão registada. O gestor vai recebê-la."
     */
    static String savedText(FeedbackType type) {
        return type.displayName() + " registada. O gestor vai recebê-la.";
    }

    /**
     * Builds the text of an empty page.
     *
     * @param type the feedback type of the page, or null for the client page of the reservation
     * @return for example "Ainda não existem reclamações registadas."
     */
    static String emptyText(FeedbackType type) {
        if (type == null) {
            return "Ainda não existem sugestões nem reclamações nesta reserva.";
        }
        return "Ainda não existem " + (type == FeedbackType.COMPLAINT ? "reclamações" : "sugestões")
                + " registadas.";
    }

    /**
     * Builds the date and time of one feedback.
     *
     * @param feedback the saved feedback
     * @return the date and time, for example "27/11/2026 09:05"
     */
    static String dateTimeText(Feedback feedback) {
        return DATE_TIME.format(feedback.getCreatedAt());
    }

    /**
     * Builds the client of one feedback.
     *
     * @param feedback the saved feedback
     * @return the client name, or "Sem cliente"
     */
    static String clientText(Feedback feedback) {
        return feedback.getClient() == null ? "Sem cliente" : feedback.getClient().getName();
    }
}
