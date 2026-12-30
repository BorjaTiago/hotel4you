package pt.isep.hotel4you.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import pt.isep.hotel4you.data.ClientExistsException;
import pt.isep.hotel4you.data.ClientInUseException;
import pt.isep.hotel4you.data.DuplicateRoomException;
import pt.isep.hotel4you.data.RoomLimitExceededException;
import pt.isep.hotel4you.data.RoomNotAvailableException;
import pt.isep.hotel4you.domain.CardAccessRecord;
import pt.isep.hotel4you.domain.CardPlace;
import pt.isep.hotel4you.domain.CardEntry;
import pt.isep.hotel4you.domain.CardSummary;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.ReservationSummary;
import pt.isep.hotel4you.domain.ClientReservation;
import pt.isep.hotel4you.domain.ClientSearchField;
import pt.isep.hotel4you.domain.ExitReason;
import pt.isep.hotel4you.domain.ExtraService;
import pt.isep.hotel4you.domain.ExtraType;
import pt.isep.hotel4you.domain.Feedback;
import pt.isep.hotel4you.domain.FeedbackType;
import pt.isep.hotel4you.domain.Floor;
import pt.isep.hotel4you.domain.IssuedCard;
import pt.isep.hotel4you.domain.Location;
import pt.isep.hotel4you.domain.MagneticCard;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.Permission;
import pt.isep.hotel4you.domain.Reservation;
import pt.isep.hotel4you.domain.ReservationQuote;
import pt.isep.hotel4you.domain.ReservationExtra;
import pt.isep.hotel4you.domain.ReservationPrice;
import pt.isep.hotel4you.domain.Role;
import pt.isep.hotel4you.domain.Room;
import pt.isep.hotel4you.domain.RoomItem;
import pt.isep.hotel4you.domain.RoomSummary;
import pt.isep.hotel4you.domain.RoomSearchResult;
import pt.isep.hotel4you.domain.RoomType;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.RoomServiceRequest;
import pt.isep.hotel4you.domain.RoomServiceType;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.User;

/** Single entry point for the GUI. */
public class HotelFacade {

    private final AuthService authService;
    private final StaffService staffService;
    private final LocationService locationService;
    private final RoomService roomService;
    private final StockService stockService;
    private final ClientService clientService;
    private final ReservationService reservationService;
    private final ExtraPriceService extraPriceService;
    private final CardAccessService cardAccessService;
    private final CardQueryService cardQueryService;
    private final RoomServiceRequestService roomServiceRequestService;
    private final FeedbackService feedbackService;
    private final ReservationExtrasService reservationExtrasService;
    private final ReservationServicesService reservationServicesService;
    private final ReservationPriceService reservationPriceService;

    /**
     * Creates the facade.
     *
     * @param authService the login service
     * @param staffService the staff service
     * @param locationService the floor and zone service
     * @param roomService the room registration service
     * @param stockService the stock item service
     * @param clientService the client registration service
     * @param reservationService the reservation service
     * @param extraPriceService the extra price service
     * @param cardAccessService the card service
     * @param cardQueryService the card query service
     * @param roomServiceRequestService the room service request service
     * @param feedbackService the suggestion and complaint service
     * @param reservationExtrasService the service for room extras on reservations
     * @param reservationServicesService the service for paid services on reservations
     * @param reservationPriceService the price calculation for saved reservations
     */
    public HotelFacade(AuthService authService, StaffService staffService,
            LocationService locationService, RoomService roomService, StockService stockService,
            ClientService clientService, ReservationService reservationService,
            ExtraPriceService extraPriceService, CardAccessService cardAccessService,
            CardQueryService cardQueryService, RoomServiceRequestService roomServiceRequestService,
            FeedbackService feedbackService, ReservationExtrasService reservationExtrasService,
            ReservationServicesService reservationServicesService, ReservationPriceService reservationPriceService) {
        this.authService = authService;
        this.staffService = staffService;
        this.locationService = locationService;
        this.roomService = roomService;
        this.stockService = stockService;
        this.clientService = clientService;
        this.reservationService = reservationService;
        this.extraPriceService = extraPriceService;
        this.cardAccessService = cardAccessService;
        this.cardQueryService = cardQueryService;
        this.roomServiceRequestService = roomServiceRequestService;
        this.feedbackService = feedbackService;
        this.reservationExtrasService = reservationExtrasService;
        this.reservationServicesService = reservationServicesService;
        this.reservationPriceService = reservationPriceService;
    }

    /**
     * Lists all master cards, blocked or not, for the screen of the master cards (H4Y-153).
     *
     * @param actor the logged-in user
     * @return the master cards, the oldest first
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<MagneticCard> listMasterCards(User actor) {
        return cardAccessService.listMasterCards(actor);
    }

    /**
     * Blocks a lost master card at once (H4Y-153).
     *
     * @param number the number of the master card
     * @param actor the logged-in user
     * @return the blocked card
     * @throws AccessDeniedException if the actor is not a manager
     * @throws CardNotFoundException if no master card has this number
     * @throws CardBlockedException if the card is already blocked
     * @throws IllegalStateException if the database is not available
     */
    public MagneticCard blockMasterCard(String number, User actor) {
        return cardAccessService.blockMasterCard(number, actor);
    }

