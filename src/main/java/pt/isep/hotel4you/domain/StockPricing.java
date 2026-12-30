package pt.isep.hotel4you.domain;

import java.math.BigDecimal;

/**
 * Unit price in EUR and VAT with tax location recorded for a stock item or imported entry.
 *
 * @param unitPrice the unit price in EUR, or null if not recorded
 * @param taxPercent the VAT percentage, or null if not recorded
 * @param taxLocation the tax location code, for example "PT" or "FR", or null
 */
public record StockPricing(BigDecimal unitPrice, BigDecimal taxPercent, String taxLocation) {

    /** Empty pricing for movements that were not imported with price or VAT. */
    public static final StockPricing NONE = new StockPricing(null, null, null);
}
