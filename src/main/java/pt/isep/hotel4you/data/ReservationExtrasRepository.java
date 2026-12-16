package pt.isep.hotel4you.data;

import java.util.List;
import pt.isep.hotel4you.domain.ExtraService;
import pt.isep.hotel4you.domain.ExtraType;
import pt.isep.hotel4you.domain.ReservationExtra;

/** Reads and stores the extras of a reservation with their saved prices. */
public interface ReservationExtrasRepository {
    /**
     * Reads the included extras of one kind.
     * @param reservationId the reservation identifier
     * @param type the catalogue group
     * @return the extras in catalogue order
     */
    List<ReservationExtra> findByReservation(long reservationId, ExtraType type);

    /**
     * Adds an extra to an active reservation. The state at save time sets the charge frequency.
     * Replaces the other view in the same transaction when it is given.
     * One nightly and one one-time charge can share a catalogue entry. A repeat add of the same
     * frequency keeps the saved price. A reservation can only have one view.
     * @param reservationId the reservation identifier
     * @param extra the priced catalogue entry
     * @param replacedExtraId the other view, or null
     * @return false if the reservation cannot be edited any more, true otherwise
     */
    boolean add(long reservationId, ExtraService extra, Long replacedExtraId);

    /**
     * Removes the selected charge from an active reservation.
     * @param reservationId the reservation identifier
     * @param extraPriceId the catalogue identifier
     * @param type the catalogue group
     * @param chargedOnce true for a one-time charge, false for a nightly charge
     * @return false if the reservation cannot be edited any more, true otherwise
     */
    boolean remove(long reservationId, long extraPriceId, ExtraType type, boolean chargedOnce);
}