    /**
     * Issues a new master card after the block of the lost one (H4Y-154). The new card has a new
     * number. The old card and its entries stay.
     *
     * @param oldNumber the number of the blocked master card
     * @param actor the logged-in user
     * @return the new card and its access code; show the code only once
     * @throws AccessDeniedException if the actor is not a manager
     * @throws CardNotFoundException if no card has this number
     * @throws IllegalArgumentException if the card is not a master card
     * @throws MasterCardActiveException if the old card is not blocked
     * @throws IllegalStateException if the database is not available
     */
    public IssuedCard replaceMasterCard(String oldNumber, User actor) {
        return cardAccessService.replaceMasterCard(oldNumber, actor);
    }

    /**
     * Logs in with a card: the card number and the access code (H4Y-109 AC-4, Q-13).
     *
     * @param number the card number
     * @param code the access code, not case sensitive
     * @return the card
     * @throws IllegalArgumentException if the number or the code is blank
     * @throws LoginFailedException if the card does not exist or the code is wrong
     * @throws CardBlockedException if the card is blocked
     * @throws CardInactiveException if the card is not active
     * @throws IllegalStateException if the database is not available
     */
    public MagneticCard loginWithCard(String number, String code) {
        return cardAccessService.login(number, code);
    }

    /**
     * Lists the places of the screen "O meu cartão", each with its allowed flag (H4Y-109 AC-6).
     *
     * @param card the card of the logged-in person
     * @return the rooms first, then the zones
     * @throws IllegalArgumentException if the card is null
     * @throws IllegalStateException if the database is not available
     */
    public List<CardPlace> listCardPlaces(MagneticCard card) {
        return cardAccessService.listPlaces(card);
    }

    /**
     * Passes the card at a place and logs the entry (H4Y-109 AC-7).
     *
     * @param card the card of the logged-in person
     * @param place the clicked place
     * @return the saved entry
     * @throws IllegalArgumentException if the card or the place is null
     * @throws EntryRefusedException if the card may not enter the place, with the reason; nothing is saved
     * @throws IllegalStateException if the database is not available
     */
    public CardAccessRecord enterPlace(MagneticCard card, CardPlace place) {
        return cardAccessService.enter(card, place);
    }

    /**
     * Lists all cards, client and master, with the reservation, the owner, the room and the state
     * (H4Y-202).
     *
     * @param actor the logged-in user
     * @return one line per card, the oldest first, or an empty list
     * @throws AccessDeniedException if the user is not a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<CardSummary> listAllCards(User actor) {
        return cardQueryService.listAllCards(actor);
    }

    /**
     * Lists the places a card entered, with the time of each entry (RF-20, H4Y-155). Blocked cards
     * can still be queried.
     *
     * @param number the card number
     * @param actor the logged-in user
     * @return the entries, the oldest first, or an empty list
     * @throws AccessDeniedException if the actor is not a manager
     * @throws CardNotFoundException if no card has this number
     * @throws IllegalStateException if the database is not available
     */
    public List<CardEntry> getPlacesByCard(String number, User actor) {
        return cardQueryService.getPlacesByCard(number, actor);
    }

    /**
     * Lists the places the card of the logged-in client entered, with the time of each entry
     * (H4Y-201 AC-2).
     *
     * @param card the card of the logged-in client
     * @return the entries, the oldest first, or an empty list
     * @throws IllegalArgumentException if the card is null
     * @throws IllegalStateException if the database is not available
     */
    public List<CardEntry> listCardEntries(MagneticCard card) {
        return cardQueryService.listCardEntries(card);
    }

    /**
     * Lists the cards that entered a room, with the time of each entry (RF-21, H4Y-156). Master card
     * entries are included.
     *
     * @param roomNumber the room number
     * @param actor the logged-in user
     * @return the entries, the oldest first, or an empty list
     * @throws AccessDeniedException if the actor is not a manager
     * @throws RoomNotFoundException if no room has this number
     * @throws IllegalStateException if the database is not available
     */
    public List<CardEntry> getPassesByRoom(String roomNumber, User actor) {
        return cardQueryService.getPassesByRoom(roomNumber, actor);
    }

    /**
     * Registers a catalogue service request for a room with check-in.
     *
     * @param roomNumber the room number as typed, for example "202"
     * @param type the service type
     * @param actor the logged-in user
     * @return the saved request with the date and time
     * @throws AccessDeniedException if the actor may not register room service requests
     * @throws IllegalArgumentException if the room number is missing or invalid, or the type is
     *         missing
     * @throws RoomNotOccupiedException if the room has no reservation with check-in
     * @throws IllegalStateException if the database is not available
     */
    public RoomServiceRequest registerRoomService(String roomNumber, RoomServiceType type, User actor) {
        return roomServiceRequestService.register(roomNumber, type, actor);
    }

