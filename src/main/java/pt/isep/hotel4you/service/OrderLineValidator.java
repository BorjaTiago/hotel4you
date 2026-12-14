package pt.isep.hotel4you.service;

import java.math.BigDecimal;

/** Checks one Order line, whatever the file format, and turns it into a {@link StockFileLine}. */
public final class OrderLineValidator {

    private static final String BOX = "Box";
    private static final String UNIT = "Unit";
    private static final String EURO = "EUR";

    private OrderLineValidator() {
    }

    /**
     * Checks the fields of a line. A line in Box becomes a line in Unit, with the count of
     * the informational quantity.
     *
     * @param fields the text of the line
     * @return the checked line
     * @throws IllegalArgumentException if a field is missing, is not a valid number, the
     *         quantity is not positive, the currency is not EUR, or a Box has no count in Unit
     */
    public static StockFileLine validate(OrderLineFields fields) {
        int line = fields.lineNumber();
        String partyId = required(fields.supplierPartyId(), "PartyIdentifier", line);
        String itemCode = required(fields.supplierItemCode(), "ProductIdentifier", line);
        String itemName = required(fields.itemName(), "ProductDescription", line);
        String quantityText = required(fields.quantityText(), "Quantity", line);
        String priceText = required(fields.pricePerUnitText(), "PricePerUnit", line);
        String taxText = required(fields.taxPercentText(), "TaxPercent", line);
        if (!EURO.equals(trim(fields.currencyType()))) {
            throw new IllegalArgumentException("A moeda da linha " + line + " tem de ser EUR.");
        }
        int quantity = parseQuantity(quantityText, line);
        BigDecimal price = parseDecimal(priceText, "O preço da linha " + line);
        BigDecimal tax = parseDecimal(taxText, "A taxa de imposto da linha " + line);
        if (BOX.equalsIgnoreCase(trim(fields.uom()))) {
            return new StockFileLine(trim(fields.supplierName()), partyId, itemCode, itemName,
                    UNIT, boxUnitCount(fields), price, tax);
        }
        return new StockFileLine(trim(fields.supplierName()), partyId, itemCode, itemName,
                trim(fields.uom()), quantity, price, tax);
    }

    private static int boxUnitCount(OrderLineFields fields) {
        String count = trim(fields.informationalUnitCountText());
        if (count.isEmpty()) {
            throw new IllegalArgumentException(
                    "A linha " + fields.lineNumber() + " tem unidade Box sem contagem em Unit.");
        }
        try {
            int value = Integer.parseInt(count);
            if (value > 0) {
                return value;
            }
        } catch (NumberFormatException e) {
            throw invalidCount(fields.lineNumber(), e);
        }
        throw invalidCount(fields.lineNumber(), null);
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
