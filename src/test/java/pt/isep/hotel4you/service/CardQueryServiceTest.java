package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.data.InMemoryCardAccessRecordRepository;
import pt.isep.hotel4you.data.InMemoryCardRepository;
import pt.isep.hotel4you.data.InMemoryClientRepository;
import pt.isep.hotel4you.data.InMemoryFloorRepository;
import pt.isep.hotel4you.data.InMemoryLocationRepository;
import pt.isep.hotel4you.data.InMemoryReservationRepository;
import pt.isep.hotel4you.data.InMemoryRoomRepository;
import pt.isep.hotel4you.data.InMemoryUserRepository;
import pt.isep.hotel4you.domain.CardAccessRecord;
import pt.isep.hotel4you.domain.CardEntry;
import pt.isep.hotel4you.domain.CardState;
import pt.isep.hotel4you.domain.CardSummary;
import pt.isep.hotel4you.domain.CardType;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.DocumentType;
import pt.isep.hotel4you.domain.Location;
import pt.isep.hotel4you.domain.MagneticCard;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.Receptionist;
import pt.isep.hotel4you.domain.Reservation;
import pt.isep.hotel4you.domain.ReservationStatus;
import pt.isep.hotel4you.domain.Room;
import pt.isep.hotel4you.domain.User;

/**
 * Tests the card queries with the place names (H4Y-155, H4Y-201), the card numbers (H4Y-156) and the
 * list of all cards (H4Y-202).
 */
class CardQueryServiceTest {

    private static final LocalDateTime FIRST = LocalDateTime.of(2026, 11, 24, 10, 0);
    private static final LocalDateTime SECOND = LocalDateTime.of(2026, 11, 24, 13, 30);

    private static final User MANAGER = new Manager(1L, "Rui Costa", "gestor", "hash");
    private static final User RECEPTIONIST = new Receptionist(2L, "Ana Silva", "ana", "hash");

    private final InMemoryCardAccessRecordRepository records = new InMemoryCardAccessRecordRepository();
    private int roomReads;
    private int zoneReads;
    private final InMemoryRoomRepository rooms = new InMemoryRoomRepository() {
        @Override
        public synchronized List<Room> findAll() {
            roomReads++;
            return super.findAll();
        }
    };
    private final InMemoryLocationRepository locations = new InMemoryLocationRepository() {
        @Override
        public Optional<Location> findById(long id) {
            zoneReads++;
            return super.findById(id);
        }
    };
    private final InMemoryReservationRepository reservations = new InMemoryReservationRepository();
    private final InMemoryClientRepository clients = new InMemoryClientRepository();
    private final InMemoryUserRepository users = new InMemoryUserRepository();
    private final InMemoryCardRepository cards = new InMemoryCardRepository(reservations, clients, users, rooms);
    private CardQueryService service;
    private Room room202;
    private Room room301;
    private Room room302;
    private Location restaurant;

    @BeforeEach
    void setUp() {
        rooms.addFloor(2);
        rooms.addRoomType("Duplo");
        room202 = rooms.save(new Room(null, 202, 2, "Duplo"), 10);
        rooms.addFloor(3);
        room301 = rooms.save(new Room(null, 301, 3, "Duplo"), 10);
        room302 = rooms.save(new Room(null, 302, 3, "Duplo"), 10);
        restaurant = locations.save(1, new Location(null, "Restaurante", true, true));
        InMemoryFloorRepository floors = new InMemoryFloorRepository();
        CardAccessService cardAccessService = new CardAccessService(cards, records,
                reservations, users, rooms, floors,
                new LocationService(floors, locations),
                new CardNumberGenerator(cards), new AccessCodeGenerator(), new AuthService(users),
                Clock.fixed(FIRST.toInstant(ZoneOffset.UTC), ZoneOffset.UTC));
        service = new CardQueryService(cardAccessService, cards, rooms, locations);
    }