    /**
     * Lists the services available in the request form.
     * @param actor the logged-in user
     * @return the available room services
     */
    public List<RoomServiceType> listRoomServiceTypes(User actor) {
        return roomServiceRequestService.listServiceTypes(actor);
    }

    /**
     * Registers a suggestion or a complaint of a client for the manager.
     *
     * @param client the saved client, or null if no client is known
     * @param reservation a reservation of the client that a complaint is about, or null (H4Y-192)
     * @param type the feedback type
     * @param description the text of the client
     * @param actor the logged-in user
     * @return the saved feedback with the date and time
     * @throws AccessDeniedException if the actor may not register feedback
     * @throws IllegalArgumentException if the type is missing, a reservation is given for a
     *         suggestion or without a client, the text is empty or too long, the client no longer
     *         exists, or the reservation is not of the client
     * @throws IllegalStateException if the database is not available
     */
    public Feedback saveFeedback(Client client, ClientReservation reservation, FeedbackType type,
            String description, User actor) {
        return feedbackService.save(client, reservation, type, description, actor);
    }

    /**
     * Registers a suggestion or a complaint of the client who logged in with a card, linked to the
     * reservation of the card (H4Y-216).
     *
     * @param card the card of the logged-in client
     * @param type the feedback type
     * @param description the text of the client
     * @throws AccessDeniedException if no card is given or the card has no reservation
     * @throws IllegalArgumentException if the type is missing, or the text is empty or too long
     * @throws CardInactiveException if the card is not active now
     * @throws IllegalStateException if the database is not available
     */
    public void saveCardFeedback(MagneticCard card, FeedbackType type, String description) {
        feedbackService.saveByCard(card, type, description);
    }

    /**
     * Lists the suggestions or the complaints for the manager, the newest first (H4Y-193).
     *
     * @param type the feedback type of the page
     * @param actor the logged-in user
     * @return the saved feedback of the type, or an empty list
     * @throws AccessDeniedException if the actor may not view feedback
     * @throws IllegalStateException if the database is not available
     */
    public List<Feedback> listFeedback(FeedbackType type, User actor) {
        return feedbackService.list(type, actor);
    }

    /**
     * Lists the suggestions and the complaints of the reservation of a card, for the client who
     * logged in with the card, the newest first (H4Y-201).
     *
     * @param card the card of the logged-in client
     * @return the feedback of the reservation, or an empty list
     * @throws AccessDeniedException if no card is given or the card has no reservation
     * @throws IllegalStateException if the database is not available
     */
    public List<Feedback> listCardFeedback(MagneticCard card) {
        return feedbackService.listByCard(card);
    }

    /**
     * Lists the prices for reservation extras and room service requests.
     * @param actor the logged-in user
     * @return the extra catalogue ordered by identifier
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<ExtraService> listExtraPrices(User actor) {
        return extraPriceService.listPrices(actor);
    }

    /**
     * Creates a service that staff can request for a room during a stay.
     * @param name the service name
     * @param price the price per request
     * @param actor the logged-in user
     */
    public void createRoomService(String name, BigDecimal price, User actor) {
        extraPriceService.createRoomService(name, price, actor);
    }

    /**
     * Lists catalogue options the user may add to a reservation.
     * @param type the catalogue group
     * @param actor the logged-in user
     * @return the options for the selected group
     */
    public List<ExtraService> listReservationExtraOptions(ExtraType type, User actor) {
        return switch (type) {
            case ROOM_EXTRA -> reservationExtrasService.listCatalogue(actor);
            case PAID_SERVICE -> reservationServicesService.listCatalogue(actor);
            case ROOM_SERVICE -> throw invalidReservationExtraType();
        };
    }

    /**
     * Reads the extras already included with their saved prices.
     * @param type the catalogue group
     * @param reservationId the reservation identifier
     * @param actor the logged-in user
     * @return the included extras
     */
    public List<ReservationExtra> listReservationExtras(long reservationId, ExtraType type, User actor) {
        return switch (type) {
            case ROOM_EXTRA -> reservationExtrasService.listExtras(reservationId, actor);
            case PAID_SERVICE -> reservationServicesService.listServices(reservationId, actor);
            case ROOM_SERVICE -> throw invalidReservationExtraType();
        };
    }

    /**
     * Adds an extra to the reservation.
     * @param type the catalogue group
     * @param reservationId the reservation identifier
     * @param extraPriceId the catalogue identifier
     * @param actor the logged-in user
     */
    public void addReservationExtra(long reservationId, long extraPriceId, ExtraType type, User actor) {
        switch (type) {
            case ROOM_EXTRA -> reservationExtrasService.addExtra(reservationId, extraPriceId, actor);
            case PAID_SERVICE -> reservationServicesService.addService(reservationId, extraPriceId, actor);
            case ROOM_SERVICE -> throw invalidReservationExtraType();
        }
    }

