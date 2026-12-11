package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.data.InMemoryFeedbackRepository;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.ClientReservation;
import pt.isep.hotel4you.domain.DocumentType;
import pt.isep.hotel4you.domain.FeedbackType;
import pt.isep.hotel4you.domain.Permission;
import pt.isep.hotel4you.domain.Receptionist;
import pt.isep.hotel4you.domain.ReservationStatus;
import pt.isep.hotel4you.domain.RestaurantStaff;
import pt.isep.hotel4you.domain.User;

/** Tests the suggestion and complaint registration at the facade boundary (H4Y-111, H4Y-192). */
class FeedbackFacadeTest {
    private final User receptionist = new Receptionist(2L, "Ana Silva", "ana", "hash");
    private final User restaurantStaff = new RestaurantStaff(3L, "Joao Lima", "joao", "hash");
    private InMemoryFeedbackRepository repository;
    private HotelFacade facade;

    @BeforeEach
    void setUp() {
        repository = new InMemoryFeedbackRepository();
        facade = new HotelFacade(null, null, null, null, null, null, null, null, null, null, null,
                new FeedbackService(repository),
                null, null, null);
    }

    @Test
    @Tag("H4Y-111-AC-1")
    void onSaveFeedback_saveSuggestion_whenReceptionistRegisters() {
        assertEquals(FeedbackType.SUGGESTION,
                facade.saveFeedback(null, null, FeedbackType.SUGGESTION, "Mais toalhas.", receptionist).getType());
        assertEquals(1, repository.saved().size());
    }

    @Test
    @Tag("H4Y-192-AC-1")
    void onSaveFeedback_saveComplaintWithReservation_whenReceptionistChoosesReservation() {
        Client client = new Client(7L, "Maria Sousa", DocumentType.CC, "12345678",
                LocalDate.of(1990, 5, 1), "912345678", "PT", null, null);
        ClientReservation reservation = new ClientReservation(21L, 202, LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 4), ReservationStatus.CHECKED_OUT);

        assertEquals(reservation, facade.saveFeedback(client, reservation, FeedbackType.COMPLAINT,
                "O quarto estava frio.", receptionist).getReservation());
        assertEquals(1, repository.saved().size());
    }

    @Test
    @Tag("H4Y-111-AC-3")
    void onSaveFeedback_throwAndSaveNothing_whenTextIsEmpty() {
        assertThrows(IllegalArgumentException.class,
                () -> facade.saveFeedback(null, null, FeedbackType.COMPLAINT, " ", receptionist));
        assertTrue(repository.saved().isEmpty());
    }

    @Test
    @Tag("H4Y-111-AC-4")
    void onSaveFeedback_throwAccessDenied_whenActorIsRestaurantStaff() {
        assertThrows(AccessDeniedException.class,
                () -> facade.saveFeedback(null, null, FeedbackType.COMPLAINT, "Mais toalhas.", restaurantStaff));
        assertTrue(repository.saved().isEmpty());
    }

    @Test
    @Tag("H4Y-111-AC-4")
    void onCanUse_showMenuOnlyToReception_whenFeedbackPermission() {
        assertTrue(facade.canUse(receptionist, Permission.REGISTER_FEEDBACK));
        assertFalse(facade.canUse(restaurantStaff, Permission.REGISTER_FEEDBACK));
    }
}