    private MagneticCard card(String number, boolean blocked) {
        return cards.save(new MagneticCard(null, number, CardType.CLIENT, 1L, null, !blocked,
                blocked ? SECOND : null));
    }

    @Test
    @Tag("H4Y-155-AC-1")
    void onGetPlacesByCard_showRoomAndZoneWithTime_whenCardEnteredBoth() {
        MagneticCard card = card("12345", false);
        records.save(new CardAccessRecord(null, card.getId(), room202.getId(), null, FIRST));
        records.save(new CardAccessRecord(null, card.getId(), null, restaurant.getId(), SECOND));

        List<CardEntry> entries = service.getPlacesByCard("12345", MANAGER);

        assertEquals(List.of(
                new CardEntry("12345", CardType.CLIENT, "Quarto 202", FIRST),
                new CardEntry("12345", CardType.CLIENT, "Restaurante", SECOND)), entries);
    }

    @Test
    @Tag("H4Y-155-AC-1")
    void onGetPlacesByCard_showEntries_whenCardIsBlocked() {
        MagneticCard card = card("12345", true);
        records.save(new CardAccessRecord(null, card.getId(), room202.getId(), null, FIRST));

        List<CardEntry> entries = service.getPlacesByCard(" 12345 ", MANAGER);

        assertEquals(List.of(new CardEntry("12345", CardType.CLIENT, "Quarto 202", FIRST)), entries);
    }

    @Test
    @Tag("H4Y-155-AC-2")
    void onGetPlacesByCard_returnEmptyList_whenCardWasNeverUsed() {
        card("12346", false);

        assertTrue(service.getPlacesByCard("12346", MANAGER).isEmpty());
    }

    @Test
    @Tag("H4Y-155-AC-3")
    void onGetPlacesByCard_throw_whenCardDoesNotExist() {
        CardNotFoundException error = assertThrows(CardNotFoundException.class,
                () -> service.getPlacesByCard("99999", MANAGER));

        assertEquals("O cartão não existe.", error.getMessage());
    }

