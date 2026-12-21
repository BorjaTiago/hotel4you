package pt.isep.hotel4you.gui;

import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableRow;
import javafx.scene.control.TableView;
import javafx.scene.control.ToggleGroup;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import pt.isep.hotel4you.domain.CardSummary;
import pt.isep.hotel4you.domain.CardType;
import pt.isep.hotel4you.service.AccessDeniedException;
import pt.isep.hotel4you.service.HotelFacade;

/**
 * Shows all cards, client and master, with the access code (H4Y-218), the reservation, the owner, the
 * room and the state (H4Y-202). The manager filters by type. A double click on a card opens its places.
 */
public class CardListController {

    private final HotelFacade facade;
    private List<CardSummary> allCards = List.of();
    private boolean loaded;
    @FXML private VBox screenRoot;
    @FXML private ToggleGroup typeGroup;
    @FXML private RadioButton clientToggle;
    @FXML private RadioButton masterToggle;
    @FXML private TableView<CardSummary> cardTable;
    @FXML private TableColumn<CardSummary, String> numberColumn;
    @FXML private TableColumn<CardSummary, String> codeColumn;
    @FXML private TableColumn<CardSummary, String> typeColumn;
    @FXML private TableColumn<CardSummary, String> reservationColumn;
    @FXML private TableColumn<CardSummary, String> ownerColumn;
    @FXML private TableColumn<CardSummary, String> roomColumn;
    @FXML private TableColumn<CardSummary, String> stateColumn;
    @FXML private Label emptyLabel;
    @FXML private Label messageLabel;

    /**
     * Creates the controller.
     *
     * @param facade the facade that reads the cards
     */
    public CardListController(HotelFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        numberColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().number()));
        codeColumn.setCellValueFactory(data -> new SimpleStringProperty(codeText(data.getValue())));
        typeColumn.setCellValueFactory(data -> new SimpleStringProperty(typeText(data.getValue().type())));
        reservationColumn.setCellValueFactory(data -> new SimpleStringProperty(reservationText(data.getValue())));
        ownerColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().owner()));
        roomColumn.setCellValueFactory(data -> new SimpleStringProperty(roomText(data.getValue())));
        stateColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().state().displayName()));
        cardTable.setRowFactory(table -> {
            TableRow<CardSummary> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getButton() == MouseButton.PRIMARY && event.getClickCount() == 2 && !row.isEmpty()) {
                    openPlaces(row.getItem());
                }
            });
            return row;
        });
        typeGroup.selectedToggleProperty().addListener((value, before, chosen) -> applyFilter());
        loadCards();
    }

    private void loadCards() {
        try {
            allCards = facade.listAllCards(HotelApp.currentUser);
            loaded = true;
        } catch (AccessDeniedException | IllegalStateException error) {
            showMessage(error.getMessage(), false);
        }
        applyFilter();
    }

    /** Shows the cards of the chosen type. Keeps the error message when the cards were not loaded. */
    private void applyFilter() {
        if (!loaded) {
            return;
        }
        List<CardSummary> shown = filter(allCards, chosenType());
        cardTable.getItems().setAll(shown);
        emptyLabel.setText(emptyText(chosenType()));
        showMessage(resultMessage(shown), !shown.isEmpty());
    }

    private CardType chosenType() {
        if (typeGroup.getSelectedToggle() == clientToggle) {
            return CardType.CLIENT;
        }
        return typeGroup.getSelectedToggle() == masterToggle ? CardType.MASTER : null;
    }

    private void openPlaces(CardSummary card) {
        if (!(screenRoot.getParent() instanceof Pane parent)) {
            return;
        }
        parent.getChildren().setAll(new ScreenLoader(facade).load(
                "card-places.fxml", CardPlacesController.class, places -> places.showCard(card.number())));
    }

    private void showMessage(String text, boolean success) {
        messageLabel.setText(text);
        MessageStyle.markSuccess(messageLabel.getStyleClass(), success);
    }

    /** Gives the type of a card for the table. */
    static String typeText(CardType type) {
        return type == CardType.MASTER ? "Mestre" : "Cliente";
    }

    /** Gives the access code of a card for the table, or "—" for a card that has only the hash (H4Y-218). */
    static String codeText(CardSummary card) {
        return card.accessCode() == null ? "—" : card.accessCode();
    }

    /** Gives the reservation of a card for the table, or an empty text. */
    static String reservationText(CardSummary card) {
        return card.reservationId() == null ? "" : String.valueOf(card.reservationId());
    }

    /** Gives the room of a card for the table, or an empty text. */
    static String roomText(CardSummary card) {
        return card.roomNumber() == null ? "" : String.valueOf(card.roomNumber());
    }

    /** Keeps the cards of one type, or all cards when the type is null. */
    static List<CardSummary> filter(List<CardSummary> cards, CardType type) {
        if (type == null) {
            return cards;
        }
        return cards.stream().filter(card -> card.type() == type).toList();
    }

    /** Tells that no card of the chosen type exists, or that no card exists when the type is null. */
    static String emptyText(CardType type) {
        if (type == null) {
            return "Não existem cartões.";
        }
        return type == CardType.MASTER ? "Não existem cartões mestre." : "Não existem cartões de cliente.";
    }

    /** Tells how many cards the list shows, or an empty text when the table already says it is empty. */
    static String resultMessage(List<CardSummary> cards) {
        if (cards.isEmpty()) {
            return "";
        }
        return cards.size() == 1 ? "1 cartão." : cards.size() + " cartões.";
    }
}
