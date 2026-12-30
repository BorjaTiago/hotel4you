package pt.isep.hotel4you.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import pt.isep.hotel4you.data.DuplicateRoomException;
import pt.isep.hotel4you.data.ItemRepository;
import pt.isep.hotel4you.data.NotEnoughStockException;
import pt.isep.hotel4you.data.RoomLimitExceededException;
import pt.isep.hotel4you.data.RoomRepository;
import pt.isep.hotel4you.data.RoomTypeRepository;
import pt.isep.hotel4you.data.ReservationRepository;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.Permission;
import pt.isep.hotel4you.domain.Reservation;
import pt.isep.hotel4you.domain.Room;
import pt.isep.hotel4you.domain.RoomItem;
import pt.isep.hotel4you.domain.RoomSummary;
import pt.isep.hotel4you.domain.RoomSearchResult;
import pt.isep.hotel4you.domain.RoomType;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.User;

/** Applies room registration and base price rules. */
public class RoomService {

    private static final int ROOMS_PER_FLOOR = 10;
    private static final Map<Integer, Integer> ROOM_FLOOR_LIMITS =
            Map.of(2, ROOMS_PER_FLOOR, 3, ROOMS_PER_FLOOR);

    /** The biggest quantity that fits in TINYINT. */
    private static final int MAX_ITEM_QUANTITY = 255;
    /** One to three ASCII digits, so the number always fits in an int. */
    private static final String QUANTITY_TEXT = "[0-9]{1,3}";
    private static final String INVALID_QUANTITY = "A quantidade é inválida.";
    private static final String MISSING_ROOM = "O quarto não existe.";
    private static final String MISSING_ITEM = "O item não existe no catálogo.";
    private static final String NOT_ENOUGH_STOCK = "A quantidade é maior que o stock do item.";

    /** Fixed labels and provisional Q-01 targets for the room summary. */
    private static final List<RoomTypeTarget> ROOM_TYPE_TARGETS = List.of(
            new RoomTypeTarget("individual", "Individuais", 7),
            new RoomTypeTarget("duplo", "Duplos", 10),
            new RoomTypeTarget("familiar", "Familiares", 3));

    /**
     * Fixed summary data. A target is not a registration limit.
     *
     * @param name the catalogue name
     * @param label the Portuguese summary label
     * @param total the provisional total for the hotel
     */
    public record RoomTypeTarget(String name, String label, int total) { }

    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final ReservationRepository reservationRepository;
    private final ItemRepository itemRepository;

    /**
     * Creates the service.
     *
     * @param roomRepository the room store
     * @param roomTypeRepository the room type store
     * @param reservationRepository the booking period reader
     * @param itemRepository the stock item catalogue
     */
    public RoomService(RoomRepository roomRepository, RoomTypeRepository roomTypeRepository,
            ReservationRepository reservationRepository, ItemRepository itemRepository) {
        this.roomRepository = roomRepository;
        this.roomTypeRepository = roomTypeRepository;
        this.reservationRepository = reservationRepository;
        this.itemRepository = itemRepository;
    }

    /**
     * Checks a persisted room against the shared booking overlap rule.
     * Internal business callers must check the actor at their entry point.
     * @param room the persisted room
     * @param start the arrival
     * @param end the departure
     * @return true if no open booking (reserved or checked in) overlaps
     * @throws IllegalArgumentException if the room or period is invalid
     * @throws IllegalStateException if reservation data cannot be read
     */
    public boolean isAvailable(Room room, LocalDate start, LocalDate end) {
        Reservation.validatePeriod(start, end);
        if (room == null || room.getId() == null) {
            throw new IllegalArgumentException("Escolha um quarto registado.");
        }
        return reservationRepository.findByRoom(room.getId()).stream()
                .noneMatch(reservation -> reservation.overlaps(start, end));
    }

