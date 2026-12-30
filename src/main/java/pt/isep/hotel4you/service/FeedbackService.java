package pt.isep.hotel4you.service;

import java.util.List;
import pt.isep.hotel4you.data.FeedbackRepository;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.ClientReservation;
import pt.isep.hotel4you.domain.Feedback;
import pt.isep.hotel4you.domain.FeedbackType;
import pt.isep.hotel4you.domain.MagneticCard;
import pt.isep.hotel4you.domain.Permission;
import pt.isep.hotel4you.domain.User;

/** Applies the rules of the client suggestions and complaints (RF-27, Q-18). */
public class FeedbackService {
    private final FeedbackRepository repository;

    /**
     * Creates the service.
     *
     * @param repository the feedback store
     */
    public FeedbackService(FeedbackRepository repository) {
        this.repository = repository;
    }

    /**
     * Registers a suggestion or a complaint of a client. Invalid data saves nothing.
     *
     * @param client the saved client, or null if no client is known
     * @param reservation a reservation of the client that a complaint is about, or null (H4Y-192)
     * @param type the feedback type
     * @param description the text of the client; outer spaces are removed
     * @param actor the logged-in user
     * @return the saved feedback with the date and time
     * @throws AccessDeniedException if the actor may not register feedback
     * @throws IllegalArgumentException if the type is missing, a reservation is given for a
     *         suggestion or without a client, the text is empty or longer than
     *         {@link Feedback#MAX_DESCRIPTION_LENGTH}, the client no longer exists, or the
     *         reservation is not of the client
     * @throws IllegalStateException if the database is not available
     */
    public Feedback save(Client client, ClientReservation reservation, FeedbackType type,
            String description, User actor) {
        if (!Permission.REGISTER_FEEDBACK.allows(actor)) {
            throw new AccessDeniedException("Não tem permissão para registar sugestões ou reclamações.");
        }
        requireType(type);
        if (reservation != null && type != FeedbackType.COMPLAINT) {
            throw new IllegalArgumentException("Só uma reclamação pode ficar ligada a uma reserva.");
        }
        if (reservation != null && client == null) {
            throw new IllegalArgumentException("Escolha o cliente da reserva.");
        }
        return repository.save(client, reservation, type, checkedText(description));
    }

    /**
     * Registers a suggestion or a complaint of the client who logged in with a card (H4Y-216, Q-65).
     * It links to the reservation of the card. The card is the credential: a staff
     * {@link Permission} does not apply here. Invalid data saves nothing.
     *
     * @param card the card of the logged-in client
     * @param type the feedback type
     * @param description the text of the client; outer spaces are removed
     * @throws AccessDeniedException if no card is given or the card has no reservation
     * @throws IllegalArgumentException if the type is missing, or the text is empty or longer than
     *         {@link Feedback#MAX_DESCRIPTION_LENGTH}
     * @throws CardInactiveException if the card is not active now, for example when the check-out
     *         came after the login
     * @throws IllegalStateException if the database is not available
     */
    public void saveByCard(MagneticCard card, FeedbackType type, String description) {
        if (card == null || card.getReservationId() == null) {
            throw new AccessDeniedException("Só o cartão de uma reserva regista sugestões e reclamações.");
        }
        requireType(type);
        if (!repository.saveByCard(card.getId(), type, checkedText(description))) {
            throw new CardInactiveException();
        }
    }

    private static void requireType(FeedbackType type) {
        if (type == null) {
            throw new IllegalArgumentException("Escolha o tipo: sugestão ou reclamação.");
        }
    }

    private static String checkedText(String description) {
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Escreva o texto da sugestão ou reclamação.");
        }
        String text = description.strip();
        if (text.length() > Feedback.MAX_DESCRIPTION_LENGTH) {
            throw new IllegalArgumentException(
                    "O texto tem no máximo " + Feedback.MAX_DESCRIPTION_LENGTH + " caracteres.");
        }
        return text;
    }

    /**
     * Lists the suggestions or the complaints for the manager, the newest first (H4Y-193).
     *
     * @param type the feedback type of the page
     * @param actor the logged-in user
     * @return the saved feedback of the type, or an empty list
     * @throws AccessDeniedException if the actor may not view feedback
     * @throws IllegalStateException if the database is not available
     */
    public List<Feedback> list(FeedbackType type, User actor) {
        if (!Permission.VIEW_FEEDBACK.allows(actor)) {
            throw new AccessDeniedException("Não tem permissão para consultar sugestões ou reclamações.");
        }
        return repository.findByType(type);
    }

    /**
     * Lists the suggestions and the complaints of the reservation of a card, for the client who
     * logged in with the card (H4Y-201). Feedback of other reservations is never listed. The card
     * is the credential: a staff {@link Permission} does not apply here.
     *
     * @param card the card of the logged-in client
     * @return the feedback of the reservation, of any type and author, the newest first, or an
     *         empty list
     * @throws AccessDeniedException if no card is given or the card has no reservation
     * @throws IllegalStateException if the database is not available
     */
    public List<Feedback> listByCard(MagneticCard card) {
        if (card == null || card.getReservationId() == null) {
            throw new AccessDeniedException("Só o cartão de uma reserva mostra as sugestões e reclamações.");
        }
        return repository.findByReservation(card.getReservationId());
    }
}