    /**
     * Removes the selected extra charge from the reservation.
     * @param type the catalogue group
     * @param reservationId the reservation identifier
     * @param extraPriceId the catalogue identifier
     * @param chargedOnce true for a one-time charge, false for a nightly charge
     * @param actor the logged-in user
     */
    public void removeReservationExtra(long reservationId, long extraPriceId, ExtraType type, boolean chargedOnce,
            User actor) {
        switch (type) {
            case ROOM_EXTRA -> reservationExtrasService.removeExtra(reservationId, extraPriceId, chargedOnce, actor);
            case PAID_SERVICE -> reservationServicesService.removeService(reservationId, extraPriceId, chargedOnce, actor);
            case ROOM_SERVICE -> throw invalidReservationExtraType();
        }
    }

    private static IllegalArgumentException invalidReservationExtraType() {
        return new IllegalArgumentException("Escolha uma categoria de extras da reserva.");
    }

    /**
     * Gets the total price and its parts for a saved reservation.
     * @param reservationId the reservation identifier
     * @param actor the logged-in user
     * @return the price summary
     */
    public ReservationPrice quoteReservationPrice(long reservationId, User actor) {
        return reservationPriceService.quote(reservationId, actor);
    }

    /**
     * Sets the catalogue price per night or per room service request.
     * @param extra the selected catalogue entry
     * @param price the new catalogue price
     * @param actor the logged-in user
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the extra or the price is invalid
     * @throws IllegalStateException if the database is not available
     */
    public void setExtraPrice(ExtraService extra, BigDecimal price, User actor) {
        extraPriceService.setPrice(extra, price, actor);
    }

    /**
     * Creates a reservation of a free room for a client.
     *
     * @param client the saved client
     * @param room the room to reserve
     * @param start the first night
     * @param end the departure date
     * @param locationIds the ids of the zones the reservation includes (RF-18); empty if none
     * @param actor the logged-in user who creates the reservation
     * @return the saved reservation with the state RESERVED
     * @throws AccessDeniedException if the actor may not manage reservations
     * @throws IllegalArgumentException if data is missing (the message names all missing fields),
     *         the departure is not after the arrival, or the arrival is before today
     * @throws RoomNotAvailableException if the room has a reservation in the nights
     * @throws IllegalStateException if the database is not available
     */
    public Reservation createReservation(Client client, Room room, LocalDate start, LocalDate end,
            List<Long> locationIds, User actor) {
        return reservationService.create(client, room, start, end, locationIds, actor);
    }

    /**
     * Gives the base price per night of the room type and the number of nights.
     *
     * @param room the chosen room
     * @param start the first night
     * @param end the departure date
     * @param actor the logged-in user who asks
     * @return the price summary; the price is null if the type has no base price yet
     * @throws AccessDeniedException if the actor may not manage reservations
     * @throws IllegalArgumentException if data is missing or the departure is not after the arrival
     * @throws IllegalStateException if the database is not available
     */
    public ReservationQuote quoteReservation(Room room, LocalDate start, LocalDate end, User actor) {
        return reservationService.quote(room, start, end, actor);
    }

    /**
     * Lists the reservations of a client, with the cancelled ones.
     *
     * @param client the saved client
     * @param actor the logged-in user who asks
     * @return the reservations, newest arrival first
     * @throws AccessDeniedException if the actor may not manage reservations
     * @throws IllegalArgumentException if the client is missing
     * @throws IllegalStateException if the database is not available
     */
    public List<ClientReservation> listClientReservations(Client client, User actor) {
        return reservationService.listClientReservations(client, actor);
    }

    /**
     * Does the check-in of a reservation and issues its card (RF-13, RF-16). The card is checked
     * first: if the reservation already has a card, nothing is saved.
     * The two steps are not in one transaction. If the database fails after the check-in, the
     * reservation is CHECKED_IN without a card. The receptionist then issues the card again.
     *
     * @param reservationId the reservation identifier
     * @param actor the logged-in user who does the check-in
     * @return the new card and its access code, to show once
     * @throws CardAlreadyIssuedException if the reservation already has a card
     * @throws AccessDeniedException if the actor may not manage reservations
     * @throws ReservationNotFoundException if the reservation does not exist
     * @throws IllegalStateException if the state does not allow the check-in or the database fails
     */
    public IssuedCard checkIn(long reservationId, User actor) {
        if (cardAccessService.findCardByReservation(reservationId).isPresent()) {
            throw new CardAlreadyIssuedException();
        }
        Reservation reservation = reservationService.checkIn(reservationId, actor);
        return cardAccessService.issueCard(reservation, actor);
    }

