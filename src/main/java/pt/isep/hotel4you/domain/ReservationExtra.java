package pt.isep.hotel4you.domain;

import java.math.BigDecimal;

/**
 * An extra saved in a reservation at the price agreed when it was added.
 *
 * @param extraPriceId the identifier of the entry in the price catalogue
 * @param name the name shown to the receptionist
 * @param unitPrice the price saved when the extra was added
 * @param chargedOnce true if the charge applies once to the stay
 */
public record ReservationExtra(long extraPriceId, String name, BigDecimal unitPrice, boolean chargedOnce) {
    /**
     * Creates an extra with a nightly charge.
     * @param extraPriceId the catalogue entry
     * @param name the extra to display
     * @param unitPrice the saved nightly price
     */
    public ReservationExtra(long extraPriceId, String name, BigDecimal unitPrice) {
        this(extraPriceId, name, unitPrice, false);
    }
}
