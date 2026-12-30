package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import pt.isep.hotel4you.config.AppConfig;
import pt.isep.hotel4you.domain.Feedback;
import pt.isep.hotel4you.domain.FeedbackType;

/** Checks the feedback of a client card on a disposable SQL Server database with v30 (H4Y-216). */
@EnabledIfEnvironmentVariable(named = "H4Y_TEST_SQL_URL", matches = ".+")
class JdbcFeedbackByCardIntegrationTest {
    private final Database database = new Database(new AppConfig(
            System.getenv("H4Y_TEST_SQL_URL"), System.getenv("H4Y_TEST_SQL_USER"),
            System.getenv("H4Y_TEST_SQL_PASSWORD")));
    private final JdbcFeedbackRepository repository = new JdbcFeedbackRepository(database);

    @Test
    @Tag("H4Y-216-AC-1")
    @Tag("H4Y-216-AC-2")
    @Tag("H4Y-216-AC-5")
    @Tag("H4Y-216-AC-6")
    void onSaveByCard_linkBothTypesUntilCardIsInactive_whenCardHasReservation() throws SQLException {
        try (Connection connection = database.connect()) {
            assertTrue(connection.getCatalog().startsWith("hotel4you_test_"),
                    "Use a disposable SQL Server database named hotel4you_test_*.");
            connection.setAutoCommit(true);
            String key = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            long clientId = 0;
            long roomId = 0;
            long reservationId = 0;
            try {
                clientId = number(connection, """
                        INSERT INTO customers (name, document, document_type, birth_date, phone, nationality)
                        OUTPUT INSERTED.id VALUES ('Feedback test', ?, 'OTHER', '1990-01-01', '912345678', 'PT')
                        """, key);
                roomId = number(connection, """
                        INSERT INTO rooms (number, floor_id, room_type_id) OUTPUT INSERTED.id
                        SELECT 32001, f.id, t.id FROM floors f CROSS JOIN room_types t
                        WHERE f.number = 2 AND t.name = 'duplo'
                        """);
                reservationId = number(connection, """
                        INSERT INTO reservations (customer_id, room_id, start_date, end_date, created_by_user_id)
                        OUTPUT INSERTED.id SELECT ?, ?, '2026-12-01', '2026-12-04', id
                        FROM users WHERE username = 'rececionista'
                        """, clientId, roomId);
                long cardId = number(connection, """
                        INSERT INTO access_cards (card_number, reservation_id) OUTPUT INSERTED.id VALUES (?, ?)
                        """, key, reservationId);

                assertTrue(repository.saveByCard(cardId, FeedbackType.COMPLAINT, "Frio."));
                assertTrue(repository.saveByCard(cardId, FeedbackType.SUGGESTION, "Mais toalhas."));
                update(connection, "UPDATE access_cards SET active = 0 WHERE id = ?", cardId);
                assertFalse(repository.saveByCard(cardId, FeedbackType.COMPLAINT, "Depois do check-out."));

                List<Feedback> list = repository.findByReservation(reservationId);
                assertEquals(List.of("Mais toalhas.", "Frio."),
                        list.stream().map(Feedback::getDescription).toList());
                for (Feedback feedback : list) {
                    assertEquals(clientId, feedback.getClient().getId());
                    assertEquals(reservationId, feedback.getReservation().id());
                }
            } finally {
                update(connection, "DELETE FROM feedback WHERE reservation_id = ?", reservationId);
                update(connection, "DELETE FROM access_cards WHERE reservation_id = ?", reservationId);
                update(connection, "DELETE FROM reservations WHERE id = ?", reservationId);
                update(connection, "DELETE FROM rooms WHERE id = ?", roomId);
                update(connection, "DELETE FROM customers WHERE id = ?", clientId);
            }
        }
    }

    private static long number(Connection connection, String sql, Object... values) throws SQLException {
        try (var statement = Database.prepare(connection, sql, values);
                ResultSet rows = statement.executeQuery()) {
            if (!rows.next()) {
                throw new SQLException("Missing SQL test fixture.");
            }
            return rows.getLong(1);
        }
    }

    private static void update(Connection connection, String sql, Object... values) throws SQLException {
        try (var statement = Database.prepare(connection, sql, values)) {
            statement.executeUpdate();
        }
    }
}
