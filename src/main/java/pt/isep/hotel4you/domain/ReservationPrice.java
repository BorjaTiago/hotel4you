package pt.isep.hotel4you.domain;

import java.math.BigDecimal;
import java.util.List;

/**
 * The price of a saved reservation.
 * @param basePrice the current base price per night, or null if unset
 * @param extrasPerNight the sum of the nightly room extra prices
 * @param servicesPerNight the sum of the nightly paid service prices
 * @param nights the number of nights in the reservation
 * @param oneTimeCharges the sum of charges added during the stay
 * @param roomServiceCharges the total of room service requests
 * @param stockCharges the products used during the stay
 */
public record ReservationPrice(BigDecimal basePrice, BigDecimal extrasPerNight,
        BigDecimal servicesPerNight, long nights, BigDecimal oneTimeCharges,
        BigDecimal roomServiceCharges, List<ReservationStockCharge> stockCharges) {

    /** Keeps the saved bill lines independent from the caller's list. */
    public ReservationPrice {
        stockCharges = List.copyOf(stockCharges);
    }

    /**
     * Creates a price with nightly and one-time extras.
     * @param basePrice the base price per night, or null if unset
     * @param extrasPerNight the nightly room extra prices
     * @param servicesPerNight the nightly paid service prices
     * @param nights the number of nights in the reservation
     * @param oneTimeCharges the sum of one-time extras
     */
    public ReservationPrice(BigDecimal basePrice, BigDecimal extrasPerNight, BigDecimal servicesPerNight,
            long nights, BigDecimal oneTimeCharges) {
        this(basePrice, extrasPerNight, servicesPerNight, nights, oneTimeCharges, BigDecimal.ZERO, List.of());
    }

    /**
     * Creates a price with nightly charges only.
     * @param basePrice the base price per night, or null if unset
     * @param extrasPerNight the nightly room extra prices
     * @param servicesPerNight the nightly paid service prices
     * @param nights the number of nights
     */
    public ReservationPrice(BigDecimal basePrice, BigDecimal extrasPerNight, BigDecimal servicesPerNight, long nights) {
        this(basePrice, extrasPerNight, servicesPerNight, nights, BigDecimal.ZERO);
    }

    /**
     * Adds the base price and the included nightly charges.
     * @return the price per night, or null if the base price is unset
     */
    public BigDecimal pricePerNight() {
        return basePrice == null ? null : basePrice.add(extrasPerNight).add(servicesPerNight);
    }

    /**
     * Adds the price of all nights and the one-time charges.
     * @return the total stay price, or null if the base price is unset
     */
    public BigDecimal total() {
        BigDecimal nightly = pricePerNight();
        return nightly == null ? null : nightly.multiply(BigDecimal.valueOf(nights)).add(oneTimeCharges)
                .add(roomServiceCharges).add(stockTotal());
    }

    /**
     * Adds the billed stock lines, including VAT.
     * @return the total of one-time product charges
     */
    public BigDecimal stockTotal() {
        return stockCharges.stream().map(ReservationStockCharge::total).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
