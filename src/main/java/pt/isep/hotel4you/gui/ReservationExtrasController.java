package pt.isep.hotel4you.gui;

import java.math.BigDecimal;
import java.text.NumberFormat;
import java.util.Locale;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ChoiceBox;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.TitledPane;
import javafx.util.StringConverter;
import pt.isep.hotel4you.domain.ExtraService;
import pt.isep.hotel4you.domain.ExtraType;
import pt.isep.hotel4you.domain.ReservationExtra;
import pt.isep.hotel4you.domain.ReservationPrice;
import pt.isep.hotel4you.domain.ReservationSummary;
import pt.isep.hotel4you.service.AccessDeniedException;
import pt.isep.hotel4you.service.HotelFacade;
import pt.isep.hotel4you.service.ReservationExtrasService;
import pt.isep.hotel4you.service.ReservationNotFoundException;

/** Shows and edits extras for the selected reservation. */
public class ReservationExtrasController {
    private final HotelFacade facade;
    private ReservationSummary reservation;
    private Runnable onChanged = this::refreshContents;

    @FXML private TitledPane details;
    @FXML private ChoiceBox<ExtraType> extraType;
    @FXML private ComboBox<ExtraService> catalogue;
    @FXML private ListView<ReservationExtra> included;
    @FXML private Button addButton;
    @FXML private Button removeButton;
    @FXML private Label categorySubtotalLabel;
    @FXML private Label nightlyPriceLabel;
    @FXML private Label totalPriceLabel;
    @FXML private Label extraMessage;

    /**
     * Creates the editor for the reservation screen.
     * @param facade the reservation operations
     */
    public ReservationExtrasController(HotelFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        extraType.getItems().setAll(ExtraType.values());
        extraType.setConverter(new StringConverter<>() {
            @Override public String toString(ExtraType type) {
                return switch (type) {
                    case ROOM_EXTRA -> "Extras do quarto";
                    case PAID_SERVICE -> "Serviços pagos";
                    case ROOM_SERVICE -> "Serviço de quarto";
                    case null -> "";
                };
            }
            @Override public ExtraType fromString(String text) {
                throw new UnsupportedOperationException();
            }
        });
        extraType.setValue(ExtraType.ROOM_EXTRA);
        extraType.valueProperty().addListener((value, before, selected) -> {
            catalogue.setPromptText(cataloguePrompt(selected));
            refreshContents();
        });
        catalogue.setCellFactory(list -> catalogueCell());
        catalogue.setButtonCell(catalogueCell());
        included.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(ReservationExtra row, boolean empty) {
                super.updateItem(row, empty);
                setText(empty || row == null ? null : row.name() + " — " + money(row.unitPrice())
                        + (row.chargedOnce() ? " uma vez" : " por noite"));
            }
        });
        details.expandedProperty().addListener((value, before, expanded) -> {
            if (expanded) {
                refreshContents();
            }
        });
        catalogue.valueProperty().addListener((value, before, selected) -> updateButtons());
        included.getSelectionModel().selectedItemProperty()
                .addListener((value, before, selected) -> updateButtons());
    }

    void setOnChanged(Runnable onChanged) {
        this.onChanged = onChanged;
    }

    void selectReservation(ReservationSummary selected) {
        reservation = selected;
        details.setDisable(selected == null);
        if (selected == null) {
            details.setExpanded(false);
        }
        if (details.isExpanded()) {
            refreshContents();
        }
    }

    static boolean canEdit(ReservationSummary selected) {
        return selected != null && selected.status().allowsExtraChanges();
    }

    /** Room service requests are read-only here. The room service screen registers them. */
    static boolean canEdit(ReservationSummary selected, ExtraType type) {
        return type != ExtraType.ROOM_SERVICE && canEdit(selected);
    }

    static String cataloguePrompt(ExtraType type) {
        return switch (type) {
            case ROOM_EXTRA -> "Escolher extra";
            case PAID_SERVICE -> "Escolher serviço";
            case ROOM_SERVICE -> "Registe em Serviço de quarto";
        };
    }

    @FXML
    private void onAddClicked() {
        ExtraService selected = catalogue.getValue();
        if (canEdit(reservation, extraType.getValue()) && selected != null) {
            applyChange(() -> facade.addReservationExtra(
                    reservation.id(), selected.getId(), extraType.getValue(), HotelApp.currentUser));
        }
    }

    @FXML
    private void onRemoveClicked() {
        ReservationExtra selected = included.getSelectionModel().getSelectedItem();
        if (canEdit(reservation, extraType.getValue()) && selected != null) {
            applyChange(() -> facade.removeReservationExtra(
                    reservation.id(), selected.extraPriceId(), extraType.getValue(), selected.chargedOnce(),
                    HotelApp.currentUser));
        }
    }

    private void refreshContents() {
        catalogue.setValue(null);
        catalogue.getItems().clear();
        included.getItems().clear();
        extraMessage.setText("");
        categorySubtotalLabel.setText("");
        nightlyPriceLabel.setText("");
        totalPriceLabel.setText("");
        if (reservation == null) {
            updateButtons();
            return;
        }
        try {
            if (canEdit(reservation, extraType.getValue())) {
                catalogue.getItems().setAll(facade.listReservationExtraOptions(
                        extraType.getValue(), HotelApp.currentUser));
            }
            included.getItems().setAll(facade.listReservationExtras(reservation.id(),
                    extraType.getValue(), HotelApp.currentUser));
            ReservationPrice price = facade.quoteReservationPrice(reservation.id(), HotelApp.currentUser);
            BigDecimal charge = included.getItems().stream()
                    .map(row -> row.chargedOnce() ? row.unitPrice()
                            : row.unitPrice().multiply(BigDecimal.valueOf(price.nights())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            categorySubtotalLabel.setText("Subtotal desta categoria na estadia: " + money(charge));
            BigDecimal nightly = price.pricePerNight();
            nightlyPriceLabel.setText("Preço da reserva por noite: "
                    + (nightly == null ? "falta o preço base" : money(nightly)));
            totalPriceLabel.setText(ReservationPriceController.totalText(price));
            if (!canEdit(reservation)) {
                extraMessage.setText(ReservationExtrasService.INACTIVE_RESERVATION);
            }
        } catch (AccessDeniedException | ReservationNotFoundException | IllegalStateException error) {
            extraMessage.setText(error.getMessage());
        }
        updateButtons();
    }

    private void applyChange(Runnable change) {
        try {
            change.run();
        } catch (AccessDeniedException | ReservationNotFoundException | IllegalArgumentException
                | IllegalStateException error) {
            extraMessage.setText(error.getMessage());
            return;
        }
        onChanged.run();
        if (reservation != null && !details.isExpanded()) {
            details.setExpanded(true);
        }
    }

    private void updateButtons() {
        boolean editable = canEdit(reservation, extraType.getValue());
        catalogue.setDisable(!editable);
        addButton.setDisable(!editable || catalogue.getValue() == null);
        removeButton.setDisable(!editable || included.getSelectionModel().getSelectedItem() == null);
    }

    private static ListCell<ExtraService> catalogueCell() {
        return new ListCell<>() {
            @Override
            protected void updateItem(ExtraService entry, boolean empty) {
                super.updateItem(entry, empty);
                setText(empty || entry == null ? null : entry.getName() + " — "
                        + (entry.getPrice() == null ? "sem preço" : money(entry.getPrice())));
            }
        };
    }

    static String money(BigDecimal price) {
        return NumberFormat.getCurrencyInstance(Locale.forLanguageTag("pt-PT")).format(price);
    }
}
