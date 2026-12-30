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
    private final StockPricing pricing;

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
        this(item, type, quantity, exitReason, dateTime, user, null);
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
        this.item = item;
        this.type = type;
        this.quantity = quantity;
        this.exitReason = exitReason;
        this.dateTime = dateTime;
        this.user = user;
        this.supplierItemCode = supplierItemCode;
        this.pricing = StockPricing.NONE;
    }

    private StockMovement(StockMovement base, StockPricing pricing) {
        this.item = base.item;
        this.type = base.type;
        this.quantity = base.quantity;
        this.exitReason = base.exitReason;
        this.dateTime = base.dateTime;
        this.user = base.user;
        this.supplierItemCode = base.supplierItemCode;
        this.pricing = pricing == null ? StockPricing.NONE : pricing;
    }

    /**
     * Creates an imported entry movement with its supplier item code, unit price and VAT.
     *
     * @param item the item that entered stock
     * @param quantity the quantity imported; the service checks that it is positive
     * @param dateTime the date and time of the movement
     * @param user the user who recorded the movement
     * @param supplierItemCode the supplier code of the item, or null if there is none
     * @param pricing the unit price and VAT recorded on this movement, or null
     * @return the imported entry movement
     */
    public static StockMovement importedEntry(StockItem item, int quantity, LocalDateTime dateTime,
            User user, String supplierItemCode, StockPricing pricing) {
        return new StockMovement(item, MovementType.ENTRY, quantity, null, dateTime, user,
                supplierItemCode).withPricing(pricing);
    }

    /**
     * Returns a copy of this movement with the given unit price and VAT.
     *
     * @param pricing the unit price and VAT, or null for none
     * @return a movement with the updated pricing
     */
    public StockMovement withPricing(StockPricing pricing) {
        return new StockMovement(this, pricing);
    }

    /**
     * Returns the pricing recorded on this movement.
     *
     * @return the pricing, never null
     */
    public StockPricing getPricing() {
        return pricing;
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
        return pricing.unitPrice();
    }

    /**
     * Returns the VAT percentage recorded on this movement.
     *
     * @return the VAT percentage, or null if not imported with VAT
     */
    public BigDecimal getTaxPercent() {
        return pricing.taxPercent();
    }

    /**
     * Returns the tax location code recorded on this movement.
     *
     * @return the tax location, for example "PT" or "FR", or null
     */
    public String getTaxLocation() {
        return pricing.taxLocation();
    }
}
