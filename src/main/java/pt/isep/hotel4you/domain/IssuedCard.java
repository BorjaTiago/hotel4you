package pt.isep.hotel4you.domain;

/**
 * A card that was just issued, with its plain access code. The application shows the code in the new
 * card dialog. The card stores the hash and the readable code, so the manager sees the code in the list
 * of all cards (H4Y-218, Q-67).
 *
 * @param card the saved card
 * @param accessCode the plain 6 character code
 */
public record IssuedCard(MagneticCard card, String accessCode) {
}
