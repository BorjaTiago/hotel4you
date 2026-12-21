package pt.isep.hotel4you.data;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import pt.isep.hotel4you.domain.CardSummary;
import pt.isep.hotel4you.domain.CardType;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.MagneticCard;
import pt.isep.hotel4you.domain.Reservation;
import pt.isep.hotel4you.domain.Room;
import pt.isep.hotel4you.domain.User;

/** Keeps cards in memory. Unit tests use it instead of the database. */
public class InMemoryCardRepository implements CardRepository {

    private final Map<String, MagneticCard> cards = new HashMap<>();
    private final ReservationRepository reservations;
    private final ClientRepository clients;
    private final UserRepository users;
    private final RoomRepository rooms;
    private long nextId = 1;

    /** Creates a double with no reservations, clients, users or rooms. */
    public InMemoryCardRepository() {
        this(new InMemoryReservationRepository(), new InMemoryClientRepository(), new InMemoryUserRepository(),
                new InMemoryRoomRepository());
    }

    /**
     * Creates a double that reads the owner and the room of each card from the given stores.
     *
     * @param reservations the reservations of the client cards
     * @param clients the clients of the reservations
     * @param users the users of the staff and master cards
     * @param rooms the rooms of the reservations
     */
    public InMemoryCardRepository(ReservationRepository reservations, ClientRepository clients,
            UserRepository users, RoomRepository rooms) {
        this.reservations = reservations;
        this.clients = clients;
        this.users = users;
        this.rooms = rooms;
    }

    @Override
    public Optional<MagneticCard> findByNumber(String number) {
        return Optional.ofNullable(cards.get(number));
    }

    @Override
    public Optional<MagneticCard> findById(long id) {
        return cards.values().stream()
                .filter(card -> Objects.equals(card.getId(), id))
                .findFirst();
    }

    @Override
    public boolean existsByNumber(String number) {
        return cards.containsKey(number);
    }

    @Override
    public Optional<MagneticCard> findByReservationId(long reservationId) {
        return cards.values().stream()
                .filter(card -> Objects.equals(card.getReservationId(), reservationId))
                .findFirst();
    }

    @Override
    public List<MagneticCard> findByUserId(long userId) {
        return cards.values().stream()
                .filter(card -> Objects.equals(card.getUserId(), userId))
                .sorted(Comparator.comparing(MagneticCard::getId))
                .toList();
    }

    @Override
    public List<MagneticCard> findMasters() {
        return cards.values().stream()
                .filter(card -> card.getType() == CardType.MASTER)
                .sorted(Comparator.comparing(MagneticCard::getId))
                .toList();
    }

    @Override
    public List<CardSummary> findSummaries() {
        return cards.values().stream()
                .sorted(Comparator.comparing(MagneticCard::getId))
                .map(this::summary)
                .toList();
    }

    private CardSummary summary(MagneticCard card) {
        if (card.getReservationId() == null) {
            String owner = users.findById(card.getUserId()).map(User::getName).orElse("");
            return new CardSummary(card.getNumber(), card.getAccessCode(), card.getType(), null, owner, null,
                    card.getState());
        }
        Optional<Reservation> reservation = reservations.findById(card.getReservationId());
        String owner = reservation.map(Reservation::getClientId).flatMap(clients::findById)
                .map(Client::getName).orElse("");
        Integer roomNumber = reservation.flatMap(value -> rooms.findAll().stream()
                .filter(room -> Objects.equals(room.getId(), value.getRoomId()))
                .findFirst()).map(Room::getNumber).orElse(null);
        return new CardSummary(card.getNumber(), card.getAccessCode(), card.getType(), card.getReservationId(),
                owner, roomNumber, card.getState());
    }

    @Override
    public MagneticCard save(MagneticCard card) {
        MagneticCard saved = new MagneticCard(nextId++, card.getNumber(), card.getType(),
                card.getReservationId(), card.getUserId(), card.isActive(), card.getBlockedAt(),
                card.getAccessCodeHash(), card.getAccessCode());
        cards.put(saved.getNumber(), saved);
        return saved;
    }

    @Override
    public boolean update(MagneticCard card) {
        if (!cards.containsKey(card.getNumber())) {
            return false;
        }
        cards.put(card.getNumber(), card);
        return true;
    }

    /**
     * Returns how many cards are stored.
     *
     * @return the number of cards
     */
    public int count() {
        return cards.size();
    }
}
