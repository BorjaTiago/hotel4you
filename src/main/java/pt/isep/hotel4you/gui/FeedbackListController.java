package pt.isep.hotel4you.gui;

import java.time.format.DateTimeFormatter;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.VBox;
import pt.isep.hotel4you.domain.Feedback;
import pt.isep.hotel4you.domain.FeedbackType;
import pt.isep.hotel4you.service.HotelFacade;

/**
 * Screen where the manager reads the suggestions or the complaints of the clients (H4Y-131). The
 * pages {@code suggestions.fxml} and {@code complaints.fxml} use it. Each page gives its type in the
 * {@code userData} of its root, and only the complaints page has the reservation column (H4Y-193).
 * The client page {@code reservation-feedback.fxml} gives {@code RESERVATION} and lists, read-only,
 * all the feedback of the reservation of the logged-in card, with the type column (H4Y-201).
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
        try {
            feedbackTable.getItems().setAll(type == null
                    ? facade.listCardFeedback(HotelApp.currentCard)
                    : facade.listFeedback(type, HotelApp.currentUser));
        } catch (RuntimeException error) {
            messageLabel.setText(error.getMessage());
        }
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
