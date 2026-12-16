package pt.isep.hotel4you.data;

import java.util.List;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.ClientReservation;
import pt.isep.hotel4you.domain.Feedback;
import pt.isep.hotel4you.domain.FeedbackType;

/** Saves and reads the client suggestions and complaints. */
public interface FeedbackRepository {
    /**
     * Saves a feedback with the current date and time.
     *
     * @param client the saved client, or null if no client is known
     * @param reservation a reservation of the client, or null
     * @param type the feedback type
     * @param description the checked text
     * @return the saved feedback
     * @throws IllegalArgumentException if the client no longer exists, or the reservation no longer
     *         exists or is not of the client
     * @throws IllegalStateException if the database is not available
     */
    Feedback save(Client client, ClientReservation reservation, FeedbackType type, String description);

    /**
     * Reads the saved feedback of one type, the newest first (H4Y-193).
     *
     * @param type the feedback type of the page
     * @return the feedback with its client and reservation, or an empty list
     * @throws IllegalStateException if the database is not available
     */
    List<Feedback> findByType(FeedbackType type);

    /**
     * Reads the saved feedback of one reservation, of any type, the newest first (H4Y-201).
     *
     * @param reservationId the reservation of the card of the client
     * @return the feedback with its client and reservation, or an empty list
     * @throws IllegalStateException if the database is not available
     */
    List<Feedback> findByReservation(long reservationId);
}