    @Test
    @Tag("H4Y-155-AC-4")
    void onGetPlacesByCard_throw_whenUserIsReceptionist() {
        card("12345", false);

        assertThrows(AccessDeniedException.class, () -> service.getPlacesByCard("12345", RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-155-AC-5")
    void onGetPlacesByCard_readEntriesThroughFacade_whenManagerAsks() {
        MagneticCard card = card("12345", false);
        records.save(new CardAccessRecord(null, card.getId(), room202.getId(), null, FIRST));
        HotelFacade facade = new HotelFacade(null, null, null, null, null, null, null, null, null, service, null, null,
                null, null, null);

        assertEquals(List.of(new CardEntry("12345", CardType.CLIENT, "Quarto 202", FIRST)),
                facade.getPlacesByCard("12345", MANAGER));
        assertThrows(CardNotFoundException.class, () -> facade.getPlacesByCard("99999", MANAGER));
    }

    @Test
    @Tag("H4Y-201-AC-2")
    void onListCardEntries_showOwnPlacesNewestFirst_whenClientCardEnteredPlaces() {
        MagneticCard card = card("12345", false);
        MagneticCard other = card("12346", false);
        records.save(new CardAccessRecord(null, card.getId(), room202.getId(), null, FIRST));
        records.save(new CardAccessRecord(null, other.getId(), room301.getId(), null, FIRST));
        records.save(new CardAccessRecord(null, card.getId(), null, restaurant.getId(), SECOND));
        HotelFacade facade = new HotelFacade(null, null, null, null, null, null, null, null, null, service, null, null,
                null, null, null);

        assertEquals(List.of(
                new CardEntry("12345", CardType.CLIENT, "Restaurante", SECOND),
                new CardEntry("12345", CardType.CLIENT, "Quarto 202", FIRST)), facade.listCardEntries(card));
    }

    @Test
    @Tag("H4Y-201-AC-2")
    void onListCardEntries_readEachZoneOnce_whenCardEnteredSameZoneManyTimes() {
        MagneticCard card = card("12345", false);
        records.save(new CardAccessRecord(null, card.getId(), null, restaurant.getId(), FIRST));
        records.save(new CardAccessRecord(null, card.getId(), null, restaurant.getId(), SECOND));
        records.save(new CardAccessRecord(null, card.getId(), null, restaurant.getId(), SECOND.plusHours(1)));
        zoneReads = 0;

        assertEquals(3, service.listCardEntries(card).size());
        assertEquals(1, zoneReads);
    }

    @Test
    @Tag("H4Y-201-AC-2")
    void onListCardEntries_readNoRooms_whenCardWasNeverUsed() {
        MagneticCard card = card("12345", false);
        roomReads = 0;

        assertTrue(service.listCardEntries(card).isEmpty());
        assertEquals(0, roomReads);
    }

    @Test
    @Tag("H4Y-201-AC-2")
    void onListCardEntries_returnEmptyList_whenCardWasNeverUsed() {
        assertTrue(service.listCardEntries(card("12345", false)).isEmpty());
    }

    @Test
    @Tag("H4Y-201-AC-2")
    void onListCardEntries_throw_whenNoCardIsLoggedIn() {
        assertThrows(IllegalArgumentException.class, () -> service.listCardEntries(null));
    }

    private MagneticCard masterCard(String number) {
        return cards.save(new MagneticCard(null, number, CardType.MASTER, null, 1L, true, null));
    }

    @Test
    @Tag("H4Y-156-AC-1")
    void onGetPassesByRoom_showCardWithTime_whenClientCardEnteredRoom() {
        MagneticCard card = card("12345", false);
        records.save(new CardAccessRecord(null, card.getId(), room301.getId(), null, FIRST));

        List<CardEntry> entries = service.getPassesByRoom("301", MANAGER);

        assertEquals(List.of(new CardEntry("12345", CardType.CLIENT, "Quarto 301", FIRST)), entries);
    }

    @Test
    @Tag("H4Y-156-AC-2")
    void onGetPassesByRoom_includeMasterCard_whenMasterCardEnteredRoom() {
        MagneticCard client = card("12345", false);
        MagneticCard master = masterCard("90001");
        records.save(new CardAccessRecord(null, client.getId(), room301.getId(), null, FIRST));
        records.save(new CardAccessRecord(null, master.getId(), room301.getId(), null, SECOND));
        records.save(new CardAccessRecord(null, master.getId(), room202.getId(), null, SECOND));

        List<CardEntry> entries = service.getPassesByRoom(" 301 ", MANAGER);

        assertEquals(List.of(
                new CardEntry("12345", CardType.CLIENT, "Quarto 301", FIRST),
                new CardEntry("90001", CardType.MASTER, "Quarto 301", SECOND)), entries);
    }

    @Test
    @Tag("H4Y-156-AC-2")
    void onGetPassesByRoom_showEntry_whenCardIsBlocked() {
        MagneticCard card = card("12345", true);
        records.save(new CardAccessRecord(null, card.getId(), room301.getId(), null, FIRST));

        assertEquals(List.of(new CardEntry("12345", CardType.CLIENT, "Quarto 301", FIRST)),
                service.getPassesByRoom("301", MANAGER));
    }

    @Test
    @Tag("H4Y-156-AC-3")
    void onGetPassesByRoom_returnEmptyList_whenNobodyEnteredRoom() {
        MagneticCard card = card("12345", false);
        records.save(new CardAccessRecord(null, card.getId(), room301.getId(), null, FIRST));

        assertTrue(service.getPassesByRoom(String.valueOf(room302.getNumber()), MANAGER).isEmpty());
    }

    @Test
    @Tag("H4Y-156-AC-4")
    void onGetPassesByRoom_throw_whenRoomDoesNotExist() {
        RoomNotFoundException error = assertThrows(RoomNotFoundException.class,
                () -> service.getPassesByRoom("999", MANAGER));

        assertEquals("O quarto não existe.", error.getMessage());
    }

    @Test
    @Tag("H4Y-156-AC-4")
    void onGetPassesByRoom_throw_whenRoomNumberIsNotValid() {
        assertThrows(RoomNotFoundException.class, () -> service.getPassesByRoom("abc", MANAGER));
        assertThrows(RoomNotFoundException.class, () -> service.getPassesByRoom(" ", MANAGER));
        assertThrows(RoomNotFoundException.class, () -> service.getPassesByRoom(null, MANAGER));
    }

    @Test
    @Tag("H4Y-156-AC-5")
    void onGetPassesByRoom_throw_whenUserIsReceptionist() {
        AccessDeniedException error = assertThrows(AccessDeniedException.class,
                () -> service.getPassesByRoom("301", RECEPTIONIST));

        assertEquals("Só o gestor pode consultar as entradas.", error.getMessage());
        assertThrows(AccessDeniedException.class, () -> service.getPassesByRoom("999", RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-156-AC-6")
    void onGetPassesByRoom_readEntriesThroughFacade_whenManagerAsks() {
        MagneticCard card = card("12345", false);
        records.save(new CardAccessRecord(null, card.getId(), room301.getId(), null, FIRST));
        HotelFacade facade = new HotelFacade(null, null, null, null, null, null, null, null, null, service, null, null,
                null, null, null);

        assertEquals(List.of(new CardEntry("12345", CardType.CLIENT, "Quarto 301", FIRST)),
                facade.getPassesByRoom("301", MANAGER));
        assertThrows(RoomNotFoundException.class, () -> facade.getPassesByRoom("999", MANAGER));
    }

    private User manager() {
        return users.save(new Manager(null, "Rui Costa", "gestor", "hash"));
    }

    private Reservation reservation(long id, Room room, String clientName, ReservationStatus status) {
        Client client = clients.save(new Client(null, clientName, DocumentType.CC, "1234567" + id,
                LocalDate.of(1990, 1, 1), "912345678", "Portuguesa", "cliente@example.com", null));
        Reservation reservation = new Reservation(id, client.getId(), room.getId(), LocalDate.of(2026, 12, 1),
                LocalDate.of(2026, 12, 3), status, 1L);
        reservations.add(reservation);
        return reservation;
    }

    @Test
    @Tag("H4Y-202-AC-1")
    void onListAllCards_showClientAndMasterCards_whenBothExist() {
        Reservation reservation = reservation(7L, room202, "Maria Sousa", ReservationStatus.CHECKED_IN);
        cards.save(new MagneticCard(null, "12345", CardType.CLIENT, reservation.getId(), null, true, null));
        User manager = manager();
        cards.save(new MagneticCard(null, "90001", CardType.MASTER, null, manager.getId(), true, null));

        List<CardSummary> list = service.listAllCards(MANAGER);

        assertEquals(List.of(
                new CardSummary("12345", null, CardType.CLIENT, 7L, "Maria Sousa", 202, CardState.ACTIVE),
                new CardSummary("90001", null, CardType.MASTER, null, "Rui Costa", null, CardState.ACTIVE)), list);
    }

    @Test
    @Tag("H4Y-202-AC-2")
    void onListAllCards_showEachState_whenCardsAreActiveBlockedAndDisabled() {
        Reservation staying = reservation(7L, room202, "Maria Sousa", ReservationStatus.CHECKED_IN);
        Reservation left = reservation(8L, room301, "João Lima", ReservationStatus.CHECKED_OUT);
        cards.save(new MagneticCard(null, "12345", CardType.CLIENT, staying.getId(), null, true, null));
        cards.save(new MagneticCard(null, "12346", CardType.CLIENT, left.getId(), null, false, null));
        User manager = manager();
        cards.save(new MagneticCard(null, "90001", CardType.MASTER, null, manager.getId(), false, SECOND));

        List<CardState> states = service.listAllCards(MANAGER).stream().map(CardSummary::state).toList();

        assertEquals(List.of(CardState.ACTIVE, CardState.DISABLED, CardState.BLOCKED), states);
    }

    @Test
    @Tag("H4Y-202-AC-3")
    void onListAllCards_showManagerWithoutReservationAndRoom_whenCardIsMaster() {
        User manager = manager();
        cards.save(new MagneticCard(null, "90001", CardType.MASTER, null, manager.getId(), true, null));

        CardSummary master = service.listAllCards(MANAGER).get(0);

        assertEquals("Rui Costa", master.owner());
        assertEquals(null, master.reservationId());
        assertEquals(null, master.roomNumber());
    }

    @Test
    @Tag("H4Y-202-AC-4")
    void onListAllCards_returnEmptyList_whenNoCardExists() {
        assertTrue(service.listAllCards(MANAGER).isEmpty());
    }

    @Test
    @Tag("H4Y-202-AC-5")
    @Tag("H4Y-218-AC-5")
    void onListAllCards_throw_whenUserIsNotManager() {
        card("12345", false);

        AccessDeniedException error = assertThrows(AccessDeniedException.class,
                () -> service.listAllCards(RECEPTIONIST));

        assertEquals("Só o gestor pode consultar os cartões.", error.getMessage());
        assertThrows(AccessDeniedException.class, () -> service.listAllCards(null));
    }

    @Test
    @Tag("H4Y-202-AC-1")
    void onListAllCards_readCardsThroughFacade_whenManagerAsks() {
        Reservation reservation = reservation(7L, room202, "Maria Sousa", ReservationStatus.CHECKED_IN);
        cards.save(new MagneticCard(null, "12345", CardType.CLIENT, reservation.getId(), null, true, null));
        HotelFacade facade = new HotelFacade(null, null, null, null, null, null, null, null, null, service, null, null,
                null, null, null);

        assertEquals(List.of(new CardSummary("12345", null, CardType.CLIENT, 7L, "Maria Sousa", 202, CardState.ACTIVE)),
                facade.listAllCards(MANAGER));
    }

    @Test
    @Tag("H4Y-218-AC-1")
    void onListAllCards_showNumberAndCode_whenClientCardHasReadableCode() {
        Reservation reservation = reservation(7L, room202, "Maria Sousa", ReservationStatus.CHECKED_IN);
        cards.save(new MagneticCard(null, "12345", CardType.CLIENT, reservation.getId(), null, true, null,
                "hash", "ABC234"));

        List<CardSummary> list = service.listAllCards(MANAGER);

        assertEquals(List.of(
                new CardSummary("12345", "ABC234", CardType.CLIENT, 7L, "Maria Sousa", 202, CardState.ACTIVE)),
                list);
    }

    @Test
    @Tag("H4Y-218-AC-6")
    void onListAllCards_hideCode_whenCardIsMaster() {
        User manager = manager();
        cards.save(new MagneticCard(null, "90001", CardType.MASTER, null, manager.getId(), true, null,
                "hash", "XYZ789"));

        List<CardSummary> list = service.listAllCards(MANAGER);

        assertEquals(List.of(
                new CardSummary("90001", null, CardType.MASTER, null, "Rui Costa", null, CardState.ACTIVE)),
                list);
    }

    @Test
    @Tag("H4Y-218-AC-3")
    void onListAllCards_showNoCode_whenOldCardHasOnlyHash() {
        Reservation reservation = reservation(7L, room202, "Maria Sousa", ReservationStatus.CHECKED_IN);
        cards.save(new MagneticCard(null, "12345", CardType.CLIENT, reservation.getId(), null, true, null, "hash"));

        assertNull(service.listAllCards(MANAGER).get(0).accessCode());
    }
}
