package pt.isep.hotel4you.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * One row of the reservation list of the hotel. The list shows the active reservations today, with the client and the visible room number.
 *
 * @param id the reservation identifier
 * @param clientName the name of the client
 * @param document the identity document of the client
 * @param roomNumber the visible room number
 * @param startDate the first occupied night
 * @param endDate the departure date
 * @param status the reservation state
 * @param locations the places the reservation includes, separated by ", ", or empty if none
 * @param totalPrice the stay total including VAT on billed stock uses, or null if the base price is unset
 */
public record ReservationSummary(long id, String clientName, String document, int roomNumber,
        LocalDate startDate, LocalDate endDate, ReservationStatus status, String locations, BigDecimal totalPrice) {
    /**
     * Checks that the text, the dates and the state are present.
     *
     * @param id the reservation identifier
     * @param clientName the name of the client
     * @param document the identity document of the client
     * @param roomNumber the visible room number
     * @param startDate the first occupied night
     * @param endDate the departure date
     * @param status the reservation state
     * @param locations the places the reservation includes, or empty if none
     * @param totalPrice the stay total including VAT on billed stock uses, or null if the base price is unset
     */
    public ReservationSummary {
        Objects.requireNonNull(clientName);
        Objects.requireNonNull(document);
        Objects.requireNonNull(startDate);
        Objects.requireNonNull(endDate);
        Objects.requireNonNull(status);
        Objects.requireNonNull(locations);
    }

    /**
     * Creates a summary before a stay total is known.
     * @param id the reservation identifier
     * @param clientName the client name
     * @param document the identity document
     * @param roomNumber the visible room number
     * @param startDate the first occupied night
     * @param endDate the departure date
     * @param status the reservation state
     * @param locations the places the reservation includes
     */
    public ReservationSummary(long id, String clientName, String document, int roomNumber,
            LocalDate startDate, LocalDate endDate, ReservationStatus status, String locations) {
        this(id, clientName, document, roomNumber, startDate, endDate, status, locations, null);
    }
}
