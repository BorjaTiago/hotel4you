package pt.isep.hotel4you.gui;

import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.util.StringConverter;
import pt.isep.hotel4you.domain.ReservationStatus;
import pt.isep.hotel4you.domain.ReservationSummary;
import pt.isep.hotel4you.domain.RoomServiceRequest;
import pt.isep.hotel4you.domain.RoomServiceType;
import pt.isep.hotel4you.service.AccessDeniedException;
import pt.isep.hotel4you.service.HotelFacade;

/** Screen where the receptionist registers a room service request (H4Y-110). */
public class RoomServiceController {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    private final HotelFacade facade;
    @FXML private Label roomLabel;
    @FXML private ComboBox<String> roomBox;
    @FXML private Label typeLabel;
    @FXML private ComboBox<RoomServiceType> typeBox;
    @FXML private Label messageLabel;

    /**
     * Creates the controller.
     *
     * @param facade the facade that registers the request
     */
    public RoomServiceController(HotelFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        roomLabel.setLabelFor(roomBox);
        loadRooms();
        typeLabel.setLabelFor(typeBox);
        typeBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(RoomServiceType type) {
                return type == null ? "" : type.displayName();
            }

            @Override
            public RoomServiceType fromString(String text) {
                return null;
            }
        });
        try {
            typeBox.getItems().setAll(facade.listRoomServiceTypes(HotelApp.currentUser));
        } catch (AccessDeniedException | IllegalStateException error) {
            showMessage(error.getMessage(), false);
        }
    }

    @FXML
    private void onRegisterClicked() {
        showMessage("", false);
        RoomServiceRequest request;
        try {
            request = facade.registerRoomService(roomBox.getEditor().getText(), typeBox.getValue(),
                    HotelApp.currentUser);
        } catch (RuntimeException error) {
            showMessage(error.getMessage(), false);
            return;
        }
        roomBox.setValue(null);
        roomBox.getEditor().clear();
        typeBox.getSelectionModel().clearSelection();
        showMessage(confirmationText(request), true);
    }

    /** Fills the room list with the rooms that have a check-in. The user can still write a number. */
    private void loadRooms() {
        try {
            roomBox.getItems().setAll(checkedInRooms(facade.listActiveReservations(HotelApp.currentUser)));
        } catch (RuntimeException error) {
            roomBox.getItems().clear();
        }
    }

    /**
     * Lists the room numbers with a check-in, in order and without repeats.
     *
     * @param reservations the active reservations
     * @return the room numbers as text
     */
    static List<String> checkedInRooms(List<ReservationSummary> reservations) {
        return reservations.stream()
                .filter(reservation -> reservation.status() == ReservationStatus.CHECKED_IN)
                .map(ReservationSummary::roomNumber)
                .distinct()
                .sorted()
                .map(String::valueOf)
                .toList();
    }

    private void showMessage(String text, boolean success) {
        messageLabel.setText(text);
        MessageStyle.markSuccess(messageLabel.getStyleClass(), success);
    }

    /**
     * Builds the confirmation with the type, the room and the date and time of the request.
     *
     * @param request the saved request
     * @return the text to show
     */
    static String confirmationText(RoomServiceRequest request) {
        return "Pedido registado: " + request.getType().displayName() + " para o quarto "
                + request.getRoomNumber() + ", em " + DATE.format(request.getRequestedAt())
                + " às " + TIME.format(request.getRequestedAt()) + ".";
    }
}