    /**
     * Searches free rooms of one catalogue type for one or more nights.
     * The result is a current observation, not a held or guaranteed booking.
     * @param start the arrival
     * @param end the departure
     * @param type the selected catalogue type
     * @param actor the signed-in receptionist or manager
     * @return matching free rooms, or an empty list when none is free
     * @throws AccessDeniedException if the actor cannot search
     * @throws IllegalArgumentException if the period or type is invalid
     * @throws IllegalStateException if data cannot be read
     */
    public List<Room> searchRooms(LocalDate start, LocalDate end, RoomType type, User actor) {
        if (!Permission.SEARCH_ROOMS.allows(actor)) {
            throw new AccessDeniedException("Não tem permissão para procurar quartos livres.");
        }
        Reservation.validatePeriod(start, end);
        if (!isCatalogueType(type)) {
            throw new IllegalArgumentException("Escolha um tipo de quarto válido.");
        }
        List<Room> rooms = roomRepository.findAll().stream()
                .filter(room -> room.getRoomTypeName().equalsIgnoreCase(type.getName()))
                .toList();
        List<Long> roomIds = rooms.stream().map(Room::getId).toList();
        Set<Long> busyRoomIds = reservationRepository.findByRooms(roomIds).stream()
                .filter(reservation -> reservation.overlaps(start, end))
                .map(Reservation::getRoomId)
                .collect(Collectors.toSet());
        return rooms.stream().filter(room -> !busyRoomIds.contains(room.getId())).toList();
    }

    /**
     * Supplies the same search with the AC-5 message for a screen.
     * @param start the arrival
     * @param end the departure
     * @param type the selected catalogue type
     * @param actor the signed-in receptionist or manager
     * @return immutable rooms and the no-room message, if needed
     * @throws AccessDeniedException if the actor cannot search
     * @throws IllegalArgumentException if the period or type is invalid
     * @throws IllegalStateException if data cannot be read
     */
    public RoomSearchResult searchRoomsWithMessage(LocalDate start, LocalDate end,
            RoomType type, User actor) {
        List<Room> rooms = searchRooms(start, end, type, actor);
        return new RoomSearchResult(rooms,
                rooms.isEmpty() ? "Não há quartos livres para estas datas." : "");
    }

    /**
     * Lists catalogue types for search, including current base prices.
     * This does not grant permission to change prices or manage rooms.
     * @param actor the signed-in receptionist or manager
     * @return the catalogue types
     * @throws AccessDeniedException if the actor cannot search
     * @throws IllegalStateException if data cannot be read
     */
    public List<RoomType> listSearchRoomTypes(User actor) {
        if (!Permission.SEARCH_ROOMS.allows(actor)) {
            throw new AccessDeniedException("Não tem permissão para procurar quartos livres.");
        }
        return roomTypeRepository.findAll();
    }

    /**
     * Returns the room floors and limits from the statement for the screen.
     *
     * @return an immutable map from floor number to maximum room count
     */
    public Map<Integer, Integer> roomFloorLimits() {
        return ROOM_FLOOR_LIMITS;
    }

    /**
     * Returns the labels and provisional type totals for the room summary.
     *
     * @return immutable summary data, not enforced type limits
     */
    public List<RoomTypeTarget> roomTypeTargets() {
        return ROOM_TYPE_TARGETS;
    }

    /**
     * Saves a room. Only a manager may register a room.
     * The repository checks the floor, room type, floor limit and room number inside its save
     * transaction.
     *
     * @param room the room to save
     * @param actor the logged-in user
     * @return the saved room
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the floor or room type is invalid
     * @throws DuplicateRoomException if the room number is already in use
     * @throws RoomLimitExceededException if the floor already has 10 rooms
     * @throws IllegalStateException if the database is not available
     */
    public Room saveRoom(Room room, User actor) {
        if (!Permission.MANAGE_ROOMS.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode registar quartos.");
        }
        if (room == null) {
            throw new IllegalArgumentException("Indique os dados do quarto.");
        }
        Integer floorLimit = ROOM_FLOOR_LIMITS.get(room.getFloorNumber());
        if (floorLimit == null) {
            throw new IllegalArgumentException("Só os pisos 2 e 3 têm quartos.");
        }
        return roomRepository.save(room, floorLimit);
    }

    /**
     * Edits a room. Only a manager may edit rooms.
     * The repository checks the floor, room type, floor limit and room number inside its update
     * transaction.
     *
     * @param room the room to edit, with its identifier
     * @param actor the logged-in user
     * @return the saved room
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the room, floor or room type is invalid
     * @throws DuplicateRoomException if the room number is already in use
     * @throws RoomLimitExceededException if the floor already has 10 rooms
     * @throws IllegalStateException if the database is not available
     */
    public Room editRoom(Room room, User actor) {
        if (!Permission.MANAGE_ROOMS.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode editar quartos.");
        }
        if (room == null || room.getId() == null) {
            throw new IllegalArgumentException("Escolha um quarto na tabela.");
        }
        Integer floorLimit = ROOM_FLOOR_LIMITS.get(room.getFloorNumber());
        if (floorLimit == null) {
            throw new IllegalArgumentException("Só os pisos 2 e 3 têm quartos.");
        }
        return roomRepository.update(room, floorLimit);
    }

