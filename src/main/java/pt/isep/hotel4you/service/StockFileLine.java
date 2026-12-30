package pt.isep.hotel4you.service;

import java.math.BigDecimal;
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
 * @param unitPrice the price of one unit, in EUR
 * @param taxPercent the tax percentage of the line
 */
public record StockFileLine(String supplierName, String supplierPartyId, String supplierItemCode,
        String itemName, StockUnit unit, int quantity, BigDecimal unitPrice, BigDecimal taxPercent) {
}