    /**
     * Does the check-out of a reservation and deactivates its card, if it has one.
     * A refused check-out does not change the card. The card entries stay saved.
     * The two steps are not in one transaction. If the database fails after the check-out, the
     * reservation is CHECKED_OUT and its card stays active until it is deactivated by hand.
     *
     * @param reservationId the reservation identifier
     * @param actor the logged-in user who does the check-out
     * @throws AccessDeniedException if the actor may not manage reservations
     * @throws ReservationNotFoundException if the reservation does not exist
     * @throws IllegalStateException if the state does not allow the check-out or the database fails
     */
    public void checkOut(long reservationId, User actor) {
        reservationService.checkOut(reservationId, actor);
        cardAccessService.findCardByReservation(reservationId).ifPresent(
                card -> cardAccessService.deactivateCard(card.getNumber(), actor));
    }

    /**
     * Cancels a reservation and keeps it in the history.
     *
     * @param reservationId the reservation identifier
     * @param actor the logged-in user who cancels the reservation
     * @throws AccessDeniedException if the actor may not manage reservations
     * @throws ReservationNotFoundException if the reservation does not exist
     * @throws IllegalStateException if the reservation is already cancelled, has a check-in or a
     *         check-out, changed state at the same moment, or the database is not available
     */
    public void cancelReservation(long reservationId, User actor) {
        reservationService.cancel(reservationId, actor);
    }

    /**
     * Deletes a RESERVED reservation for good before the check-in.
     *
     * @param reservationId the reservation identifier
     * @param actor the logged-in user who deletes the reservation
     * @throws AccessDeniedException if the actor is not a manager
     * @throws ReservationNotFoundException if the reservation does not exist
     * @throws IllegalStateException if the reservation is not RESERVED (cancelled, checked in or
     *         checked out), changed state at the same moment, or the database is not available
     */
    public void deleteReservation(long reservationId, User actor) {
        reservationService.delete(reservationId, actor);
    }

    /**
     * Lists the active reservations of the hotel: the states RESERVED and CHECKED_IN.
     *
     * @param actor the logged-in user who asks
     * @return the reservations with the room number, first arrival first
     * @throws AccessDeniedException if the actor may not manage reservations
     * @throws IllegalStateException if the database is not available
     */
    public List<ReservationSummary> listActiveReservations(User actor) {
        return reservationService.listActive(actor);
    }

    /**
     * Registers a new client.
     *
     * @param client the new client data
     * @param actor the logged-in user who asks
     * @return the saved client with its id
     * @throws AccessDeniedException if the actor is not a receptionist or a manager
     * @throws IllegalArgumentException if a field is missing or not valid; the message names the field
     * @throws ClientExistsException if a client with this document type and number already exists
     * @throws IllegalStateException if the database is not available
     */
    public Client registerClient(Client client, User actor) {
        return clientService.register(client, actor);
    }

    /**
     * Lists all clients.
     *
     * @param actor the logged-in user who asks
     * @return the clients ordered by name
     * @throws AccessDeniedException if the actor is not a receptionist or a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<Client> listClients(User actor) {
        return clientService.listClients(actor);
    }

    /**
     * Finds the clients whose chosen field contains the text.
     *
     * @param field the client data to search in
     * @param text the text to find; a blank text lists all clients
     * @param actor the logged-in user who asks
     * @return the matching clients ordered by name
     * @throws AccessDeniedException if the actor is not a receptionist or a manager
     * @throws IllegalArgumentException if the field is missing
     * @throws IllegalStateException if the database is not available
     */
    public List<Client> searchClients(ClientSearchField field, String text, User actor) {
        return clientService.searchClients(field, text, actor);
    }

    /**
     * Changes the data of a saved client.
     *
     * @param client the client with its id and the new data
     * @param actor the logged-in user who asks
     * @throws AccessDeniedException if the actor is not a receptionist or a manager
     * @throws ClientNotFoundException if the client does not exist
     * @throws IllegalArgumentException if a field is missing or not valid; the message names the field
     * @throws ClientExistsException if another client has this document type and number
     * @throws IllegalStateException if the database is not available
     */
    public void editClient(Client client, User actor) {
        clientService.editClient(client, actor);
    }

    /**
     * Removes a client.
     *
     * @param id the client id
     * @param actor the logged-in user who asks
     * @throws AccessDeniedException if the actor is not a receptionist or a manager
     * @throws ClientNotFoundException if the client does not exist
     * @throws ClientInUseException if the client has reservations
     * @throws IllegalStateException if the database is not available
     */
    public void removeClient(long id, User actor) {
        clientService.removeClient(id, actor);
    }

    /**
     * Logs a user in.
     *
     * @param username the login name
     * @param password the plain password
     * @return the user who logged in
     * @throws IllegalArgumentException if the username or password is blank
     * @throws LoginFailedException if the user is unknown or the password is wrong
     */
    public User login(String username, String password) {
        return authService.login(username, password);
    }

    /**
     * Tells if the user may use a function. The GUI uses it to show or hide a menu button.
     *
     * @param actor the logged-in user, can be null
     * @param permission the function to check
     * @return true if the role of the actor may use the function
     */
    public boolean canUse(User actor, Permission permission) {
        return permission.allows(actor);
    }

