package pt.isep.hotel4you.data;

import java.util.List;
import java.util.Optional;
import pt.isep.hotel4you.domain.CardSummary;
import pt.isep.hotel4you.domain.MagneticCard;

/** Stores and finds magnetic cards. */
public interface CardRepository {

    /**
     * Finds a card by its number.
     *
     * @param number the card number
     * @return the card, or empty if no card has this number
     * @throws IllegalStateException if the database is not available
     */
    Optional<MagneticCard> findByNumber(String number);

    /**
     * Finds a card by its id.
     *
     * @param id the card id
     * @return the card, or empty if no card has this id
     * @throws IllegalStateException if the database is not available
     */
    Optional<MagneticCard> findById(long id);

    /**
     * Checks if a card with this number exists. A number is never used twice.
     *
     * @param number the card number
     * @return true if a card has this number
     * @throws IllegalStateException if the database is not available
     */
    boolean existsByNumber(String number);

    /**
     * Finds the card of a reservation.
     *
     * @param reservationId the reservation id
     * @return the card, or empty if the reservation has no card
     * @throws IllegalStateException if the database is not available
     */
    Optional<MagneticCard> findByReservationId(long reservationId);

    /**
     * Finds the cards of a staff user or manager, the oldest card first.
     *
     * @param userId the user id
     * @return the cards of the user, or an empty list
     * @throws IllegalStateException if the database is not available
     */
    List<MagneticCard> findByUserId(long userId);

    /**
     * Finds all master cards, blocked or not, the oldest card first.
     *
     * @return the master cards, or an empty list
     * @throws IllegalStateException if the database is not available
     */
    List<MagneticCard> findMasters();

    /**
     * Finds all cards, client and master, the oldest card first, with the owner, the room and the
     * state of each card (H4Y-202), and the readable access code (H4Y-218). One query reads all the data.
     *
     * @return one line per card, or an empty list
     * @throws IllegalStateException if the database is not available
     */
    List<CardSummary> findSummaries();

    /**
     * Saves a new card with the hash and the readable access code (H4Y-218).
     *
     * @param card the new card, its id is ignored
     * @return the saved card with its new id
     * @throws IllegalStateException if the database is not available
     */
    MagneticCard save(MagneticCard card);

    /**
     * Changes the active flag and the block time of a saved card. The number and the owner stay the same.
     * The access code hash and the readable code are not changed. A feature that gives a card a new access
     * code must add them here.
     *
     * @param card the card with its number and the new values
     * @return true if the card was changed, false if no card has this number
     * @throws IllegalStateException if the database is not available
     */
    boolean update(MagneticCard card);
}
