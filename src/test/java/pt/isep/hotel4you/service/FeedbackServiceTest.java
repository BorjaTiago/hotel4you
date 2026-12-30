package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import pt.isep.hotel4you.data.InMemoryFeedbackRepository;
import pt.isep.hotel4you.domain.CardType;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.ClientReservation;
import pt.isep.hotel4you.domain.DocumentType;
import pt.isep.hotel4you.domain.Feedback;
import pt.isep.hotel4you.domain.FeedbackType;
import pt.isep.hotel4you.domain.MagneticCard;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.Receptionist;
import pt.isep.hotel4you.domain.ReservationStatus;
import pt.isep.hotel4you.domain.RestaurantStaff;
import pt.isep.hotel4you.domain.User;

/** Tests the rules to register and list the suggestions and complaints (H4Y-111, H4Y-131, H4Y-192, H4Y-193, H4Y-201, H4Y-216, RF-27). */
class FeedbackServiceTest {
    private static final User MANAGER = new Manager(1L, "Rui Costa", "rui", "hash");
    private static final User RECEPTIONIST = new Receptionist(2L, "Ana Silva", "ana", "hash");
    private static final User RESTAURANT_STAFF = new RestaurantStaff(3L, "Joao Lima", "joao", "hash");
    private static final Client CLIENT = new Client(7L, "Maria Sousa", DocumentType.CC, "12345678",
            LocalDate.of(1990, 5, 1), "912345678", "PT", null, null);
    private static final ClientReservation RESERVATION = new ClientReservation(21L, 202,
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 4), ReservationStatus.CHECKED_OUT);

    private InMemoryFeedbackRepository repository;
    private FeedbackService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryFeedbackRepository();
        service = new FeedbackService(repository);
    }

    @Test
    @Tag("H4Y-111-AC-1")
    void onSave_saveSuggestionWithClientAndTime_whenReceptionistGivesTextAndClient() {
        Feedback feedback = service.save(CLIENT, null, FeedbackType.SUGGESTION, "Pequeno-almoço mais tarde.",
                RECEPTIONIST);

        assertEquals(FeedbackType.SUGGESTION, feedback.getType());
        assertSame(CLIENT, feedback.getClient());
        assertEquals("Pequeno-almoço mais tarde.", feedback.getDescription());
        assertEquals(InMemoryFeedbackRepository.NOW, feedback.getCreatedAt());
        assertEquals(1, repository.saved().size());
    }

    @Test
    @Tag("H4Y-111-AC-2")
    @Tag("H4Y-192-AC-2")
    void onSave_saveComplaintWithTime_whenNoClientIsChosen() {
        Feedback feedback = service.save(null, null, FeedbackType.COMPLAINT, "O ar condicionado faz barulho.",
                RECEPTIONIST);

        assertEquals(FeedbackType.COMPLAINT, feedback.getType());
        assertNull(feedback.getClient());
        assertNull(feedback.getReservation());
        assertEquals(InMemoryFeedbackRepository.NOW, feedback.getCreatedAt());
        assertEquals(1, repository.saved().size());
    }

    @Test
    @Tag("H4Y-111-AC-1")
    void onSave_removeOuterSpaces_whenTextHasSpaces() {
        Feedback feedback = service.save(null, null, FeedbackType.SUGGESTION, "  Mais toalhas.  ", RECEPTIONIST);

        assertEquals("Mais toalhas.", feedback.getDescription());
    }

    @Test
    @Tag("H4Y-111-AC-1")
    void onSave_saveFeedback_whenActorIsManager() {
        User manager = new Manager(1L, "Rui Costa", "rui", "hash");

        assertEquals(1L, service.save(null, null, FeedbackType.SUGGESTION, "Mais toalhas.", manager).getId());
    }

    @Test
    @Tag("H4Y-111-AC-1")
    void onSave_saveFeedback_whenTextHasMaximumLength() {
        String text = "a".repeat(Feedback.MAX_DESCRIPTION_LENGTH);

        assertEquals(text, service.save(null, null, FeedbackType.SUGGESTION, text, RECEPTIONIST).getDescription());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\n\t"})
    @Tag("H4Y-111-AC-3")
    void onSave_throwAndSaveNothing_whenTextIsEmpty(String text) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.save(CLIENT, null, FeedbackType.SUGGESTION, text, RECEPTIONIST));

        assertEquals("Escreva o texto da sugestão ou reclamação.", error.getMessage());
        assertTrue(repository.saved().isEmpty());
    }

    @Test
    @Tag("H4Y-111-AC-3")
    void onSave_throwAndSaveNothing_whenTextIsTooLong() {
        String text = "a".repeat(Feedback.MAX_DESCRIPTION_LENGTH + 1);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.save(null, null, FeedbackType.COMPLAINT, text, RECEPTIONIST));

        assertEquals("O texto tem no máximo 500 caracteres.", error.getMessage());
        assertTrue(repository.saved().isEmpty());
    }

    @Test
    @Tag("H4Y-111-AC-3")
    void onSave_throwAndSaveNothing_whenTypeIsMissing() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.save(null, null, null, "Mais toalhas.", RECEPTIONIST));

        assertEquals("Escolha o tipo: sugestão ou reclamação.", error.getMessage());
        assertTrue(repository.saved().isEmpty());
    }

    @Test
    @Tag("H4Y-111-AC-4")
    void onSave_throwAccessDenied_whenActorIsRestaurantStaff() {
        AccessDeniedException error = assertThrows(AccessDeniedException.class,
                () -> service.save(null, null, FeedbackType.COMPLAINT, "Mais toalhas.", RESTAURANT_STAFF));

        assertEquals("Não tem permissão para registar sugestões ou reclamações.", error.getMessage());
        assertTrue(repository.saved().isEmpty());
    }

    @Test
    @Tag("H4Y-111-AC-4")
    void onSave_throwAccessDenied_whenNoUserIsLoggedIn() {
        assertThrows(AccessDeniedException.class,
                () -> service.save(null, null, FeedbackType.COMPLAINT, "Mais toalhas.", null));
        assertTrue(repository.saved().isEmpty());
    }

    @Test
    @Tag("H4Y-111-AC-4")
    void onSave_checkPermissionFirst_whenDataIsAlsoInvalid() {
        assertThrows(AccessDeniedException.class, () -> service.save(null, null, null, "", RESTAURANT_STAFF));
    }

    @Test
    @Tag("H4Y-192-AC-1")
    void onSave_saveComplaintWithReservation_whenReservationIsChosen() {
        Feedback feedback = service.save(CLIENT, RESERVATION, FeedbackType.COMPLAINT,
                "O quarto estava frio.", RECEPTIONIST);

        assertSame(CLIENT, feedback.getClient());
        assertSame(RESERVATION, feedback.getReservation());
        assertEquals(FeedbackType.COMPLAINT, feedback.getType());
        assertEquals(1, repository.saved().size());
    }

    @Test
    @Tag("H4Y-192-AC-4")
    void onSave_throwAndSaveNothing_whenSuggestionHasReservation() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.save(CLIENT, RESERVATION, FeedbackType.SUGGESTION, "Mais toalhas.",
                        RECEPTIONIST));

        assertEquals("Só uma reclamação pode ficar ligada a uma reserva.", error.getMessage());
        assertTrue(repository.saved().isEmpty());
    }

    @Test
    @Tag("H4Y-192-AC-5")
    void onSave_throwAndSaveNothing_whenReservationHasNoClient() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.save(null, RESERVATION, FeedbackType.COMPLAINT, "Barulho.", RECEPTIONIST));

        assertEquals("Escolha o cliente da reserva.", error.getMessage());
        assertTrue(repository.saved().isEmpty());
    }

    @Test
    @Tag("H4Y-131-AC-1")
    @Tag("H4Y-193-AC-1")
    void onList_returnOnlyComplaintsNewestFirst_whenTypeIsComplaint() {
        service.save(CLIENT, null, FeedbackType.SUGGESTION, "Mais toalhas.", RECEPTIONIST);
        Feedback first = service.save(null, null, FeedbackType.COMPLAINT, "Barulho.", RECEPTIONIST);
        Feedback second = service.save(CLIENT, RESERVATION, FeedbackType.COMPLAINT, "Frio.", RECEPTIONIST);

        List<Feedback> list = service.list(FeedbackType.COMPLAINT, MANAGER);

        assertEquals(List.of(second, first), list);
        assertSame(RESERVATION, list.get(0).getReservation());
        assertEquals(InMemoryFeedbackRepository.NOW, list.get(0).getCreatedAt());
    }

    @Test
    @Tag("H4Y-131-AC-1")
    @Tag("H4Y-193-AC-3")
    void onList_returnOnlySuggestions_whenTypeIsSuggestion() {
        Feedback suggestion = service.save(CLIENT, null, FeedbackType.SUGGESTION, "Mais toalhas.",
                RECEPTIONIST);
        service.save(null, null, FeedbackType.COMPLAINT, "Barulho.", RECEPTIONIST);

        assertEquals(List.of(suggestion), service.list(FeedbackType.SUGGESTION, MANAGER));
    }

    @Test
    @Tag("H4Y-131-AC-2")
    @Tag("H4Y-193-AC-4")
    void onList_returnEmptyList_whenNoFeedbackOfTypeExists() {
        service.save(null, null, FeedbackType.SUGGESTION, "Mais toalhas.", RECEPTIONIST);

        assertTrue(service.list(FeedbackType.COMPLAINT, MANAGER).isEmpty());
    }

    @Test
    @Tag("H4Y-131-AC-3")
    @Tag("H4Y-193-AC-5")
    void onList_throwAccessDenied_whenActorIsReceptionist() {
        service.save(null, null, FeedbackType.COMPLAINT, "Barulho.", RECEPTIONIST);

        AccessDeniedException error = assertThrows(AccessDeniedException.class,
                () -> service.list(FeedbackType.COMPLAINT, RECEPTIONIST));

        assertEquals("Não tem permissão para consultar sugestões ou reclamações.", error.getMessage());
    }

    @Test
    @Tag("H4Y-131-AC-3")
    @Tag("H4Y-193-AC-5")
    void onList_throwAccessDenied_whenActorIsRestaurantStaff() {
        assertThrows(AccessDeniedException.class,
                () -> service.list(FeedbackType.SUGGESTION, RESTAURANT_STAFF));
    }

    @Test
    @Tag("H4Y-131-AC-3")
    @Tag("H4Y-193-AC-5")
    void onList_throwAccessDenied_whenNoUserIsLoggedIn() {
        assertThrows(AccessDeniedException.class, () -> service.list(FeedbackType.COMPLAINT, null));
    }

    // --- the client with the card reads the feedback of the reservation (H4Y-201) ---

    private static final MagneticCard CLIENT_CARD =
            new MagneticCard(5L, "12345", CardType.CLIENT, 21L, null, true, null);

    @Test
    @Tag("H4Y-201-AC-3")
    @Tag("H4Y-201-AC-5")
    void onListByCard_returnAllFeedbackOfCardReservationNewestFirst_whenReceptionAndClientRecorded() {
        ClientReservation other = new ClientReservation(22L, 301, LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 4), ReservationStatus.CHECKED_IN);
        Feedback byReception = service.save(CLIENT, RESERVATION, FeedbackType.COMPLAINT, "Frio.", RECEPTIONIST);
        service.save(CLIENT, other, FeedbackType.COMPLAINT, "Barulho.", RECEPTIONIST);
        service.save(CLIENT, null, FeedbackType.SUGGESTION, "Sem reserva.", RECEPTIONIST);
        Feedback byClient = repository.save(CLIENT, RESERVATION, FeedbackType.SUGGESTION, "Mais toalhas.");

        assertEquals(List.of(byClient, byReception), service.listByCard(CLIENT_CARD));
    }

    @Test
    @Tag("H4Y-201-AC-4")
    void onListByCard_returnEmptyList_whenReservationHasNoFeedback() {
        service.save(CLIENT, null, FeedbackType.COMPLAINT, "Barulho.", RECEPTIONIST);

        assertTrue(service.listByCard(CLIENT_CARD).isEmpty());
    }

    @Test
    @Tag("H4Y-201-AC-5")
    void onListByCard_throwAccessDenied_whenCardHasNoReservation() {
        MagneticCard master = new MagneticCard(6L, "90001", CardType.MASTER, null, 1L, true, null);

        AccessDeniedException error = assertThrows(AccessDeniedException.class,
                () -> service.listByCard(master));

        assertEquals("Só o cartão de uma reserva mostra as sugestões e reclamações.", error.getMessage());
        assertThrows(AccessDeniedException.class, () -> service.listByCard(null));
    }

    // --- the client with the card records feedback of the reservation (H4Y-216) ---

    @ParameterizedTest
    @EnumSource(FeedbackType.class)
    @Tag("H4Y-216-AC-1")
    @Tag("H4Y-216-AC-2")
    @Tag("H4Y-216-AC-5")
    void onSaveByCard_linkFeedbackToCardReservation_whenCardIsActive(FeedbackType type) {
        repository.activateCard(5L, CLIENT, RESERVATION);

        service.saveByCard(CLIENT_CARD, type, "  Mais toalhas.  ");

        List<Feedback> clientList = service.listByCard(CLIENT_CARD);
        assertEquals(1, clientList.size());
        assertEquals("Mais toalhas.", clientList.get(0).getDescription());
        List<Feedback> managerList = service.list(type, MANAGER);
        assertEquals(clientList, managerList);
        assertSame(RESERVATION, managerList.get(0).getReservation());
        assertSame(CLIENT, managerList.get(0).getClient());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   ", "\n\t"})
    @Tag("H4Y-216-AC-3")
    void onSaveByCard_throwAndSaveNothing_whenTextIsEmpty(String text) {
        repository.activateCard(5L, CLIENT, RESERVATION);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.saveByCard(CLIENT_CARD, FeedbackType.COMPLAINT, text));

        assertEquals("Escreva o texto da sugestão ou reclamação.", error.getMessage());
        assertTrue(repository.saved().isEmpty());
    }

    @Test
    @Tag("H4Y-216-AC-3")
    void onSaveByCard_throwAndSaveNothing_whenTextIsTooLongOrTypeIsMissing() {
        repository.activateCard(5L, CLIENT, RESERVATION);
        String text = "a".repeat(Feedback.MAX_DESCRIPTION_LENGTH + 1);

        assertThrows(IllegalArgumentException.class,
                () -> service.saveByCard(CLIENT_CARD, FeedbackType.COMPLAINT, text));
        assertThrows(IllegalArgumentException.class, () -> service.saveByCard(CLIENT_CARD, null, "Frio."));
        assertTrue(repository.saved().isEmpty());
    }

    @Test
    @Tag("H4Y-216-AC-4")
    void onSaveByCard_hideFeedbackFromOtherReservation_whenTwoCardsRecord() {
        ClientReservation other = new ClientReservation(22L, 301, LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 4), ReservationStatus.CHECKED_IN);
        repository.activateCard(5L, CLIENT, RESERVATION);
        repository.activateCard(8L, CLIENT, other);
        MagneticCard otherCard = new MagneticCard(8L, "54321", CardType.CLIENT, 22L, null, true, null);
        Feedback byReception = service.save(CLIENT, RESERVATION, FeedbackType.COMPLAINT, "Frio.", RECEPTIONIST);

        service.saveByCard(CLIENT_CARD, FeedbackType.SUGGESTION, "Mais toalhas.");
        service.saveByCard(otherCard, FeedbackType.COMPLAINT, "Barulho.");

        List<Feedback> list = service.listByCard(CLIENT_CARD);
        assertEquals(List.of("Mais toalhas.", "Frio."), list.stream().map(Feedback::getDescription).toList());
        assertSame(byReception, list.get(1));
    }

    @Test
    @Tag("H4Y-216-AC-6")
    void onSaveByCard_throwAndSaveNothing_whenCardWasDeactivatedAfterLogin() {
        repository.activateCard(5L, CLIENT, RESERVATION);
        repository.deactivateCard(5L);

        assertThrows(CardInactiveException.class,
                () -> service.saveByCard(CLIENT_CARD, FeedbackType.COMPLAINT, "Frio."));
        assertTrue(repository.saved().isEmpty());
    }

    @Test
    @Tag("H4Y-216-AC-6")
    void onSaveByCard_throwAccessDenied_whenCardHasNoReservation() {
        MagneticCard master = new MagneticCard(6L, "90001", CardType.MASTER, null, 1L, true, null);

        assertThrows(AccessDeniedException.class,
                () -> service.saveByCard(master, FeedbackType.COMPLAINT, "Frio."));
        assertThrows(AccessDeniedException.class,
                () -> service.saveByCard(null, FeedbackType.COMPLAINT, "Frio."));
        assertTrue(repository.saved().isEmpty());
    }
}
