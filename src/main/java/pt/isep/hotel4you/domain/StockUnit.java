package pt.isep.hotel4you.domain;

import java.util.Locale;

/**
 * The unit of measure of a stock item (H4Y-196, G5). Supplier files in {@code Box} are converted
 * to {@link #UNIT} before saving, so only units and kilograms are stored.
 */
public enum StockUnit {

    /** Countable items, shown in Portuguese as "unidade". */
    UNIT("unidade"),

    /** Weight in kilograms, shown in Portuguese as "quilograma". */
    KILOGRAM("quilograma");

    private final String label;

    StockUnit(String label) {
        this.label = label;
    }

    /**
     * Returns the Portuguese text shown on screens.
     *
     * @return "unidade" or "quilograma"
     */
    public String label() {
        return label;
    }

    /**
     * Converts a stored unit value (current enum name or legacy free text) into a
     * {@link StockUnit}. Legacy "kg" becomes {@link #KILOGRAM}; "unidade", "frasco" and unknown
     * values become {@link #UNIT}.
     *
     * @param value the text from the database, may be null
     * @return the stock unit
     */
    public static StockUnit fromStorage(String value) {
        if (value == null) {
            return UNIT;
        }
        String clean = value.trim().toLowerCase(Locale.ROOT);
        if ("kilogram".equals(clean) || "kg".equals(clean)) {
            return KILOGRAM;
        }
        return UNIT;
    }
}