    /**
     * Finds free rooms of one catalogue type for the requested nights.
     * @param start the arrival
     * @param end the departure
     * @param type the selected catalogue type
     * @param actor the signed-in user
     * @return the free rooms, or an empty list
     * @throws AccessDeniedException if the actor cannot search
     * @throws IllegalArgumentException if the dates or type are invalid
     * @throws IllegalStateException if the database cannot be read
     */
    public List<Room> searchRooms(LocalDate start, LocalDate end, RoomType type, User actor) {
        return roomService.searchRooms(start, end, type, actor);
    }

    /**
     * Supplies the free rooms and the service's no-room message to a screen.
     * @param start the arrival
     * @param end the departure
     * @param type the selected catalogue type
     * @param actor the signed-in user
     * @return the search result and optional message
     * @throws AccessDeniedException if the actor cannot search
     * @throws IllegalArgumentException if the dates or type are invalid
     * @throws IllegalStateException if the database cannot be read
     */
    public RoomSearchResult searchRoomsWithMessage(LocalDate start, LocalDate end,
            RoomType type, User actor) {
        return roomService.searchRoomsWithMessage(start, end, type, actor);
    }

    /**
     * Lists types and prices for availability search.
     * @param actor the signed-in user
     * @return the catalogue types
     * @throws AccessDeniedException if the actor cannot search
     * @throws IllegalStateException if the database cannot be read
     */
    public List<RoomType> listSearchRoomTypes(User actor) {
        return roomService.listSearchRoomTypes(actor);
    }

    /**
     * Creates a staff account.
     *
     * @param name the full name of the new user
     * @param username the login name of the new user
     * @param password the plain password of the new user
     * @param role the role of the new user
     * @param actor the logged-in user who asks for the account
     */
    public void createStaff(String name, String username, String password, Role role, User actor) {
        staffService.createStaff(name, username, password, role, actor);
    }

    /**
     * Changes the name, login name and role of a staff account. The password stays the same.
     *
     * @param id the identifier of the account
     * @param name the new full name
     * @param username the new login name
     * @param role the new role
     * @param actor the logged-in user who asks for the change
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if a field is blank, too long, or the role has no account
     * @throws StaffNotFoundException if the account does not exist
     * @throws UsernameTakenException if another account uses the username
     * @throws IllegalStateException if the database is not available
     */
    public void editStaff(long id, String name, String username, Role role, User actor) {
        staffService.editStaff(id, name, username, role, actor);
    }

    /**
     * Removes a staff account. A manager cannot remove their own account.
     *
     * @param id the identifier of the account
     * @param actor the logged-in user who asks for the removal
     * @throws AccessDeniedException if the actor is not a manager, or removes their own account
     * @throws StaffNotFoundException if the account does not exist
     * @throws StaffInUseException if another record still uses the account
     * @throws IllegalStateException if the database is not available
     */
    public void removeStaff(long id, User actor) {
        staffService.removeStaff(id, actor);
    }

    /**
     * Lists all staff accounts.
     *
     * @param actor the logged-in user who asks for the list
     * @return the accounts, or an empty list if none exists
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<User> listUsers(User actor) {
        return staffService.listUsers(actor);
    }

    /**
     * Finds one staff account by its login name.
     *
     * @param username the login name of the account
     * @param actor the logged-in user who asks for the account
     * @return the account
     * @throws AccessDeniedException if the actor is not a manager
     * @throws StaffNotFoundException if the username is blank or no account uses it
     * @throws IllegalStateException if the database is not available
     */
    public User findUser(String username, User actor) {
        return staffService.findUser(username, actor);
    }

    /**
     * Lists the zones that need a reservation (RF-18).
     *
     * @param actor the logged-in user who asks
     * @return the zones that need a reservation
     * @throws AccessDeniedException if the actor may not manage reservations
     * @throws IllegalStateException if the database is not available
     */
    public List<Location> listReservableZones(User actor) {
        return locationService.listReservableZones(actor);
    }

    /**
     * Lists all floors with their zones.
     *
     * @param actor the logged-in user who asks
     * @return the floors ordered by number
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<Floor> listFloors(User actor) {
        return locationService.listFloors(actor);
    }

    /**
     * Finds one floor with its zones.
     *
     * @param number the floor number
     * @param actor the logged-in user who asks
     * @return the floor
     * @throws AccessDeniedException if the actor is not a manager
     * @throws FloorNotFoundException if the floor does not exist
     * @throws IllegalStateException if the database is not available
     */
    public Floor findFloor(int number, User actor) {
        return locationService.findFloor(number, actor);
    }

    /**
     * Creates a zone on a floor.
     *
     * @param floorNumber the floor number
     * @param name the zone name
     * @param guestCardAccess true if the guest card opens the zone
     * @param requiresReservation true if the zone needs a reservation
     * @param actor the logged-in user who asks
     * @return the new zone with its id
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the name is blank or too long
     * @throws FloorNotFoundException if the floor does not exist
     * @throws LocationNameTakenException if the floor already has a zone with this name
     * @throws IllegalStateException if the database is not available
     */
    public Location createLocation(int floorNumber, String name, boolean guestCardAccess,
            boolean requiresReservation, User actor) {
        return locationService.createLocation(floorNumber, name, guestCardAccess, requiresReservation, actor);
    }

