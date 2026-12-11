package pt.isep.hotel4you.domain;

/**
 * A catalogue service available to request for a room (RF-15).
 * @param catalogueName the name saved in the extra price catalogue
 */
public record RoomServiceType(String catalogueName) {
    /** Original food service from Q-33. */
    public static final RoomServiceType FOOD = new RoomServiceType("Comida");
    /** Original drinks service from Q-33. */
    public static final RoomServiceType DRINK = new RoomServiceType("Bebidas");
    /** Original laundry service from Q-33. */
    public static final RoomServiceType LAUNDRY = new RoomServiceType("Lavandaria");

    /**
     * Returns the name to show on the screen. The original drinks option keeps its
     * existing screen label {@code Bebida} while the catalogue keeps the name {@code Bebidas}.
     *
     * @return the name in Portuguese
     */
    public String displayName() {
        return DRINK.equals(this) ? "Bebida" : catalogueName;
    }
}
