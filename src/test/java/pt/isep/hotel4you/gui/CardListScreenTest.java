package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Tests the screen with all cards and its menu button (H4Y-202), with the access code column (H4Y-218). */
class CardListScreenTest {

    private static String resource(String name) throws IOException, URISyntaxException {
        return Files.readString(Path.of(CardListScreenTest.class.getResource(name).toURI()));
    }

    private static String source(String className) throws IOException {
        return Files.readString(Path.of("src/main/java/pt/isep/hotel4you/gui/" + className + ".java"));
    }

    @Test
    @Tag("H4Y-202-AC-1")
    void onOpenCardList_showColumnsOfEachCard_whenManagerOpensScreen() throws Exception {
        String page = resource("cards.fxml");

        assertTrue(page.contains("fx:controller=\"pt.isep.hotel4you.gui.CardListController\""));
        assertTrue(page.contains("fx:id=\"numberColumn\" text=\"Número\""));
        assertTrue(page.contains("fx:id=\"typeColumn\" text=\"Tipo\""));
        assertTrue(page.contains("fx:id=\"reservationColumn\" text=\"Reserva\""));
        assertTrue(page.contains("fx:id=\"ownerColumn\" text=\"Cliente ou gestor\""));
        assertTrue(page.contains("fx:id=\"roomColumn\" text=\"Quarto\""));
        assertTrue(page.contains("fx:id=\"stateColumn\" text=\"Estado\""));
    }

    @Test
    @Tag("H4Y-202-AC-4")
    void onOpenCardList_showMessage_whenNoCardExists() throws Exception {
        assertTrue(resource("cards.fxml").contains("<placeholder><Label fx:id=\"emptyLabel\"/></placeholder>"));
        assertTrue(source("CardListController").contains("emptyLabel.setText(emptyText(chosenType()));"));
    }

    @Test
    @Tag("H4Y-202-AC-5")
    void onOpenMainWindow_showCardListOnlyToManager_whenUserLogsIn() throws Exception {
        String controller = source("MainController");

        assertTrue(resource("main.fxml").contains("fx:id=\"cardsButton\" text=\"Cartões\""));
        assertTrue(controller.contains("cardsButton.setVisible(facade.canUse(user, Permission.MANAGE_CARDS));"));
        assertTrue(controller.contains("openScreen(\"cards.fxml\", cardsButton);"));
        assertTrue(Pattern.compile("List\\.of\\([^)]*cardsButton", Pattern.DOTALL).matcher(controller).find());
    }

    @Test
    @Tag("H4Y-202-AC-6")
    void onOpenCardList_showTypeFilter_whenManagerOpensScreen() throws Exception {
        String page = resource("cards.fxml");

        assertTrue(page.contains("text=\"Todos\" toggleGroup=\"$typeGroup\" selected=\"true\""));
        assertTrue(page.contains("fx:id=\"clientToggle\" text=\"Cliente\" toggleGroup=\"$typeGroup\""));
        assertTrue(page.contains("fx:id=\"masterToggle\" text=\"Mestre\" toggleGroup=\"$typeGroup\""));
    }

    @Test
    @Tag("H4Y-202-AC-6")
    void onChooseType_keepErrorMessage_whenCardsWereNotLoaded() throws Exception {
        String list = source("CardListController");

        assertTrue(Pattern.compile("void applyFilter\\(\\) \\{\\s*if \\(!loaded\\) \\{\\s*return;").matcher(list).find());
        assertTrue(Pattern.compile("listAllCards\\(HotelApp\\.currentUser\\);\\s*loaded = true;").matcher(list).find());
    }

    @Test
    @Tag("H4Y-202-AC-5")
    void onOpenCardList_catchOnlyExpectedErrors_whenCardsCannotBeRead() throws Exception {
        String list = source("CardListController");

        assertTrue(list.contains("catch (AccessDeniedException | IllegalStateException error)"));
        assertFalse(list.contains("catch (RuntimeException"));
    }

    @Test
    @Tag("H4Y-202-AC-7")
    void onDoubleClickCard_openPlacesOfCard_whenManagerDoubleClicks() throws Exception {
        String list = source("CardListController");

        assertTrue(list.contains("getClickCount() == 2"));
        assertTrue(list.contains("\"card-places.fxml\", CardPlacesController.class"));
        assertTrue(source("CardPlacesController").contains("public void showCard(String number)"));
        assertTrue(source("ScreenLoader").contains(
                "public <T> Parent load(String fxmlName, Class<T> controllerType, Consumer<T> setup)"));
    }

    @Test
    @Tag("H4Y-218-AC-1")
    void onOpenCardList_showCodeColumnAfterNumber_whenManagerOpensScreen() throws Exception {
        String page = resource("cards.fxml");

        assertTrue(page.contains("fx:id=\"codeColumn\" text=\"Código\""));
        assertTrue(page.indexOf("fx:id=\"numberColumn\"") < page.indexOf("fx:id=\"codeColumn\""));
        assertTrue(page.indexOf("fx:id=\"codeColumn\"") < page.indexOf("fx:id=\"typeColumn\""));
        assertTrue(source("CardListController").contains(
                "codeColumn.setCellValueFactory(data -> new SimpleStringProperty(codeText(data.getValue())));"));
    }
}
