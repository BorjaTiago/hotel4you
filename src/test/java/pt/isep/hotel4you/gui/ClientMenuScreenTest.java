package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Tests the side menu of the client after the card login (H4Y-201). */
class ClientMenuScreenTest {

    private static String resource(String name) throws IOException, URISyntaxException {
        return Files.readString(Path.of(ClientMenuScreenTest.class.getResource(name).toURI()));
    }

    private static String source(String name) throws IOException {
        return Files.readString(Path.of("src/main/java/pt/isep/hotel4you/gui/" + name));
    }

    @Test
    @Tag("H4Y-201-AC-1")
    void onOpenClientMenu_showEntriesAndFeedbackOnly_whenClientLogsInWithCard() throws Exception {
        String menu = resource("client-main.fxml");

        assertTrue(menu.contains("fx:controller=\"pt.isep.hotel4you.gui.ClientMainController\""));
        assertTrue(menu.contains("fx:id=\"entriesButton\" text=\"Entradas\""));
        assertTrue(menu.contains("fx:id=\"feedbackButton\" text=\"Sugestões/Reclamações\""));
        assertEquals(2, Pattern.compile("navigation-button").matcher(menu).results().count());
        assertFalse(menu.contains("gui.MainController\""));
    }

    @Test
    @Tag("H4Y-201-AC-1")
    @Tag("H4Y-201-AC-6")
    void onLogin_openClientMenu_onlyAfterCardIsAccepted() throws Exception {
        String login = source("CardLoginController.java");

        assertTrue(Pattern.compile("try \\{\\s*HotelApp\\.currentCard = facade\\.loginWithCard\\([^;]*;"
                + "\\s*[^;]*load\\(\"client-main\\.fxml\"\\)\\);").matcher(login).find());
        assertFalse(login.contains("\"my-card.fxml\""));
    }

    @Test
    @Tag("H4Y-201-AC-2")
    void onOpenEntries_showPlaceAndTimeOfEachPass_whenClientChoosesEntries() throws Exception {
        String page = resource("my-card.fxml");
        String menu = source("ClientMainController.java");

        assertTrue(page.contains("fx:id=\"entryTable\""));
        assertTrue(page.contains("fx:id=\"placeColumn\" text=\"Local\""));
        assertTrue(page.contains("fx:id=\"timeColumn\" text=\"Hora da entrada\""));
        assertTrue(menu.contains("openScreen(\"my-card.fxml\", entriesButton);"));
    }

    @Test
    @Tag("H4Y-201-AC-2")
    void onOpenEntries_keepRowsOfPassesVisible_whenCardHasManyPlaces() throws Exception {
        String page = resource("my-card.fxml");

        assertTrue(Pattern.compile("<TableView fx:id=\"entryTable\"[^>]*minHeight=\"160\"").matcher(page).find());
        assertTrue(Pattern.compile("<ScrollPane[^>]*prefHeight=\"240\"").matcher(page).find());
    }

    @Test
    @Tag("H4Y-201-AC-3")
    void onOpenFeedback_showTypeDateAndTextReadOnly_whenClientChoosesFeedback() throws Exception {
        String page = resource("reservation-feedback.fxml");
        String menu = source("ClientMainController.java");

        assertTrue(page.contains("userData=\"RESERVATION\""));
        assertTrue(page.contains("fx:controller=\"pt.isep.hotel4you.gui.FeedbackListController\""));
        assertTrue(page.contains("fx:id=\"typeColumn\" text=\"Tipo\""));
        assertTrue(page.contains("fx:id=\"createdAtColumn\" text=\"Data e hora\""));
        assertTrue(page.contains("fx:id=\"descriptionColumn\" text=\"Texto\""));
        assertFalse(page.contains("editable=\"true\""));
        assertFalse(page.contains("Button"));
        assertTrue(menu.contains("openScreen(\"reservation-feedback.fxml\", feedbackButton);"));
    }
}
