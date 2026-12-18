package pt.isep.hotel4you.gui;

import java.util.List;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import pt.isep.hotel4you.domain.Permission;
import pt.isep.hotel4you.domain.User;
import pt.isep.hotel4you.service.HotelFacade;

/**
 * Controller of the main window. It shows the menu of the logged-in user and opens each
 * function in the centre. The menu asks the facade which functions the user may see.
 * Without a logged-in user, it shows no function and opens the login screen.
 */
public class MainController {

    private final HotelFacade facade;

    @FXML
    private Label welcomeLabel;

    @FXML
    private Button staffButton;

    @FXML
    private Button floorsButton;

    @FXML
    private Button roomsButton;

    @FXML
    private Button reservationsListButton;

    @FXML
    private Button reservationPriceButton;

    @FXML
    private Button pricesButton;

    @FXML
    private Button extraPricesButton;

    @FXML
    private Button stockButton;

    @FXML
    private Button stockImportButton;

    @FXML
    private Button stockImportReportsButton;

    @FXML
    private Button cardsButton;

    @FXML
    private Button masterCardsButton;

    @FXML
    private Button cardPlacesButton;

    @FXML
    private Button roomPassesButton;

    @FXML
    private Button roomServiceButton;

    @FXML
    private Button feedbackButton;

    @FXML
    private Button suggestionsButton;

    @FXML
    private Button complaintsButton;

    @FXML
    private StackPane contentPane;

    /**
     * Creates the controller.
     *
     * @param facade the facade that decides which functions the user may see
     */
    public MainController(HotelFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        User user = HotelApp.currentUser;
        if (user == null) {
            welcomeLabel.setText("");
            Platform.runLater(this::openLogin);
            return;
        }
        staffButton.managedProperty().bind(staffButton.visibleProperty());
        staffButton.setVisible(facade.canUse(user, Permission.MANAGE_STAFF));
        floorsButton.managedProperty().bind(floorsButton.visibleProperty());
        floorsButton.setVisible(facade.canUse(user, Permission.MANAGE_FLOORS));
        roomsButton.managedProperty().bind(roomsButton.visibleProperty());
        roomsButton.setVisible(facade.canUse(user, Permission.LIST_ROOMS));
        reservationsListButton.managedProperty().bind(reservationsListButton.visibleProperty());
        reservationsListButton.setVisible(facade.canUse(user, Permission.MANAGE_RESERVATIONS));
        reservationPriceButton.managedProperty().bind(reservationPriceButton.visibleProperty());
        reservationPriceButton.setVisible(facade.canUse(user, Permission.MANAGE_RESERVATIONS));
        pricesButton.managedProperty().bind(pricesButton.visibleProperty());
        pricesButton.setVisible(facade.canUse(user, Permission.MANAGE_PRICES));
        extraPricesButton.managedProperty().bind(extraPricesButton.visibleProperty());
        extraPricesButton.setVisible(facade.canUse(user, Permission.MANAGE_EXTRA_PRICES));
        stockButton.managedProperty().bind(stockButton.visibleProperty());
        stockButton.setVisible(facade.canUse(user, Permission.MANAGE_STOCK));
        stockImportButton.managedProperty().bind(stockImportButton.visibleProperty());
        stockImportButton.setVisible(facade.canUse(user, Permission.IMPORT_STOCK));
        stockImportReportsButton.managedProperty().bind(stockImportReportsButton.visibleProperty());
        stockImportReportsButton.setVisible(facade.canUse(user, Permission.IMPORT_STOCK));
        cardsButton.managedProperty().bind(cardsButton.visibleProperty());
        cardsButton.setVisible(facade.canUse(user, Permission.MANAGE_CARDS));
        masterCardsButton.managedProperty().bind(masterCardsButton.visibleProperty());
        masterCardsButton.setVisible(facade.canUse(user, Permission.MANAGE_CARDS));
        cardPlacesButton.managedProperty().bind(cardPlacesButton.visibleProperty());
        cardPlacesButton.setVisible(facade.canUse(user, Permission.MANAGE_CARDS));
        roomPassesButton.managedProperty().bind(roomPassesButton.visibleProperty());
        roomPassesButton.setVisible(facade.canUse(user, Permission.MANAGE_CARDS));
        roomServiceButton.managedProperty().bind(roomServiceButton.visibleProperty());
        roomServiceButton.setVisible(facade.canUse(user, Permission.REGISTER_ROOM_SERVICE));
        feedbackButton.managedProperty().bind(feedbackButton.visibleProperty());
        feedbackButton.setVisible(facade.canUse(user, Permission.REGISTER_FEEDBACK));
        suggestionsButton.managedProperty().bind(suggestionsButton.visibleProperty());
        suggestionsButton.setVisible(facade.canUse(user, Permission.VIEW_FEEDBACK));
        complaintsButton.managedProperty().bind(complaintsButton.visibleProperty());
        complaintsButton.setVisible(facade.canUse(user, Permission.VIEW_FEEDBACK));
        welcomeLabel.setText(
                "Olá, " + user.getName() + " (" + user.getRole().displayName() + ")");
        if (facade.canUse(user, Permission.MANAGE_RESERVATIONS)) {
            onReservationsListClicked();
        }
    }

