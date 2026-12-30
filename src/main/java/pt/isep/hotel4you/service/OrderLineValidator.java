package pt.isep.hotel4you.service;

import java.math.BigDecimal;
import pt.isep.hotel4you.domain.StockUnit;

/** Checks one Order line, whatever the file format, and turns it into a {@link StockFileLine}. */
public final class OrderLineValidator {

    private static final String BOX = "Box";
    private static final String UNIT = "Unit";
    private static final String KILOGRAM = "Kilogram";
    private static final String EURO = "EUR";

    private OrderLineValidator() {
    }

    /**
     * Checks the text of a line. A line in Box becomes a line in {@link StockUnit#UNIT}, with the
     * count of the informational quantity. A line in Kilogram becomes {@link StockUnit#KILOGRAM}.
     * A field that the file does not have is {@code null}.
     *
     * @param line the position of the line in the file, starting at 1
     * @param supplierName the name of the supplier
     * @param partyId the party identifier of the supplier
     * @param itemCode the product identifier of the supplier
     * @param itemName the product description
     * @param uom the unit of measure of the quantity
     * @param quantity the quantity
     * @param boxCount the count in Unit of an informational quantity
     * @param price the price of one unit
     * @param currency the currency of the price
     * @param tax the tax percentage
     * @return the checked line
     * @throws IllegalArgumentException if a field is missing, is not a valid number, the
     *         quantity is not positive, the currency is not EUR, the unit is not Unit, Box or
     *         Kilogram, or a Box has no count in Unit
     */
    @SuppressWarnings("java:S107") // one argument per field of a line, as the readers find them
    public static StockFileLine validate(int line, String supplierName, String partyId,
            String itemCode, String itemName, String uom, String quantity, String boxCount,
            String price, String currency, String tax) {
        String id = required(partyId, "PartyIdentifier", line);
        String code = required(itemCode, "ProductIdentifier", line);
        String name = required(itemName, "ProductDescription", line);
        String quantityText = required(quantity, "Quantity", line);
        String priceText = required(price, "PricePerUnit", line);
        String taxText = required(tax, "TaxPercent", line);
        if (!EURO.equals(trim(currency))) {
            throw new IllegalArgumentException("A moeda da linha " + line + " tem de ser EUR.");
        }
        int amount = parseQuantity(quantityText, line);
        BigDecimal unitPrice = parseDecimal(priceText, "O preço da linha " + line);
        BigDecimal taxPercent = parseDecimal(taxText, "A taxa de imposto da linha " + line);
        String unit = trim(uom);
        if (BOX.equalsIgnoreCase(unit)) {
            return new StockFileLine(trim(supplierName), id, code, name, StockUnit.UNIT,
                    boxUnitCount(trim(boxCount), line), unitPrice, taxPercent);
        }
        if (UNIT.equalsIgnoreCase(unit)) {
            return new StockFileLine(trim(supplierName), id, code, name, StockUnit.UNIT,
                    amount, unitPrice, taxPercent);
        }
        if (KILOGRAM.equalsIgnoreCase(unit)) {
            return new StockFileLine(trim(supplierName), id, code, name, StockUnit.KILOGRAM,
                    amount, unitPrice, taxPercent);
        }
        throw new IllegalArgumentException(
                "A unidade da linha " + line + " tem de ser Unit, Box ou Kilogram.");
    }

    private static int boxUnitCount(String count, int line) {
        if (count.isEmpty()) {
            throw new IllegalArgumentException(
                    "A linha " + line + " tem unidade Box sem contagem em Unit.");
        }
        try {
            int value = Integer.parseInt(count);
            if (value > 0) {
                return value;
            }
        } catch (NumberFormatException e) {
            throw invalidCount(line, e);
        }
        throw invalidCount(line, null);
    }

    private static IllegalArgumentException invalidCount(int line, Exception cause) {
        return new IllegalArgumentException(
                "A contagem em Unit da linha " + line + " não é um número válido.", cause);
    }

    private static int parseQuantity(String text, int line) {
        int quantity;
        try {
            quantity = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "A quantidade da linha " + line + " não é um número válido.", e);
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "A quantidade da linha " + line + " tem de ser maior que zero.");
        }
        return quantity;
    }

    private static BigDecimal parseDecimal(String text, String subject) {
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(subject + " não é um número válido.", e);
        }
    }

    private static String required(String value, String field, int line) {
        String trimmed = trim(value);
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException("Campo em falta na linha " + line + ": " + field + ".");
        }
        return trimmed;
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }
}
