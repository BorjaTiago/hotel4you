package pt.isep.hotel4you.service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import pt.isep.hotel4you.data.CardRepository;
import pt.isep.hotel4you.data.ClientRepository;
import pt.isep.hotel4you.data.LocationRepository;
import pt.isep.hotel4you.data.ReservationRepository;
import pt.isep.hotel4you.data.RoomRepository;
import pt.isep.hotel4you.data.UserRepository;
import pt.isep.hotel4you.domain.CardAccessRecord;
import pt.isep.hotel4you.domain.CardEntry;
import pt.isep.hotel4you.domain.CardSummary;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.Location;
import pt.isep.hotel4you.domain.MagneticCard;
import pt.isep.hotel4you.domain.Permission;
import pt.isep.hotel4you.domain.Reservation;
import pt.isep.hotel4you.domain.Room;
import pt.isep.hotel4you.domain.User;

/**
 * Reads the cards and their entries for the manager screens (RF-20, RF-21, H4Y-202). It uses the
 * queries of {@link CardAccessService} and adds the card number and the name of each place. Blocked
 * cards can still be queried. It also lists all cards with their owner, room and state.
 */
public class CardQueryService {

    private final CardAccessService cardAccessService;
    private final CardRepository cardRepository;
    private final RoomRepository roomRepository;
    private final LocationRepository locationRepository;
    private final ReservationRepository reservationRepository;
    private final ClientRepository clientRepository;
    private final UserRepository userRepository;

    /**
     * Creates the service.
     *
     * @param cardAccessService reads the entries and checks the permission
     * @param cardRepository reads the cards
     * @param roomRepository reads the room numbers
     * @param locationRepository reads the zone names
     * @param reservationRepository reads the reservation of each client card
     * @param clientRepository reads the client of each reservation
     * @param userRepository reads the staff user or manager of each staff or master card
     */
    public CardQueryService(CardAccessService cardAccessService, CardRepository cardRepository,
            RoomRepository roomRepository, LocationRepository locationRepository,
            ReservationRepository reservationRepository, ClientRepository clientRepository,
            UserRepository userRepository) {
        this.cardAccessService = cardAccessService;
        this.cardRepository = cardRepository;
        this.roomRepository = roomRepository;
        this.locationRepository = locationRepository;
        this.reservationRepository = reservationRepository;
        this.clientRepository = clientRepository;
        this.userRepository = userRepository;
    }

    /**
     * Lists all cards, client and master, the oldest first (H4Y-202). A client card of a
     * reservation shows the reservation, the client and the room. A staff or master card shows
     * its user and has no reservation and no room.
     *
     * @param actor the logged-in user
     * @return one line per card, or an empty list if no card exists
     * @throws AccessDeniedException if the user is not a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<CardSummary> listAllCards(User actor) {
        if (!Permission.MANAGE_CARDS.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode consultar os cartões.");
        }
        List<MagneticCard> cards = cardRepository.findAll();
        if (cards.isEmpty()) {
            return List.of();
        }
        Map<Long, Room> rooms = roomRepository.findAll().stream()
                .collect(Collectors.toMap(Room::getId, Function.identity()));
        return cards.stream().map(card -> summary(card, rooms)).toList();
    }

    private CardSummary summary(MagneticCard card, Map<Long, Room> rooms) {
        if (card.getReservationId() == null) {
            String owner = userRepository.findById(card.getUserId()).map(User::getName).orElse("");
            return new CardSummary(card.getNumber(), card.getType(), null, owner, null, card.getState());
        }
        Optional<Reservation> reservation = reservationRepository.findById(card.getReservationId());
        String owner = reservation.map(Reservation::getClientId)
                .flatMap(clientRepository::findById)
                .map(Client::getName)
                .orElse("");
        Integer roomNumber = reservation.map(value -> rooms.get(value.getRoomId()))
                .map(Room::getNumber)
                .orElse(null);
        return new CardSummary(card.getNumber(), card.getType(), card.getReservationId(), owner, roomNumber,
                card.getState());
    }

    /**
     * Lists the places a card entered, the oldest first (RF-20).
     *
     * @param number the card number
     * @param actor the logged-in user
     * @return one line per entry, or an empty list if the card was never used
     * @throws AccessDeniedException if the user is not a manager
     * @throws CardNotFoundException if no card has this number
     * @throws IllegalStateException if the database is not available
     */
    public List<CardEntry> getPlacesByCard(String number, User actor) {
        List<CardAccessRecord> records = cardAccessService.getPlacesByCard(number, actor);
        MagneticCard card = cardRepository.findByNumber(number.trim()).orElseThrow(CardNotFoundException::new);
        Map<Long, Room> rooms = roomRepository.findAll().stream()
                .collect(Collectors.toMap(Room::getId, Function.identity()));
        return records.stream()
                .map(record -> new CardEntry(card.getNumber(), card.getType(), placeName(record, rooms),
                        record.getEntryDateTime()))
                .toList();
    }

    /**
     * Lists the cards that entered a room, the oldest first (RF-21). Master card entries are
     * included.
     *
     * @param roomNumber the room number, as typed or chosen by the manager
     * @param actor the logged-in user
     * @return one line per entry, or an empty list if nobody entered the room
     * @throws AccessDeniedException if the user is not a manager
     * @throws RoomNotFoundException if no room has this number
     * @throws IllegalStateException if the database is not available
     */
    public List<CardEntry> getPassesByRoom(String roomNumber, User actor) {
        if (!Permission.MANAGE_CARDS.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode consultar as entradas.");
        }
        Room room = findRoom(roomNumber);
        String place = "Quarto " + room.getNumber();
        return cardAccessService.getPassesByRoom(room, actor).stream()
                .map(record -> {
                    MagneticCard card = cardRepository.findById(record.getCardId())
                            .orElseThrow(CardNotFoundException::new);
                    return new CardEntry(card.getNumber(), card.getType(), place, record.getEntryDateTime());
                })
                .toList();
    }

    private Room findRoom(String roomNumber) {
        int number;
        try {
            number = Integer.parseInt(roomNumber == null ? "" : roomNumber.trim());
        } catch (NumberFormatException e) {
            throw new RoomNotFoundException();
        }
        return roomRepository.findAll().stream()
                .filter(room -> room.getNumber() == number)
                .findFirst()
                .orElseThrow(RoomNotFoundException::new);
    }

    private String placeName(CardAccessRecord record, Map<Long, Room> rooms) {
        if (record.getRoomId() != null) {
            Room room = rooms.get(record.getRoomId());
            return room == null ? "Quarto removido" : "Quarto " + room.getNumber();
        }
        return locationRepository.findById(record.getLocationId())
                .map(Location::getName)
                .orElse("Local removido");
    }
}