    /**
     * Changes a zone.
     *
     * @param id the zone id
     * @param floorNumber the new floor number
     * @param name the new zone name
     * @param guestCardAccess true if the guest card opens the zone
     * @param requiresReservation true if the zone needs a reservation
     * @param actor the logged-in user who asks
     * @return the changed zone
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the name is blank or too long
     * @throws FloorNotFoundException if the floor does not exist
     * @throws LocationNotFoundException if the zone does not exist
     * @throws LocationNameTakenException if the floor has another zone with this name
     * @throws IllegalStateException if the database is not available
     */
    public Location editLocation(long id, int floorNumber, String name, boolean guestCardAccess,
            boolean requiresReservation, User actor) {
        return locationService.editLocation(id, floorNumber, name, guestCardAccess, requiresReservation, actor);
    }

    /**
     * Removes a zone.
     *
     * @param id the zone id
     * @param actor the logged-in user who asks
     * @throws AccessDeniedException if the actor is not a manager
     * @throws LocationNotFoundException if the zone does not exist
     * @throws LocationInUseException if other data still uses the zone
     * @throws IllegalStateException if the database is not available
     */
    public void removeLocation(long id, User actor) {
        locationService.removeLocation(id, actor);
    }

    /**
     * Saves a room.
     *
     * @param room the room to save
     * @param actor the logged-in user
     * @return the saved room
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the room data, floor or room type is invalid
     * @throws DuplicateRoomException if the room number is already in use
     * @throws RoomLimitExceededException if the floor already has 10 rooms
     * @throws IllegalStateException if the database is not available
     */
    public Room saveRoom(Room room, User actor) {
        return roomService.saveRoom(room, actor);
    }

    /**
     * Edits a room.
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
        return roomService.editRoom(room, actor);
    }

    /**
     * Removes a room.
     *
     * @param id the room id
     * @param actor the logged-in user
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the room does not exist
     * @throws RoomInUseException if other data still uses the room
     * @throws IllegalStateException if the database is not available
     */
    public void removeRoom(long id, User actor) {
        roomService.removeRoom(id, actor);
    }

    /**
     * Returns the room floors and limits from the statement.
     *
     * @return an immutable map from floor number to maximum room count
     */
    public Map<Integer, Integer> roomFloorLimits() {
        return roomService.roomFloorLimits();
    }

    /**
     * Returns the labels and provisional room type totals for the summary.
     *
     * @return immutable display targets, not registration limits
     */
    public List<RoomService.RoomTypeTarget> roomTypeTargets() {
        return roomService.roomTypeTargets();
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
        return roomService.listRooms(actor);
    }

    /**
     * Lists the rooms with type, floor and base price.
     *
     * @param roomTypeName the room type to show, or null or blank to show all rooms
     * @param actor the logged-in user
     * @return the rooms ordered by number, or an empty list if no room matches
     * @throws AccessDeniedException if the actor is not logged in or may not see the list
     * @throws IllegalStateException if the database is not available
     */
    public List<RoomSummary> listRoomSummaries(String roomTypeName, User actor) {
        return roomService.listRoomSummaries(roomTypeName, actor);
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
        return roomService.listRoomTypes(actor);
    }
    /**
     * Lists the room types with their base price.
     *
     * @param actor the logged-in user who asks
     * @return the room types ordered by id
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<RoomType> listBasePrices(User actor) {
        return roomService.listBasePrices(actor);
    }

    /**
     * Sets the base price per night of a room type.
     *
     * @param type the room type
     * @param price the new price
     * @param actor the logged-in user who asks
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the type or the price is not valid, or the type does not exist
     * @throws IllegalStateException if the database is not available
     */
    public void setBasePrice(RoomType type, BigDecimal price, User actor) {
        roomService.setBasePrice(type, price, actor);
    }

    /**
     * Converts the text of the screen to a price.
     *
     * @param text the text typed by the user
     * @return the price
     * @throws IllegalArgumentException if the text is null, blank or not a number
     */
    public BigDecimal parsePrice(String text) {
        return roomService.parsePrice(text);
    }

    /**
     * Sets the quantity of a catalogue item in a room. The stock goes down or up by the difference.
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
    public void configureRoomItem(Room room, StockItem item, int quantity, User actor) {
        roomService.configureItem(room, item, quantity, actor);
    }

    /**
     * Removes an item from a room. Its units go back to the stock.
     *
     * @param room the saved room
     * @param item the item to remove
     * @param actor the logged-in user
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the room does not exist
     * @throws RoomItemInUseException if other data still uses the item in the room
     * @throws IllegalStateException if the database is not available
     */
    public void removeRoomItem(Room room, StockItem item, User actor) {
        roomService.removeItem(room, item, actor);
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
        return roomService.listRoomItems(room, actor);
    }

