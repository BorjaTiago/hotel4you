package pt.isep.hotel4you.data;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.ClientReservation;
import pt.isep.hotel4you.domain.Feedback;
import pt.isep.hotel4you.domain.FeedbackType;

/** Keeps the suggestions and complaints in memory for unit tests. */
public class InMemoryFeedbackRepository implements FeedbackRepository {
    /** The fixed time of every saved row. */
    public static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 27, 10, 5);

    private final List<Feedback> saved = new ArrayList<>();
    private final Map<Long, Feedback> activeCards = new HashMap<>();

    @Override
    public Feedback save(Client client, ClientReservation reservation, FeedbackType type,
            String description) {
        Feedback feedback = new Feedback(saved.size() + 1L, client, reservation, type, description, NOW);
        saved.add(feedback);
        return feedback;
    }

    /**
     * Makes a card active, with the reservation and the client that its feedback gets.
     *
     * @param cardId the card identifier
     * @param client the client of the reservation
     * @param reservation the reservation of the card
     */
    public void activateCard(long cardId, Client client, ClientReservation reservation) {
        activeCards.put(cardId, new Feedback(0L, client, reservation, FeedbackType.SUGGESTION, "", NOW));
    }

    /**
     * Makes a card inactive, like the check-out.
     *
     * @param cardId the card identifier
     */
    public void deactivateCard(long cardId) {
        activeCards.remove(cardId);
    }

    @Override
    public boolean saveByCard(long cardId, FeedbackType type, String description) {
        Feedback owner = activeCards.get(cardId);
        if (owner == null) {
            return false;
        }
        save(owner.getClient(), owner.getReservation(), type, description);
        return true;
    }

    /** @return the saved rows of the type, the newest first, like the SQL Server repository */
    @Override
    public List<Feedback> findByType(FeedbackType type) {
        return saved.reversed().stream().filter(feedback -> feedback.getType() == type).toList();
    }

    /** @return the saved rows of the reservation, the newest first, like the SQL Server repository */
    @Override
    public List<Feedback> findByReservation(long reservationId) {
        return saved.reversed().stream()
                .filter(feedback -> feedback.getReservation() != null
                        && feedback.getReservation().id() == reservationId)
                .toList();
    }

    /** @return the saved rows, in save order */
    public List<Feedback> saved() {
        return List.copyOf(saved);
    }
}
