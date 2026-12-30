package pt.isep.hotel4you.domain;

import java.math.BigDecimal;

/** A stock item of the hotel, for example towels, with its unit, quantity, price and VAT. */
public class StockItem {

    private final Long id;
    private final String name;
    private final StockUnit unit;
    private final int stockQuantity;
    private final BigDecimal unitPrice;
    private final BigDecimal taxPercent;
    private final String taxLocation;

    /**
     * Creates a stock item without price or VAT.
     *
     * @param id the identifier, or null if the item is not saved yet
     * @param name the item name
     * @param unit the unit of measure, {@link StockUnit#UNIT} or {@link StockUnit#KILOGRAM}
     * @param stockQuantity the quantity in stock
     */
    public StockItem(Long id, String name, StockUnit unit, int stockQuantity) {
        this(id, name, unit, stockQuantity, null, null, null);
    }

    /**
     * Creates a stock item with its latest unit price and VAT.
     *
     * @param id the identifier, or null if the item is not saved yet
     * @param name the item name
     * @param unit the unit of measure, {@link StockUnit#UNIT} or {@link StockUnit#KILOGRAM}
     * @param stockQuantity the quantity in stock
     * @param unitPrice the latest unit price in EUR, or null if none was imported
     * @param taxPercent the latest VAT percentage, or null if none was imported
     * @param taxLocation the tax location code, for example "PT" or "FR", or null
     */
    public StockItem(Long id, String name, StockUnit unit, int stockQuantity, BigDecimal unitPrice,
            BigDecimal taxPercent, String taxLocation) {
        this.id = id;
        this.name = name;
        this.unit = unit;
        this.stockQuantity = stockQuantity;
        this.unitPrice = unitPrice;
        this.taxPercent = taxPercent;
        this.taxLocation = taxLocation;
    }

    /**
     * Returns the identifier.
     *
     * @return the identifier, or null if the item is not saved yet
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the item name.
     *
     * @return the item name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the unit of measure.
     *
     * @return the unit of measure
     */
    public StockUnit getUnit() {
        return unit;
    }

    /**
     * Returns the quantity in stock.
     *
     * @return the quantity in stock
     */
    public int getStockQuantity() {
        return stockQuantity;
    }

    /**
     * Returns the latest unit price in EUR.
     *
     * @return the unit price, or null if none was imported
     */
    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    /**
     * Returns the latest VAT percentage.
     *
     * @return the VAT percentage, or null if none was imported
     */
    public BigDecimal getTaxPercent() {
        return taxPercent;
    }

    /**
     * Returns the tax location code of the latest VAT.
     *
     * @return the tax location, for example "PT" or "FR", or null
     */
    public String getTaxLocation() {
        return taxLocation;
    }
}
