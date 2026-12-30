package pt.isep.hotel4you.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * One change of the stock of an item, with its quantity, date, the exit reason, the user
 * who recorded it and, for imported entries, the unit price and VAT of that movement.
 */
public class StockMovement {

    private final StockItem item;
    private final MovementType type;
    private final int quantity;
    private final ExitReason exitReason;
    private final LocalDateTime dateTime;
    private final User user;
    private final String supplierItemCode;
    private final BigDecimal unitPrice;
    private final BigDecimal taxPercent;
    private final String taxLocation;

    /**
     * Creates a stock movement.
     *
     * @param item the item that moved
     * @param type the kind of movement
     * @param quantity the quantity moved; the service checks that it is positive
     * @param exitReason the reason of an exit, or null for an entry or a use
     * @param dateTime the date and time of the movement
     * @param user the user who recorded the movement
     */
    public StockMovement(StockItem item, MovementType type, int quantity, ExitReason exitReason,
            LocalDateTime dateTime, User user) {
        this(item, type, quantity, exitReason, dateTime, user, null, null, null, null);
    }

    /**
     * Creates a stock movement linked to a supplier item.
     *
     * @param item the item that moved
     * @param type the kind of movement
     * @param quantity the quantity moved; the service checks that it is positive
     * @param exitReason the reason of an exit, or null for an entry or a use
     * @param dateTime the date and time of the movement
     * @param user the user who recorded the movement
     * @param supplierItemCode the supplier code of the item, or null if there is none
     */
    public StockMovement(StockItem item, MovementType type, int quantity, ExitReason exitReason,
            LocalDateTime dateTime, User user, String supplierItemCode) {
        this(item, type, quantity, exitReason, dateTime, user, supplierItemCode, null, null, null);
    }

    /**
     * Creates a stock movement with its supplier item code, unit price and VAT.
     *
     * @param item the item that moved
     * @param type the kind of movement
     * @param quantity the quantity moved; the service checks that it is positive
     * @param exitReason the reason of an exit, or null for an entry or a use
     * @param dateTime the date and time of the movement
     * @param user the user who recorded the movement
     * @param supplierItemCode the supplier code of the item, or null if there is none
     * @param unitPrice the unit price in EUR of this movement, or null
     * @param taxPercent the VAT percentage of this movement, or null
     * @param taxLocation the tax location code of this movement, or null
     */
    @SuppressWarnings("java:S107")
    public StockMovement(StockItem item, MovementType type, int quantity, ExitReason exitReason,
            LocalDateTime dateTime, User user, String supplierItemCode, BigDecimal unitPrice,
            BigDecimal taxPercent, String taxLocation) {
        this.supplierItemCode = supplierItemCode;
        this.item = item;
        this.type = type;
        this.quantity = quantity;
        this.exitReason = exitReason;
        this.dateTime = dateTime;
        this.user = user;
        this.unitPrice = unitPrice;
        this.taxPercent = taxPercent;
        this.taxLocation = taxLocation;
    }

    /**
     * Returns the item that moved.
     *
     * @return the item
     */
    public StockItem getItem() {
        return item;
    }

    /**
     * Returns the kind of movement.
     *
     * @return the movement type
     */
    public MovementType getType() {
        return type;
    }

    /**
     * Returns the quantity moved.
     *
     * @return the quantity
     */
    public int getQuantity() {
        return quantity;
    }

    /**
     * Returns the reason of an exit.
     *
     * @return the exit reason, or null for an entry or a use
     */
    public ExitReason getExitReason() {
        return exitReason;
    }

    /**
     * Returns the date and time of the movement.
     *
     * @return the date and time
     */
    public LocalDateTime getDateTime() {
        return dateTime;
    }

    /**
     * Returns the user who recorded the movement.
     *
     * @return the user
     */
    public User getUser() {
        return user;
    }

    /**
     * Returns the supplier code of the item.
     *
     * @return the supplier item code, or null if there is none
     */
    public String getSupplierItemCode() {
        return supplierItemCode;
    }

    /**
     * Returns the unit price in EUR recorded on this movement.
     *
     * @return the unit price, or null if not imported with a price
     */
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    /**
     * Returns the VAT percentage recorded on this movement.
     *
     * @return the VAT percentage, or null if not imported with VAT
     */
    public BigDecimal getTaxPercent() {
        return taxPercent;
    }

    /**
     * Returns the tax location code recorded on this movement.
     *
     * @return the tax location, for example "PT" or "FR", or null
     */
    public String getTaxLocation() {
        return taxLocation;
    }
}
