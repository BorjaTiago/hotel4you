package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Tests that the screens show clear names, labels and order (H4Y-187). */
class ScreenFlowTest {

    private static String screen(String fxmlName) throws IOException, URISyntaxException {
        return Files.readString(Path.of(ScreenFlowTest.class.getResource(fxmlName).toURI()));
    }

    private static String mainControllerSource() throws IOException {
        return Files.readString(Path.of(
                "src/main/java/pt/isep/hotel4you/gui/MainController.java"));
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenStaffScreen_showLabelAboveEachField_whenFormIsShown() throws Exception {
        String staff = screen("staff.fxml");

        for (String field : new String[] {"nameField", "usernameField", "passwordField", "roleBox"}) {
            assertTrue(staff.contains("labelFor=\"$" + field + "\""), "No label for " + field);
        }
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenReservationsList_nameEachDangerAction_whenReservationIsChosen() throws Exception {
        String list = screen("reservations-list.fxml");

        assertTrue(list.contains("text=\"Cancelar reserva\""));
        assertTrue(list.contains("text=\"Apagar de vez\""));
    }

    @Test
    @Tag("H4Y-215-AC-7")
    void onOpenReservationsList_showTotal_whenProductVatIsIncluded() throws Exception {
        assertTrue(screen("reservations-list.fxml").contains("fx:id=\"totalPriceColumn\" text=\"Total\""));
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenClientStep_showContinueAfterClientTable_whenReservationStarts() throws Exception {
        String client = screen("client.fxml");

        assertTrue(client.indexOf("onContinueClicked") > client.indexOf("</TableView>"));
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenStockScreen_nameNewItemAction_whenFormIsShown() throws Exception {
        assertTrue(screen("stock.fxml").contains("text=\"Registar novo item\""));
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenStockScreen_disableSaveChanges_whenNoItemIsChosen() throws Exception {
        assertTrue(startsDisabled(screen("stock.fxml"), "onEditItemClicked"));
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenPricesScreen_disableSave_whenNoTypeIsChosen() throws Exception {
        String prices = screen("prices.fxml");

        assertTrue(prices.contains("text=\"Guardar preço\""));
        assertTrue(startsDisabled(prices, "onSavePriceClicked"));
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenStockScreen_showTwoSeparateParts_whenScreenOpens() throws Exception {
        String stock = screen("stock.fxml");

        assertTrue(stock.contains("text=\"Dados do item\""));
        assertTrue(stock.contains("text=\"Novo movimento\""));
        assertTrue(stock.indexOf("</TableView>") < stock.indexOf("text=\"Dados do item\""));
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenStockScreen_scrollMovementAction_whenWindowIsSmall() throws Exception {
        Matcher movementPane = Pattern.compile(
                "<ScrollPane(?=[^>]*fitToWidth=\"true\")[^>]*>"
                        + "(.*?)</ScrollPane>",
                Pattern.DOTALL).matcher(screen("stock.fxml"));

        assertTrue(movementPane.find());
        assertTrue(movementPane.group(1).contains("onRegisterMovementClicked"));
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenStockImportScreens_markTheirMenuButtons_whenClicked() throws Exception {
        String controller = mainControllerSource();

        assertTrue(controller.contains("openScreen(\"stock-import.fxml\", stockImportButton);"));
        assertTrue(controller.contains("openScreen(\"stock-imports.fxml\", stockImportReportsButton);"));
        assertTrue(Pattern.compile("List\\.of\\([^)]*stockImportButton[^)]*stockImportReportsButton",
                Pattern.DOTALL).matcher(controller).find());
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenRoomServiceScreen_chooseRoomFromList_whenRoomHasCheckIn() throws Exception {
        Matcher room = Pattern.compile("<ComboBox[^>]*fx:id=\"roomBox\"[^>]*>")
                .matcher(screen("room-service.fxml"));

        assertTrue(room.find());
        assertTrue(room.group().contains("editable=\"true\""));
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenMainWindow_showHotelName_whenUserIsLoggedIn() throws Exception {
        assertTrue(screen("main.fxml").contains("styleClass=\"brand\""));
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenAnyTable_alignNumbersRight_whenColumnHasNumbers() throws Exception {
        Pattern numberColumn = Pattern.compile(
                "<TableColumn[^>]*text=\"(Quantidade|Preço|Capacidade|Número|Quarto)[^\"]*\"[^>]*>");
        StringBuilder missing = new StringBuilder();
        Path folder = Path.of(ScreenFlowTest.class.getResource("style.css").toURI()).getParent();
        try (var files = Files.list(folder)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".fxml")).toList()) {
                Matcher column = numberColumn.matcher(Files.readString(file));
                while (column.find()) {
                    if (!column.group().contains("number-column")) {
                        missing.append(file.getFileName()).append(": ").append(column.group(1)).append("; ");
                    }
                }
            }
        }

        assertTrue(missing.isEmpty(), "Not right aligned: " + missing);
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onOpenRoomsScreen_showRoomItemsInSidePanel_whenManagerOpensScreen() throws Exception {
        String rooms = screen("rooms.fxml");
        int table = rooms.indexOf("fx:id=\"roomTable\"");
        int panel = rooms.indexOf("fx:id=\"formBox\"");

        assertTrue(rooms.contains("<HBox styleClass=\"app-view, screen\""));
        assertTrue(table >= 0 && panel > table);
        assertTrue(rooms.indexOf("text=\"Dados do quarto\"") > panel);
        assertTrue(rooms.indexOf("text=\"Itens do quarto\"") > rooms.indexOf("text=\"Dados do quarto\""));
    }

    private static boolean startsDisabled(String fxml, String action) {
        Matcher button = Pattern.compile("<Button[^>]*#" + action + "[^>]*>").matcher(fxml);
        return button.find() && button.group().contains("disable=\"true\"");
    }
}
