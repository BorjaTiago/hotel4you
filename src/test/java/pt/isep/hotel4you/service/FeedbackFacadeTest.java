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
import pt.isep.hotel4you.domain.CardType;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.ClientReservation;
import pt.isep.hotel4you.domain.DocumentType;
import pt.isep.hotel4you.domain.FeedbackType;
import pt.isep.hotel4you.domain.MagneticCard;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.Permission;
import pt.isep.hotel4you.domain.Receptionist;
import pt.isep.hotel4you.domain.ReservationStatus;
import pt.isep.hotel4you.domain.RestaurantStaff;
import pt.isep.hotel4you.domain.User;

/** Tests the suggestion and complaint record and list at the facade boundary (H4Y-111, H4Y-131, H4Y-192, H4Y-193, H4Y-201, H4Y-216). */
class FeedbackFacadeTest {
    private final User manager = new Manager(1L, "Rui Costa", "rui", "hash");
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

    @Test
    @Tag("H4Y-131-AC-4")
    @Tag("H4Y-193-AC-1")
    void onListFeedback_returnOnlyComplaints_whenManagerOpensComplaints() {
        facade.saveFeedback(null, null, FeedbackType.SUGGESTION, "Mais toalhas.", receptionist);
        facade.saveFeedback(null, null, FeedbackType.COMPLAINT, "Barulho.", receptionist);

        assertEquals(repository.findByType(FeedbackType.COMPLAINT),
                facade.listFeedback(FeedbackType.COMPLAINT, manager));
        assertEquals(1, facade.listFeedback(FeedbackType.COMPLAINT, manager).size());
    }

    @Test
    @Tag("H4Y-131-AC-4")
    @Tag("H4Y-193-AC-4")
    void onListFeedback_returnEmptyList_whenNoFeedbackExists() {
        assertTrue(facade.listFeedback(FeedbackType.SUGGESTION, manager).isEmpty());
    }

    @Test
    @Tag("H4Y-131-AC-3")
    @Tag("H4Y-193-AC-5")
    void onListFeedback_throwAccessDenied_whenActorIsReceptionist() {
        assertThrows(AccessDeniedException.class,
                () -> facade.listFeedback(FeedbackType.COMPLAINT, receptionist));
    }

    @Test
    @Tag("H4Y-131-AC-3")
    void onCanUse_showListOnlyToManager_whenViewFeedbackPermission() {
        assertTrue(facade.canUse(manager, Permission.VIEW_FEEDBACK));
        assertFalse(facade.canUse(receptionist, Permission.VIEW_FEEDBACK));
        assertFalse(facade.canUse(restaurantStaff, Permission.VIEW_FEEDBACK));
    }

    @Test
    @Tag("H4Y-201-AC-3")
    void onListCardFeedback_returnFeedbackOfCardReservation_whenClientCardIsLoggedIn() {
        Client client = new Client(7L, "Maria Sousa", DocumentType.CC, "12345678",
                LocalDate.of(1990, 5, 1), "912345678", "PT", null, null);
        ClientReservation reservation = new ClientReservation(21L, 202, LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 4), ReservationStatus.CHECKED_IN);
        facade.saveFeedback(client, reservation, FeedbackType.COMPLAINT, "Frio.", receptionist);
        MagneticCard card = new MagneticCard(5L, "12345", CardType.CLIENT, 21L, null, true, null);

        assertEquals(repository.saved(), facade.listCardFeedback(card));
    }

    @Test
    @Tag("H4Y-216-AC-2")
    @Tag("H4Y-216-AC-5")
    void onSaveCardFeedback_showSuggestionToClientAndManager_whenClientCardIsLoggedIn() {
        ClientReservation reservation = new ClientReservation(21L, 202, LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 4), ReservationStatus.CHECKED_IN);
        repository.activateCard(5L, null, reservation);
        MagneticCard card = new MagneticCard(5L, "12345", CardType.CLIENT, 21L, null, true, null);

        facade.saveCardFeedback(card, FeedbackType.SUGGESTION, "Mais toalhas.");

        assertEquals(1, facade.listCardFeedback(card).size());
        assertEquals(facade.listCardFeedback(card), facade.listFeedback(FeedbackType.SUGGESTION, manager));
    }
}