    @FXML
    private void onStaffClicked() {
        openScreen("staff.fxml", staffButton);
    }

    @FXML
    private void onFloorsClicked() {
        openScreen("floors.fxml", floorsButton);
    }

    @FXML
    private void onRoomsClicked() {
        openScreen("rooms.fxml", roomsButton);
    }

    @FXML
    private void onReservationsListClicked() {
        openScreen("reservations-list.fxml", reservationsListButton);
    }

    @FXML
    private void onPricesClicked() {
        openScreen("prices.fxml", pricesButton);
    }

    @FXML
    private void onReservationPriceClicked() {
        openScreen("reservation-price.fxml", reservationPriceButton);
    }

    @FXML
    private void onExtraPricesClicked() {
        openScreen("extra-prices.fxml", extraPricesButton);
    }

    @FXML
    private void onStockClicked() {
        openScreen("stock.fxml", stockButton);
    }

    @FXML
    private void onStockImportClicked() {
        openScreen("stock-import.fxml", stockImportButton);
    }

    @FXML
    private void onStockImportReportsClicked() {
        openScreen("stock-imports.fxml", stockImportReportsButton);
    }

    @FXML
    private void onCardsClicked() {
        openScreen("cards.fxml", cardsButton);
    }

    @FXML
    private void onMasterCardsClicked() {
        openScreen("master-cards.fxml", masterCardsButton);
    }

    @FXML
    private void onCardPlacesClicked() {
        openScreen("card-places.fxml", cardPlacesButton);
    }

    @FXML
    private void onRoomPassesClicked() {
        openScreen("room-passes.fxml", roomPassesButton);
    }

    @FXML
    private void onRoomServiceClicked() {
        openScreen("room-service.fxml", roomServiceButton);
    }

    @FXML
    private void onFeedbackClicked() {
        openScreen("feedback.fxml", feedbackButton);
    }

    @FXML
    private void onSuggestionsClicked() {
        openScreen("suggestions.fxml", suggestionsButton);
    }

    @FXML
    private void onComplaintsClicked() {
        openScreen("complaints.fxml", complaintsButton);
    }

    /**
     * Opens a screen in the centre and marks its menu button as the current one.
     *
     * @param fxmlName the screen file
     * @param menuButton the menu button of the screen
     */
    private void openScreen(String fxmlName, Button menuButton) {
        contentPane.getChildren().setAll(new ScreenLoader(facade).load(fxmlName));
        for (Button button : List.of(staffButton, floorsButton, roomsButton, reservationsListButton,
                pricesButton, reservationPriceButton, extraPricesButton, stockButton, stockImportButton,
                stockImportReportsButton, cardsButton, masterCardsButton, cardPlacesButton, roomPassesButton, roomServiceButton,
                feedbackButton, suggestionsButton, complaintsButton)) {
            markSelected(button.getStyleClass(), button == menuButton);
        }
    }

    /**
     * Adds the style class {@code selected} to a menu button, or removes it.
     *
     * @param styleClasses the style classes of the button
     * @param current true when the button opens the screen that the user sees
     */
    static void markSelected(List<String> styleClasses, boolean current) {
        styleClasses.remove("selected");
        if (current) {
            styleClasses.add("selected");
        }
    }


    @FXML
    private void onLogoutClicked() {
        HotelApp.currentUser = null;
        openLogin();
    }

    private void openLogin() {
        Scene scene = contentPane.getScene();
        if (scene == null || !(scene.getWindow() instanceof Stage stage)) {
            return;
        }
        Parent root = new ScreenLoader(facade).load("login.fxml");
        stage.setScene(new Scene(root));
        stage.sizeToScene();
        stage.centerOnScreen();
    }
}
