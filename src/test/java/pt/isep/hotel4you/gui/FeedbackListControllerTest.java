package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.DocumentType;
import pt.isep.hotel4you.domain.Feedback;
import pt.isep.hotel4you.domain.FeedbackType;

/** Tests the texts of the manager list of suggestions and complaints (H4Y-131, H4Y-193), and of the client list of the reservation (H4Y-201). */
class FeedbackListControllerTest {
    private static final LocalDateTime TIME = LocalDateTime.of(2026, 11, 27, 9, 5);

    @Test
    @Tag("H4Y-131-AC-1")
    void onDateTimeText_showDateAndTime_whenFeedbackIsSaved() {
        Feedback feedback = new Feedback(4L, null, null, FeedbackType.SUGGESTION, "Mais toalhas.", TIME);

        assertEquals("27/11/2026 09:05", FeedbackListController.dateTimeText(feedback));
    }

    @Test
    @Tag("H4Y-131-AC-1")
    void onClientText_showClientName_whenFeedbackHasClient() {
        Client client = new Client(7L, "Maria Sousa", DocumentType.CC, "12345678",
                LocalDate.of(1990, 5, 1), "912345678", "PT", null, null);
        Feedback feedback = new Feedback(4L, client, null, FeedbackType.SUGGESTION, "Mais toalhas.", TIME);

        assertEquals("Maria Sousa", FeedbackListController.clientText(feedback));
    }

    @Test
    @Tag("H4Y-131-AC-1")
    void onClientText_showNoClient_whenFeedbackHasNoClient() {
        Feedback feedback = new Feedback(5L, null, null, FeedbackType.COMPLAINT, "Barulho.", TIME);

        assertEquals("Sem cliente", FeedbackListController.clientText(feedback));
    }

    @Test
    @Tag("H4Y-131-AC-2")
    @Tag("H4Y-193-AC-4")
    void onEmptyText_tellThatNoComplaintExists_whenComplaintPageIsEmpty() {
        assertEquals("Ainda não existem reclamações registadas.",
                FeedbackListController.emptyText(FeedbackType.COMPLAINT));
    }

    @Test
    @Tag("H4Y-131-AC-2")
    @Tag("H4Y-193-AC-4")
    void onEmptyText_tellThatNoSuggestionExists_whenSuggestionPageIsEmpty() {
        assertEquals("Ainda não existem sugestões registadas.",
                FeedbackListController.emptyText(FeedbackType.SUGGESTION));
    }

    @Test
    @Tag("H4Y-201-AC-4")
    void onEmptyText_tellThatReservationHasNoFeedback_whenReservationPageIsEmpty() {
        assertEquals("Ainda não existem sugestões nem reclamações nesta reserva.",
                FeedbackListController.emptyText(null));
    }

    @Test
    @Tag("H4Y-216-AC-1")
    @Tag("H4Y-216-AC-2")
    void onSavedText_nameTheType_whenClientSavesFeedback() {
        assertEquals("Reclamação registada. O gestor vai recebê-la.",
                FeedbackListController.savedText(FeedbackType.COMPLAINT));
        assertEquals("Sugestão registada. O gestor vai recebê-la.",
                FeedbackListController.savedText(FeedbackType.SUGGESTION));
    }
}
