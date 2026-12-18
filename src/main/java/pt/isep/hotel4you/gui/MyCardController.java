package pt.isep.hotel4you.gui;

import java.time.format.DateTimeFormatter;
import java.util.List;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.shape.SVGPath;
import pt.isep.hotel4you.domain.CardAccessRecord;
import pt.isep.hotel4you.domain.CardEntry;
import pt.isep.hotel4you.domain.CardPlace;
import pt.isep.hotel4you.domain.MagneticCard;
import pt.isep.hotel4you.service.EntryRefusedException;
import pt.isep.hotel4you.service.HotelFacade;

/**
 * Controller of the client screen "Entradas" (H4Y-109 AC-6, AC-7, H4Y-201 AC-2). It shows one big
 * button per place: green if the card may enter, grey with a lock if not. A click passes the card
 * at the place. An allowed place shows "Entrada permitida" and logs the entry. A locked place shows
 * "Entrada recusada" with the reason and logs nothing (H4Y-135). Below, a table lists the place and
 * the time of each pass of the card.
 */
public class MyCardController {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    /** A padlock, drawn so that it shows on every system. */
    private static final String LOCK_SHAPE =
            "M6 10V7a6 6 0 0 1 12 0v3h1a1 1 0 0 1 1 1v10a1 1 0 0 1-1 1H5a1 1 0 0 1-1-1V11a1 1 0 0 1 1-1h1z"
            + "M8 10h8V7a4 4 0 0 0-8 0v3z";

    private final HotelFacade facade;

    @FXML
    private Label resultLabel;

    @FXML
    private Label entriesLabel;

    @FXML
    private TableView<CardEntry> entryTable;

    @FXML
    private TableColumn<CardEntry, String> placeColumn;

    @FXML
    private TableColumn<CardEntry, String> timeColumn;

    @FXML
    private FlowPane placesPane;

    /**
     * Creates the controller.
     *
     * @param facade the facade for the card places and the passes
     */
    public MyCardController(HotelFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        MagneticCard card = HotelApp.currentCard;
        entriesLabel.setLabelFor(entryTable);
        placeColumn.setCellValueFactory(data -> new SimpleStringProperty(data.getValue().place()));
        timeColumn.setCellValueFactory(data -> new SimpleStringProperty(
                CardPlacesController.timeText(data.getValue().entryDateTime())));
        try {
            List<CardPlace> places = facade.listCardPlaces(card);
            for (CardPlace place : places) {
                placesPane.getChildren().add(placeButton(card, place));
            }
            showEntries(card);
        } catch (IllegalStateException e) {
            showResult(e.getMessage(), false);
        }
    }

    private void showEntries(MagneticCard card) {
        entryTable.getItems().setAll(facade.listCardEntries(card));
    }

    private Button placeButton(MagneticCard card, CardPlace place) {
        Button button = new Button(place.name());
        button.getStyleClass().add("place-button");
        if (place.allowed()) {
            button.getStyleClass().add("place-allowed");
        } else {
            SVGPath lock = new SVGPath();
            lock.setContent(LOCK_SHAPE);
            lock.getStyleClass().add("place-lock-icon");
            button.setGraphic(lock);
            button.getStyleClass().add("place-locked");
        }
        button.setOnAction(event -> onPlaceClicked(card, place));
        return button;
    }

    private void onPlaceClicked(MagneticCard card, CardPlace place) {
        try {
            CardAccessRecord entry = facade.enterPlace(card, place);
            showResult("Entrada permitida: " + place.name() + " às "
                    + entry.getEntryDateTime().format(TIME) + ".", true);
            addEntry(entryTable.getItems(), card, place, entry);
        } catch (EntryRefusedException e) {
            showResult("Entrada recusada: " + place.name() + ". " + e.getReason(), false);
        } catch (IllegalArgumentException | IllegalStateException e) {
            showResult(e.getMessage(), false);
        }
    }

    /**
     * Puts a new pass at the top of the table, the newest first, with no new database query.
     *
     * @param entries the rows of the table
     * @param card the card of the client
     * @param place the place the card entered
     * @param entry the saved entry
     */
    static void addEntry(List<CardEntry> entries, MagneticCard card, CardPlace place, CardAccessRecord entry) {
        entries.add(0, new CardEntry(card.getNumber(), card.getType(), place.name(), entry.getEntryDateTime()));
    }

    private void showResult(String text, boolean allowed) {
        resultLabel.setText(text);
        resultLabel.getStyleClass().removeAll("card-result-allowed", "card-result-refused");
        resultLabel.getStyleClass().add(allowed ? "card-result-allowed" : "card-result-refused");
    }
}
