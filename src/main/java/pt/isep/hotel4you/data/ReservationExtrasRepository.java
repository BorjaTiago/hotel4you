package pt.isep.hotel4you.data;

import java.util.List;
import pt.isep.hotel4you.domain.ExtraService;
import pt.isep.hotel4you.domain.ExtraType;
import pt.isep.hotel4you.domain.ReservationExtra;

/** Reads and stores the extras of a reservation with their saved prices. */
public interface ReservationExtrasRepository {
    /** The result of editing an extra while the reservation is locked. */
    enum EditResult {
        /** The operation succeeded. A repeat add before check-in keeps the existing charge. */
        ACCEPTED,
        /** The selected charge already exists on a checked-in reservation. */
        ALREADY_INCLUDED,
        /** The reservation no longer accepts changes. */
        INACTIVE
    }

    /**
     * Reads the included extras of one kind. The type {@code ROOM_SERVICE} gives the room service
     * requests with a price, each one as a one-time charge.
     * @param reservationId the reservation identifier
     * @param type the catalogue group
     * @return the extras in catalogue order, or the requests with the oldest first
     */
    List<ReservationExtra> findByReservation(long reservationId, ExtraType type);

    /**
     * Adds an extra to an active reservation. The state at save time sets the charge frequency.
     * Replaces the other view in the same transaction and keeps its charge frequency.
     * One nightly and one one-time charge can share a catalogue entry. A repeat add of the same
     * frequency keeps the saved price. A reservation can only have one view.
     * @param reservationId the reservation identifier
     * @param extra the priced catalogue entry
     * @param replacedExtraId the other view, or null
     * @return the result of the add
     */
    EditResult add(long reservationId, ExtraService extra, Long replacedExtraId);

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
