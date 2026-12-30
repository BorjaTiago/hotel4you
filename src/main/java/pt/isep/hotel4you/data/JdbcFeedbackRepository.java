package pt.isep.hotel4you.data;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.ClientReservation;
import pt.isep.hotel4you.domain.DocumentType;
import pt.isep.hotel4you.domain.Feedback;
import pt.isep.hotel4you.domain.FeedbackType;
import pt.isep.hotel4you.domain.ReservationStatus;

/** Saves and reads the client suggestions and complaints in the SQL Server table {@code feedback}. */
public class JdbcFeedbackRepository implements FeedbackRepository {
    private static final int FOREIGN_KEY_ERROR = 547;
    /** Inserts nothing when the reservation is not of the client (H4Y-192). */
    private static final String INSERT =
            "INSERT INTO feedback (customer_id, reservation_id, type, description, created_at) "
            + "OUTPUT INSERTED.id, INSERTED.created_at "
            + "SELECT ?, ?, ?, ?, SYSDATETIME() "
            + "WHERE ? IS NULL OR EXISTS (SELECT 1 FROM reservations WHERE id = ? AND customer_id = ?)";
    /** Inserts nothing when the card is not active, also when the check-out came after the login (H4Y-216). */
    private static final String INSERT_BY_CARD =
            "INSERT INTO feedback (customer_id, reservation_id, type, description, created_at) "
            + "SELECT r.customer_id, r.id, ?, ?, SYSDATETIME() "
            + "FROM access_cards a JOIN reservations r ON r.id = a.reservation_id "
            + "WHERE a.id = ? AND a.active = 1";
    private static final String SELECT =
            "SELECT f.id, f.type, f.description, f.created_at, c.id AS customer_id, "
            + "c.name AS customer_name, c.document_type, c.document, c.birth_date, c.phone, "
            + "c.nationality, c.email, c.tax_number, r.id AS reservation_id, rm.number AS room_number, "
            + "r.start_date, r.end_date, r.status AS reservation_status "
            + "FROM feedback f LEFT JOIN customers c ON c.id = f.customer_id "
            + "LEFT JOIN reservations r ON r.id = f.reservation_id "
            + "LEFT JOIN rooms rm ON rm.id = r.room_id ";
    private static final String NEWEST_FIRST = " ORDER BY f.created_at DESC, f.id DESC";
    private static final String SELECT_BY_TYPE = SELECT + "WHERE f.type = ?" + NEWEST_FIRST;
    private static final String SELECT_BY_RESERVATION = SELECT + "WHERE f.reservation_id = ?" + NEWEST_FIRST;

    private final Database database;

    /**
     * Creates the repository.
     *
     * @param database the database to use
     */
    public JdbcFeedbackRepository(Database database) {
        this.database = database;
    }

    /**
     * Inserts one row. The database gives the identifier and the date and time.
     *
     * @param client the saved client, or null if no client is known
     * @param reservation a reservation of the client, or null
     * @param type the feedback type
     * @param description the checked text
     * @return the saved feedback
     * @throws IllegalArgumentException if the client no longer exists (SQL error 547), or the
     *         reservation no longer exists or is not of the client (no row inserted)
     * @throws IllegalStateException if the database is not available
     */
    @Override
    public Feedback save(Client client, ClientReservation reservation, FeedbackType type,
            String description) {
        Long clientId = client == null ? null : client.getId();
        Long reservationId = reservation == null ? null : reservation.id();
        try (Connection connection = database.connect();
                PreparedStatement statement = connection.prepareStatement(INSERT)) {
            setId(statement, 1, clientId);
            setId(statement, 2, reservationId);
            statement.setString(3, type.databaseValue());
            statement.setString(4, description);
            setId(statement, 5, reservationId);
            setId(statement, 6, reservationId);
            setId(statement, 7, clientId);
            try (ResultSet row = statement.executeQuery()) {
                if (!row.next()) {
                    throw new IllegalArgumentException("A reserva já não existe ou não é deste cliente.");
                }
                return new Feedback(row.getLong("id"), client, reservation, type, description,
                        row.getTimestamp("created_at").toLocalDateTime());
            }
        } catch (SQLException error) {
            if (error.getErrorCode() == FOREIGN_KEY_ERROR) {
                throw new IllegalArgumentException(
                        "O cliente já não existe. Escolha outro cliente ou registe sem cliente.", error);
            }
            throw new IllegalStateException(Database.NOT_AVAILABLE, error);
        }
    }

    /**
     * Inserts one row with the reservation and the client of an active card (H4Y-216).
     *
     * @param cardId the card of the client
     * @param type the feedback type
     * @param description the checked text
     * @return true if one row was inserted, or false if the card is not active or has no reservation
     * @throws IllegalStateException if the database is not available
     */
    @Override
    public boolean saveByCard(long cardId, FeedbackType type, String description) {
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, INSERT_BY_CARD,
                        type.databaseValue(), description, cardId)) {
            return statement.executeUpdate() == 1;
        } catch (SQLException error) {
            throw new IllegalStateException(Database.NOT_AVAILABLE, error);
        }
    }

    private static void setId(PreparedStatement statement, int index, Long id) throws SQLException {
        if (id == null) {
            statement.setNull(index, Types.INTEGER);
        } else {
            statement.setLong(index, id);
        }
    }

    /**
     * Reads the rows of one type with their client and reservation, the newest first. A row without
     * a client or a reservation has a null client or reservation.
     *
     * @param type the feedback type of the page
     * @return the feedback, or an empty list
     * @throws IllegalStateException if the database is not available
     */
    @Override
    public List<Feedback> findByType(FeedbackType type) {
        return find(SELECT_BY_TYPE, type.databaseValue());
    }

    /**
     * Reads the rows of one reservation, suggestions and complaints, the newest first (H4Y-201).
     * Rows of other reservations are never read.
     *
     * @param reservationId the reservation of the card of the client
     * @return the feedback, or an empty list
     * @throws IllegalStateException if the database is not available
     */
    @Override
    public List<Feedback> findByReservation(long reservationId) {
        return find(SELECT_BY_RESERVATION, reservationId);
    }

    private List<Feedback> find(String sql, Object value) {
        try (Connection connection = database.connect();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, value);
            try (ResultSet rows = statement.executeQuery()) {
                List<Feedback> list = new ArrayList<>();
                while (rows.next()) {
                    list.add(new Feedback(rows.getLong("id"), clientOf(rows), reservationOf(rows),
                            FeedbackType.fromDatabase(rows.getString("type")), rows.getString("description"),
                            rows.getTimestamp("created_at").toLocalDateTime()));
                }
                return list;
            }
        } catch (SQLException error) {
            throw new IllegalStateException(Database.NOT_AVAILABLE, error);
        }
    }

    private static ClientReservation reservationOf(ResultSet row) throws SQLException {
        if (row.getObject("reservation_id") == null) {
            return null;
        }
        return new ClientReservation(row.getLong("reservation_id"), row.getInt("room_number"),
                row.getDate("start_date").toLocalDate(), row.getDate("end_date").toLocalDate(),
                ReservationStatus.fromDatabase(row.getString("reservation_status")));
    }

    private static Client clientOf(ResultSet row) throws SQLException {
        if (row.getObject("customer_id") == null) {
            return null;
        }
        Date birthDate = row.getDate("birth_date");
        return new Client(row.getLong("customer_id"), row.getString("customer_name"),
                DocumentType.fromDatabase(row.getString("document_type")), row.getString("document"),
                birthDate.toLocalDate(), row.getString("phone"), row.getString("nationality"),
                row.getString("email"), row.getString("tax_number"));
    }
}
