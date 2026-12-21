package pt.isep.hotel4you.domain;

/**
 * One line of the list of all cards (H4Y-202), with the readable access code (H4Y-218).
 *
 * @param number the card number
 * @param accessCode the readable access code, or null for a card issued before H4Y-218
 * @param type the card type
 * @param reservationId the reservation of a client card, or null for a staff or master card
 * @param owner the name of the client of the reservation, or of the staff user or manager
 * @param roomNumber the room of the reservation, or null for a staff or master card
 * @param state the state of the card
 */
public record CardSummary(String number, String accessCode, CardType type, Long reservationId, String owner,
        Integer roomNumber, CardState state) {
}
