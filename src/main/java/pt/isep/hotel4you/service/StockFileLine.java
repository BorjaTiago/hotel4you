package pt.isep.hotel4you.service;

/**
 * One item line of a supplier stock file. The XML and the JSON reader give the same lines, so
 * the import has one code path for both formats (Q-59). The reader trims the text; the
 * {@link StockService} checks the values.
 *
 * @param supplierName the supplier of the file
 * @param itemName the name of the item
 * @param unit the unit of the item
 * @param quantity the quantity delivered
 */
public record StockFileLine(String supplierName, String itemName, String unit, int quantity) {
}
