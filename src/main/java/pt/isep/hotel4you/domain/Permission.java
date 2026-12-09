package pt.isep.hotel4you.domain;

import java.util.EnumSet;
import java.util.Set;

/** A function of the application and the roles that may use it. */
public enum Permission {
    /** Create and list staff accounts. */
    MANAGE_STAFF(Role.MANAGER),

    /** View the floors and create, edit and remove the zones. */
    MANAGE_FLOORS(Role.MANAGER),

    /** Register and list rooms. */
    MANAGE_ROOMS(Role.MANAGER),

    /** View and set the base price of the room types. */
    MANAGE_PRICES(Role.MANAGER),

    /** View and set the extra prices per night. */
    MANAGE_EXTRA_PRICES(Role.MANAGER),

    /** Create, edit and list the stock items. */
    MANAGE_STOCK(Role.MANAGER),

    /** Import a supplier stock file (XML or JSON) and read the imports (RF-28). */
    IMPORT_STOCK(Role.RECEPTIONIST, Role.MANAGER),

    /** See the room list with type, floor and base price. */
    LIST_ROOMS(Role.RECEPTIONIST, Role.MANAGER),

    /**
     * Register, list, search, edit and remove clients. Clients have no user account (Q-13), so the
     * receptionist or the manager does it (Q-54).
     */
    MANAGE_CLIENTS(Role.RECEPTIONIST, Role.MANAGER),

    /** Search free rooms by type and dates. */
    SEARCH_ROOMS(Role.RECEPTIONIST, Role.MANAGER),

    /** Create reservations and list the reservations of a client. */
    MANAGE_RESERVATIONS(Role.RECEPTIONIST, Role.MANAGER),

    /**
     * Register a food, drink or laundry request for a room with check-in (RF-15, Q-33). The
     * manager may use every function (H4Y-23).
     */
    REGISTER_ROOM_SERVICE(Role.RECEPTIONIST, Role.MANAGER),

    /**
     * Register a suggestion or a complaint of a client (RF-27, Q-18). The manager may use every
     * function (H4Y-23).
     */
    REGISTER_FEEDBACK(Role.RECEPTIONIST, Role.MANAGER),

    /** Read the suggestions and complaints that the reception recorded (RF-27, H4Y-131). */
    VIEW_FEEDBACK(Role.MANAGER),

    /** Delete a reservation for good before the check-in (RF-22, Q-05). */
    DELETE_RESERVATIONS(Role.MANAGER),

    /** Block cards, issue or replace the master card and read the card entries (RF-19 to RF-21, RF-23). */
    MANAGE_CARDS(Role.MANAGER);

    private final Set<Role> allowedRoles;

    Permission(Role first, Role... others) {
        this.allowedRoles = EnumSet.of(first, others);
    }

    /**
     * Tells if the user may use this function.
     *
     * @param actor the logged-in user, can be null
     * @return true if the actor is logged in and has one of the allowed roles
     */
    public boolean allows(User actor) {
        return actor != null && allowedRoles.contains(actor.getRole());
    }
}