    /**
     * Converts the text of the screen to an item quantity.
     *
     * @param text the text typed by the user
     * @return the quantity
     * @throws IllegalArgumentException if the text is null, blank or not one to three digits
     */
    public int parseRoomItemQuantity(String text) {
        return roomService.parseQuantity(text);
    }

    /**
     * Creates a stock item with zero stock.
     *
     * @param name the item name
     * @param unit the unit of measure
     * @param actor the logged-in user who asks
     * @return the new item with its id
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the name or the unit is blank or too long
     * @throws StockItemNameTakenException if another item has this name
     * @throws IllegalStateException if the database is not available
     */
    public StockItem createItem(String name, String unit, User actor) {
        return stockService.createItem(name, unit, actor);
    }

    /**
     * Changes the name and the unit of a stock item.
     *
     * @param item the item with its id and the new name and unit
     * @param actor the logged-in user who asks
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the name or the unit is blank or too long
     * @throws StockItemNotFoundException if the item does not exist
     * @throws StockItemNameTakenException if another item has this name
     * @throws IllegalStateException if the database is not available
     */
    public void editItem(StockItem item, User actor) {
        stockService.editItem(item, actor);
    }

    /**
     * Lists all stock items.
     *
     * @param actor the logged-in user who asks
     * @return the items ordered by name
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<StockItem> listItems(User actor) {
        return stockService.listItems(actor);
    }

    /**
     * Records a stock movement of an item with the date of today. An entry raises the stock.
     * A use or an exit lowers it.
     *
     * @param item the chosen item
     * @param type the kind of movement
     * @param quantity the quantity, from 1 to 32767
     * @param exitReason the reason of an exit, or null for an entry or a use
     * @param user the logged-in user who records the movement
     * @return the saved movement, with the item and its new stock
     * @throws AccessDeniedException if the user is not a manager
     * @throws IllegalArgumentException if no item or type is chosen, the reason does not match
     *         the type, the quantity is out of range, or a use or an exit is larger than the stock
     * @throws StockItemNotFoundException if the item does not exist
     * @throws IllegalStateException if the database is not available
     */
    public StockMovement registerMovement(StockItem item, MovementType type, int quantity,
            ExitReason exitReason, User user) {
        return stockService.registerMovement(item, type, quantity, exitReason, user);
    }

    /**
     * Turns the quantity text of the screen into a whole number.
     *
     * @param text the text of the quantity field
     * @return the number
     * @throws IllegalArgumentException if the text is not a whole number
     */
    public int parseQuantity(String text) {
        return stockService.parseQuantity(text);
    }

    /**
     * Reads and checks a supplier stock file, XML or JSON, and gives its preview (H4Y-127,
     * H4Y-128, UC-15 step 4). Nothing is saved until the user confirms.
     *
     * @param file the path of the chosen file
     * @param user the logged-in user who loads the file
     * @return the preview with one entry movement per item; it has no id
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws IllegalArgumentException if no file is chosen, the file is not XML or JSON, or
     *         the file is not valid
     */
    public StockImport prepareImport(String file, User user) {
        return stockService.prepareImport(file, user);
    }

    /**
     * Saves a reviewed preview: the import, the new items, the entry movements and the new stock
     * together (H4Y-127, H4Y-128, UC-15 steps 5 and 6).
     *
     * @param preview the preview from {@link #prepareImport}
     * @param user the logged-in user who confirms
     * @return the saved import, the report
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws IllegalArgumentException if there is no preview, it is already saved or its data is
     *         not valid; the stock does not change
     * @throws IllegalStateException if the database is not available; nothing is saved
     */
    public StockImport confirmImport(StockImport preview, User user) {
        return stockService.confirmImport(preview, user);
    }

    /**
     * Lists the supplier file imports, the newest first (H4Y-129).
     *
     * @param user the logged-in user who asks
     * @return the imports with their entry movements
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<StockImport> listImports(User user) {
        return stockService.listImports(user);
    }

    /**
     * Lists the supplier file imports of one supplier, the newest first (H4Y-203).
     *
     * @param user the logged-in user who asks
     * @param supplierKey the supplier key, or null for the imports of all suppliers
     * @return the imports of the supplier, or all imports if the key is null
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<StockImport> listImports(User user, String supplierKey) {
        return stockService.listImports(user, supplierKey);
    }

    /**
     * Lists the suppliers that have imports, sorted by name (H4Y-203).
     *
     * @param user the logged-in user who asks
     * @return the suppliers; empty if there is no import
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<ImportSupplier> listImportSuppliers(User user) {
        return stockService.listImportSuppliers(user);
    }

    /**
     * Gives the report of one supplier file import (H4Y-129).
     *
     * @param importId the id of the import
     * @param user the logged-in user who asks
     * @return the import with its entry movements
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws StockImportNotFoundException if no import has this id
     * @throws IllegalStateException if the database is not available
     */
    public StockImport getImport(long importId, User user) {
        return stockService.getImport(importId, user);
    }
}