    /**
     * Removes a room. Only a manager may remove rooms.
     *
     * @param id the room id
     * @param actor the logged-in user
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the room does not exist
     * @throws RoomInUseException if other data still uses the room
     * @throws IllegalStateException if the database is not available
     */
    public void removeRoom(long id, User actor) {
        if (!Permission.MANAGE_ROOMS.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode remover quartos.");
        }
        if (!roomRepository.delete(id)) {
            throw new RoomInUseException();
        }
    }

    /**
     * Lists saved rooms.
     *
     * @param actor the logged-in user
     * @return all saved rooms
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<Room> listRooms(User actor) {
        if (!Permission.MANAGE_ROOMS.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode consultar os quartos.");
        }
        return roomRepository.findAll();
    }

    /**
     * Lists the rooms with type, floor and base price. Receptionists and managers may see the list.
     *
     * @param roomTypeName the room type to show, or null or blank to show all rooms
     * @param actor the logged-in user
     * @return the rooms ordered by number, or an empty list if no room matches
     * @throws AccessDeniedException if the actor is not logged in or may not see the list
     */
    public List<RoomSummary> listRoomSummaries(String roomTypeName, User actor) {
        if (!Permission.LIST_ROOMS.allows(actor)) {
            throw new AccessDeniedException("Não tem permissão para ver a lista de quartos.");
        }
        List<RoomSummary> rooms = roomRepository.findSummaries();
        if (roomTypeName == null || roomTypeName.isBlank()) {
            return rooms;
        }
        String wantedType = roomTypeName.trim().toLowerCase(Locale.ROOT);
        return rooms.stream()
                .filter(room -> room.roomTypeName().toLowerCase(Locale.ROOT).equals(wantedType))
                .toList();
    }

    /**
     * Lists the room types from the catalogue.
     *
     * @param actor the logged-in user
     * @return all room type names
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<String> listRoomTypes(User actor) {
        if (!Permission.MANAGE_ROOMS.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode consultar os tipos de quarto.");
        }
        return roomTypeRepository.findAll().stream().map(RoomType::getName).toList();
    }

    /**
     * Lists the room types with their base price.
     *
     * @param actor the logged-in user who asks
     * @return the room types ordered by id
     * @throws AccessDeniedException if the actor may not see the prices
     * @throws IllegalStateException if the database is not available
     */
    public List<RoomType> listBasePrices(User actor) {
        if (!Permission.MANAGE_PRICES.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode consultar os preços.");
        }
        return roomTypeRepository.findAll();
    }

    /**
     * Converts the text of the screen to a price. It accepts a comma or a point as decimal mark.
     *
     * @param text the text typed by the user
     * @return the price
     * @throws IllegalArgumentException if the trimmed text is longer than 12 characters or is not a number
     */
    public BigDecimal parsePrice(String text) {
        return PriceRules.parse(text);
    }

    /**
     * Sets the base price per night of a room type.
     *
     * @param type the room type
     * @param price the new price, from 0.00 to 999999.99 with at most two decimals
     * @param actor the logged-in user who asks
     * @throws AccessDeniedException if the actor may not set the prices
     * @throws IllegalArgumentException if the type or the price is not valid, or the type does not exist
     * @throws IllegalStateException if the database is not available
     */
    public void setBasePrice(RoomType type, BigDecimal price, User actor) {
        if (!Permission.MANAGE_PRICES.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode definir os preços.");
        }
        if (type == null || type.getId() == null) {
            throw new IllegalArgumentException("Indique o tipo de quarto.");
        }
        BigDecimal amount = PriceRules.normalize(price);
        if (!roomTypeRepository.updateBasePrice(type.getId(), amount)) {
            throw new IllegalArgumentException("O tipo de quarto indicado não existe.");
        }
    }

