package pt.isep.hotel4you.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import pt.isep.hotel4you.domain.StockUnit;

/** Checks one Order line, whatever the file format, and turns it into a {@link StockFileLine}. */
public final class OrderLineValidator {

    private static final String BOX = "Box";
    private static final String UNIT = "Unit";
    private static final String KILOGRAM = "Kilogram";
    private static final String EURO = "EUR";
    private static final int PRICE_SCALE = 4;
    private static final int TAX_MAX_SCALE = 4;
    private static final BigDecimal MAX_TAX_PERCENT = new BigDecimal("100");

    private OrderLineValidator() {
    }

    /**
     * Order header data shared across all lines of a supplier file.
     *
     * @param supplierName the name of the supplier
     * @param supplierPartyId the party identifier of the supplier
     * @param orderNumber the order number from the header, or null
     * @param orderDate the order date from the header, or null
     */
    public record OrderHeader(String supplierName, String supplierPartyId, String orderNumber,
            LocalDate orderDate) {
    }

    /**
     * Unchecked product fields extracted from one order line.
     *
     * @param itemCode the product identifier of the supplier
     * @param itemName the product description
     */
    public record RawProduct(String itemCode, String itemName) {
    }

    /**
     * Unchecked quantity fields extracted from one order line.
     *
     * @param uom the unit of measure of the quantity
     * @param quantity the quantity
     * @param boxCount the count in Unit of an informational quantity, or null
     */
    public record RawQuantity(String uom, String quantity, String boxCount) {
    }

    /**
     * Unchecked price and VAT fields extracted from one order line.
     *
     * @param price the price of one ordered unit or box
     * @param currency the currency of the price
     * @param taxPercent the tax percentage
     * @param taxLocation the tax location code, or null
     */
    public record RawPricing(String price, String currency, String taxPercent, String taxLocation) {
    }

    /**
     * Checks the text of a line. A line in Box becomes a line in Unit, with the count of the
     * informational quantity and the unit price {@code (quantity * price) / boxCount} rounded to
     * four decimal places. A field that the file does not have is {@code null}.
     *
     * @param line the position of the line in the file, starting at 1
     * @param header the supplier and order header data
     * @param product the raw product code and description
     * @param quantity the raw unit of measure, ordered quantity and optional box unit count
     * @param pricing the raw price, currency, VAT percentage and optional tax location
     * @return the checked line
     * @throws IllegalArgumentException if a field is missing, is not a valid number, the
     *         quantity is not positive, the currency is not EUR, the unit is not Unit, Box or
     *         Kilogram, or a Box has no count in Unit
     */
    public static StockFileLine validate(int line, OrderHeader header, RawProduct product,
            RawQuantity quantity, RawPricing pricing) {
        String id = required(header.supplierPartyId(), "PartyIdentifier", line);
        String code = required(product.itemCode(), "ProductIdentifier", line);
        String name = required(product.itemName(), "ProductDescription", line);
        String quantityText = required(quantity.quantity(), "Quantity", line);
        String priceText = required(pricing.price(), "PricePerUnit", line);
        String taxText = required(pricing.taxPercent(), "TaxPercent", line);
        if (!EURO.equals(trim(pricing.currency()))) {
            throw new IllegalArgumentException("A moeda da linha " + line + " tem de ser EUR.");
        }
        int amount = parseQuantity(quantityText, line);
        BigDecimal rawPrice = parseDecimal(priceText, "O preço da linha " + line);
        BigDecimal taxPercent = parseTaxPercent(taxText, line);
        String unit = trim(quantity.uom());
        StockUnit stockUnit;
        int effectiveQuantity;
        BigDecimal unitPrice;
        if (BOX.equalsIgnoreCase(unit)) {
            stockUnit = StockUnit.UNIT;
            effectiveQuantity = boxUnitCount(trim(quantity.boxCount()), line);
            unitPrice = rawPrice.multiply(BigDecimal.valueOf(amount))
                    .divide(BigDecimal.valueOf(effectiveQuantity), PRICE_SCALE,
                            RoundingMode.HALF_UP);
        } else if (UNIT.equalsIgnoreCase(unit)) {
            stockUnit = StockUnit.UNIT;
            effectiveQuantity = amount;
            unitPrice = rawPrice.setScale(PRICE_SCALE, RoundingMode.HALF_UP);
        } else if (KILOGRAM.equalsIgnoreCase(unit)) {
            stockUnit = StockUnit.KILOGRAM;
            effectiveQuantity = amount;
            unitPrice = rawPrice.setScale(PRICE_SCALE, RoundingMode.HALF_UP);
        } else {
            throw new IllegalArgumentException(
                    "A unidade da linha " + line + " tem de ser Unit, Box ou Kilogram.");
        }
        return new StockFileLine(trim(header.supplierName()), id, code, name, stockUnit,
                effectiveQuantity, unitPrice, taxPercent, optional(pricing.taxLocation()),
                optional(header.orderNumber()), header.orderDate());
    }

    private static BigDecimal parseTaxPercent(String text, int line) {
        BigDecimal value = parseDecimal(text, "A taxa de imposto da linha " + line);
        if (value.compareTo(BigDecimal.ZERO) < 0 || value.compareTo(MAX_TAX_PERCENT) > 0) {
            throw new IllegalArgumentException(
                    "A taxa de imposto da linha " + line + " tem de estar entre 0 e 100.");
        }
        if (value.stripTrailingZeros().scale() > TAX_MAX_SCALE) {
            throw new IllegalArgumentException("A taxa de imposto da linha " + line
                    + " pode ter no máximo " + TAX_MAX_SCALE + " casas decimais.");
        }
        return value;
    }

    private static String optional(String value) {
        String trimmed = trim(value);
        return trimmed.isEmpty() ? null : trimmed;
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
