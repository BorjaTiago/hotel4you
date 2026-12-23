package pt.isep.hotel4you.domain;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * One stock use billed to a reservation. The amounts are saved at the time of use.
 * @param itemName the name of the product
 * @param quantity the number of units used
 * @param unitPrice the purchase price per unit before VAT
 * @param vatPercent the VAT percentage
 * @param vatAmount the VAT amount for the whole line
 */
public record ReservationStockCharge(String itemName, int quantity, BigDecimal unitPrice,
        BigDecimal vatPercent, BigDecimal vatAmount) {

    /**
     * Adds the rounded line price and its saved VAT amount.
     * @return the amount charged once for this stock use
     */
    public BigDecimal total() {
        return unitPrice.multiply(BigDecimal.valueOf(quantity)).setScale(2, RoundingMode.HALF_UP)
                .add(vatAmount);
    }
}