    /**
     * Sets the quantity of a catalogue item in a room. It adds the item or changes its quantity.
     * The stock follows the room (H4Y-190, Q-58): more units in the room save a use movement with
     * the difference, fewer units save an entry movement with the difference, and the same
     * quantity saves no movement. The room item and the movement are saved together.
     *
     * @param room the saved room
     * @param item the catalogue item
     * @param quantity the quantity, from 1 to 255
     * @param actor the logged-in user
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the room or the item does not exist, the quantity is
     *         invalid, or the stock of the item is lower than the units to add
     * @throws IllegalStateException if the database is not available
     */
    public void configureItem(Room room, StockItem item, int quantity, User actor) {
        if (!Permission.MANAGE_ROOMS.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode configurar os itens do quarto.");
        }
        if (!roomExists(room)) {
            throw new IllegalArgumentException(MISSING_ROOM);
        }
        if (quantity < 1 || quantity > MAX_ITEM_QUANTITY) {
            throw new IllegalArgumentException(INVALID_QUANTITY);
        }
        if (item == null || item.getId() == null) {
            throw new IllegalArgumentException(MISSING_ITEM);
        }
        StockItem stored = itemRepository.findById(item.getId())
                .orElseThrow(() -> new IllegalArgumentException(MISSING_ITEM));
        int change = quantity - quantityInRoom(room, stored.getId());
        if (change > stored.getStockQuantity()) {
            throw new IllegalArgumentException(NOT_ENOUGH_STOCK);
        }
        StockMovement movement = change == 0 ? null : stockMovement(stored,
                change > 0 ? MovementType.USE : MovementType.ENTRY, Math.abs(change), actor);
        try {
            roomRepository.saveItem(room.getId(), stored.getId(), quantity, movement);
        } catch (NotEnoughStockException e) {
            throw new IllegalArgumentException(NOT_ENOUGH_STOCK, e);
        }
    }

    /**
     * Removes an item from a room. Its units go back to the stock with an entry movement
     * (H4Y-190, Q-58). The removal and the movement are saved together.
     *
     * @param room the saved room
     * @param item the item to remove
     * @param actor the logged-in user
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the room or the item does not exist
     * @throws RoomItemInUseException if other data still uses the item in the room
     * @throws IllegalStateException if the database is not available
     */
    public void removeItem(Room room, StockItem item, User actor) {
        if (!Permission.MANAGE_ROOMS.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode configurar os itens do quarto.");
        }
        if (!roomExists(room)) {
            throw new IllegalArgumentException(MISSING_ROOM);
        }
        if (item == null || item.getId() == null) {
            throw new IllegalArgumentException(MISSING_ITEM);
        }
        StockMovement movement = roomRepository.findItems(room.getId()).stream()
                .filter(roomItem -> item.getId().equals(roomItem.getItem().getId()))
                .findFirst()
                .map(roomItem -> stockMovement(roomItem.getItem(), MovementType.ENTRY,
                        roomItem.getQuantity(), actor))
                .orElse(null);
        if (!roomRepository.deleteItem(room.getId(), item.getId(), movement)) {
            throw new RoomItemInUseException();
        }
    }

    /** Gives the quantity of an item in a room, or 0 when the room does not have it. */
    private int quantityInRoom(Room room, long itemId) {
        return roomRepository.findItems(room.getId()).stream()
                .filter(roomItem -> roomItem.getItem().getId() == itemId)
                .mapToInt(RoomItem::getQuantity)
                .findFirst()
                .orElse(0);
    }

    /** Creates the stock movement of a room item change, with the time of now in whole seconds. */
    private static StockMovement stockMovement(StockItem item, MovementType type, int quantity, User actor) {
        return new StockMovement(item, type, quantity, null,
                LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS), actor);
    }

    /**
     * Lists the items of a room.
     *
     * @param room the saved room
     * @param actor the logged-in user
     * @return the items of the room with their quantities
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the room does not exist
     * @throws IllegalStateException if the database is not available
     */
    public List<RoomItem> listRoomItems(Room room, User actor) {
        if (!Permission.MANAGE_ROOMS.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode consultar os itens do quarto.");
        }
        if (!roomExists(room)) {
            throw new IllegalArgumentException(MISSING_ROOM);
        }
        return roomRepository.findItems(room.getId());
    }

    /**
     * Converts the text of the screen to an item quantity.
     *
     * @param text the text typed by the user
     * @return the quantity
     * @throws IllegalArgumentException if the text is null, blank or not one to three digits
     */
    public int parseQuantity(String text) {
        if (text == null || !text.matches(QUANTITY_TEXT)) {
            throw new IllegalArgumentException(INVALID_QUANTITY);
        }
        return Integer.parseInt(text);
    }

    private boolean roomExists(Room room) {
        if (room == null || room.getId() == null) {
            return false;
        }
        return roomRepository.findById(room.getId()).isPresent();
    }

    /** Tells if the type has an id and the catalogue holds a type with the same id and name. */
    private boolean isCatalogueType(RoomType type) {
        if (type == null || type.getId() == null) {
            return false;
        }
        return roomTypeRepository.findAll().stream()
                .anyMatch(value -> value.getId().equals(type.getId())
                        && value.getName().equals(type.getName()));
    }

}
