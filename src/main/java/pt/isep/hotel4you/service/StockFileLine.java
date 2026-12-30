package pt.isep.hotel4you.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import pt.isep.hotel4you.domain.StockUnit;

/**
 * One item line of a supplier stock file. The XML and the JSON reader give the same lines, so
 * the import has one code path for both formats. The reader trims the text and checks the
 * line with {@link OrderLineValidator}.
 *
 * @param supplierName the name of the supplier of the file
 * @param supplierPartyId the identifier of the supplier party
 * @param supplierItemCode the code of the item at the supplier
 * @param itemName the name of the item
 * @param unit the stock unit of the item
 * @param quantity the quantity delivered, in the unit
 * @param unitPrice the price of one unit, in EUR, with four decimal places
 * @param taxPercent the tax percentage of the line
 * @param taxLocation the tax location code of the line, for example "PT" or "FR", or null
 * @param orderNumber the order number from the file header, or null
 * @param orderDate the order date from the file header, or null
 */
public record StockFileLine(String supplierName, String supplierPartyId, String supplierItemCode,
        String itemName, StockUnit unit, int quantity, BigDecimal unitPrice, BigDecimal taxPercent,
        String taxLocation, String orderNumber, LocalDate orderDate) {

    /**
     * Creates a line without tax location or order header data.
     *
     * @param supplierName the name of the supplier of the file
     * @param supplierPartyId the identifier of the supplier party
     * @param supplierItemCode the code of the item at the supplier
     * @param itemName the name of the item
     * @param unit the stock unit of the item
     * @param quantity the quantity delivered, in the unit
     * @param unitPrice the price of one unit, in EUR
     * @param taxPercent the tax percentage of the line
     */
    public StockFileLine(String supplierName, String supplierPartyId, String supplierItemCode,
            String itemName, StockUnit unit, int quantity, BigDecimal unitPrice,
            BigDecimal taxPercent) {
        this(supplierName, supplierPartyId, supplierItemCode, itemName, unit, quantity, unitPrice,
                taxPercent, null, null, null);
    }
}
