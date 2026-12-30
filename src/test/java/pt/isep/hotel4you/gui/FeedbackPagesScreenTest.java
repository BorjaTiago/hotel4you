package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Tests that the manager has one page for complaints and one for suggestions (H4Y-193), both with the reservation (H4Y-216). */
class FeedbackPagesScreenTest {

    private static String resource(String name) throws IOException, URISyntaxException {
        return Files.readString(Path.of(FeedbackPagesScreenTest.class.getResource(name).toURI()));
    }

    private static String mainControllerSource() throws IOException {
        return Files.readString(Path.of("src/main/java/pt/isep/hotel4you/gui/MainController.java"));
    }

    @Test
    @Tag("H4Y-193-AC-1")
    void onOpenComplaintsPage_showComplaintsWithReservationColumn_whenManagerClicks() throws Exception {
        String page = resource("complaints.fxml");

        assertTrue(page.contains("userData=\"COMPLAINT\""));
        assertTrue(page.contains("fx:controller=\"pt.isep.hotel4you.gui.FeedbackListController\""));
        assertTrue(page.contains("text=\"Reclamações\""));
        assertTrue(page.contains("fx:id=\"reservationColumn\" text=\"Reserva\""));
    }

    @Test
    @Tag("H4Y-193-AC-3")
    @Tag("H4Y-216-AC-5")
    void onOpenSuggestionsPage_showSuggestionsWithReservationColumn_whenManagerClicks() throws Exception {
        String page = resource("suggestions.fxml");

        assertTrue(page.contains("userData=\"SUGGESTION\""));
        assertTrue(page.contains("fx:controller=\"pt.isep.hotel4you.gui.FeedbackListController\""));
        assertTrue(page.contains("text=\"Sugestões\""));
        assertTrue(page.contains("fx:id=\"reservationColumn\" text=\"Reserva\""));
    }

    @Test
    @Tag("H4Y-193-AC-1")
    @Tag("H4Y-193-AC-3")
    void onOpenMainWindow_replaceMixedList_whenTwoPagesExist() throws Exception {
        assertNull(FeedbackPagesScreenTest.class.getResource("feedback-list.fxml"));
        String menu = resource("main.fxml");

        assertTrue(menu.contains("fx:id=\"complaintsButton\" text=\"Ver reclamações\""));
        assertTrue(menu.contains("fx:id=\"suggestionsButton\" text=\"Ver sugestões\""));
        assertFalse(menu.contains("feedbackListButton"));
    }

    @Test
    @Tag("H4Y-193-AC-5")
    void onOpenMainWindow_showPagesOnlyToManager_whenUserLogsIn() throws Exception {
        String controller = mainControllerSource();

        assertTrue(controller.contains(
                "complaintsButton.setVisible(facade.canUse(user, Permission.VIEW_FEEDBACK));"));
        assertTrue(controller.contains(
                "suggestionsButton.setVisible(facade.canUse(user, Permission.VIEW_FEEDBACK));"));
    }

    @Test
    @Tag("H4Y-193-AC-1")
    @Tag("H4Y-193-AC-3")
    void onOpenFeedbackPages_markTheirMenuButtons_whenClicked() throws Exception {
        String controller = mainControllerSource();

        assertTrue(controller.contains("openScreen(\"complaints.fxml\", complaintsButton);"));
        assertTrue(controller.contains("openScreen(\"suggestions.fxml\", suggestionsButton);"));
        assertTrue(Pattern.compile("List\\.of\\([^)]*suggestionsButton[^)]*complaintsButton",
                Pattern.DOTALL).matcher(controller).find());
    }
}
