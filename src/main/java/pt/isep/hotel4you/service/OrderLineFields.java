package pt.isep.hotel4you.service;

/**
 * The raw text of one Line of an Order file, as a reader found it. A field that the file does
 * not have is {@code null}. {@link OrderLineValidator} checks the text.
 *
 * @param lineNumber the position of the line in the file, starting at 1
 * @param supplierName the name of the supplier
 * @param supplierPartyId the party identifier of the supplier
 * @param supplierItemCode the product identifier of the supplier
 * @param itemName the product description
 * @param uom the unit of measure of the quantity
 * @param quantityText the quantity
 * @param informationalUnitCountText the count in Unit of an informational quantity
 * @param pricePerUnitText the price of one unit
 * @param currencyType the currency of the price
 * @param taxPercentText the tax percentage
 */
public record OrderLineFields(int lineNumber, String supplierName, String supplierPartyId,
        String supplierItemCode, String itemName, String uom, String quantityText,
        String informationalUnitCountText, String pricePerUnitText, String currencyType,
        String taxPercentText) {
}
