package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import pt.isep.hotel4you.config.AppConfig;

/** Checks the optional reservation link on stock uses in SQL Server. */
@EnabledIfEnvironmentVariable(named = "H4Y_TEST_SQL_URL", matches = ".+")
class JdbcStockConsumptionMigrationIntegrationTest {
    private Connection connection;
    private long userId;
    private long itemId;

    @BeforeEach
    void setUp() throws SQLException {
        var database = new Database(new AppConfig(System.getenv("H4Y_TEST_SQL_URL"),
                System.getenv("H4Y_TEST_SQL_USER"), System.getenv("H4Y_TEST_SQL_PASSWORD")));
        connection = database.connect();
        assertTrue(connection.getCatalog().startsWith("hotel4you_test_"),
                "Use a disposable SQL Server database named hotel4you_test_*.");
        connection.setAutoCommit(false);
        userId = number("SELECT id FROM users WHERE username = 'rececionista'");
        itemId = number("INSERT INTO items (name, unit) OUTPUT INSERTED.id VALUES (?, 'Unit')",
                "Stock consumption test " + UUID.randomUUID());
    }

    @Test
    @Tag("H4Y-213-AC-4")
    void onSaveMovement_rejectCharge_whenTheVatSnapshotIsMissing() throws SQLException {
        long reservationId = createReservation();
        try (var statement = Database.prepare(connection, """
                INSERT INTO stock_movements (item_id, type, quantity, moved_at, user_id,
                    reservation_id, charged_unit_price)
                VALUES (?, 'use', 1, SYSDATETIME(), ?, ?, 2.50)
                """, itemId, userId, reservationId)) {
            assertEquals(547, assertThrows(SQLException.class, statement::executeUpdate).getErrorCode());
        }
    }

    @AfterEach
    void rollBack() throws SQLException {
        if (connection != null) {
            try (Connection testConnection = connection) {
                if (!testConnection.getAutoCommit()) {
                    testConnection.rollback();
                }
            }
        }
    }

    @Test
    @Tag("H4Y-213-AC-1")
    void onSaveMovement_linkMultipleUses_whenTheReservationExists() throws SQLException {
        long reservationId = createReservation();
        saveLinkedMovement("use", null, reservationId);
        saveLinkedMovement("use", null, reservationId);

        assertEquals(2, number("SELECT COUNT(*) FROM stock_movements WHERE reservation_id = ?", reservationId));
    }

    @Test
    @Tag("H4Y-213-AC-1")
    void onSaveMovement_rejectLink_whenReservationIsMissingOrMovementIsNotUse() throws SQLException {
        long reservationId = createReservation();

        assertEquals(547, assertThrows(SQLException.class,
                () -> saveLinkedMovement("use", null, -1)).getErrorCode());
        assertEquals(547, assertThrows(SQLException.class,
                () -> saveLinkedMovement("in", null, reservationId)).getErrorCode());
        assertEquals(547, assertThrows(SQLException.class,
                () -> saveLinkedMovement("out", "loss", reservationId)).getErrorCode());
        assertEquals(0, number("SELECT COUNT(*) FROM stock_movements WHERE item_id = ?", itemId));
    }

    @Test
    @Tag("H4Y-213-AC-6")
    void onSaveMovement_leaveReservationEmpty_whenUseHasNoRoom() throws SQLException {
        long id = number("""
                INSERT INTO stock_movements (item_id, type, quantity, moved_at, user_id)
                OUTPUT INSERTED.id VALUES (?, 'use', 1, SYSDATETIME(), ?)
                """, itemId, userId);

        try (var statement = Database.prepare(connection,
                "SELECT reservation_id FROM stock_movements WHERE id = ?", id);
                var row = statement.executeQuery()) {
            assertTrue(row.next());
            assertNull(row.getObject(1));
        }
    }

    private long createReservation() throws SQLException {
        String document = UUID.randomUUID().toString().substring(0, 12);
        long customerId = number("""
                INSERT INTO customers (name, document, document_type, birth_date, phone, nationality)
                OUTPUT INSERTED.id VALUES ('Stock consumption test', ?, 'OTHER', '1990-01-01', '912345678', 'PT')
                """, document);
        long roomId = number("""
                INSERT INTO rooms (number, floor_id, room_type_id) OUTPUT INSERTED.id
                SELECT 32001, f.id, t.id FROM floors f CROSS JOIN room_types t
                WHERE f.number = 2 AND t.name = 'duplo'
                """);
        return number("""
                INSERT INTO reservations (customer_id, room_id, start_date, end_date, status, checked_in_at,
                    created_by_user_id)
                OUTPUT INSERTED.id VALUES (?, ?, '2026-12-01', '2026-12-04', 'checked_in', '2026-12-01', ?)
                """, customerId, roomId, userId);
    }

    private void saveLinkedMovement(String type, String exitReason, long reservationId) throws SQLException {
        try (var statement = Database.prepare(connection, """
                INSERT INTO stock_movements (item_id, type, quantity, moved_at, user_id, exit_reason,
                    reservation_id, charged_unit_price, charged_vat_percent, charged_vat_amount)
                VALUES (?, ?, 1, SYSDATETIME(), ?, ?, ?, 2.50, 23, 0.58)
                """, itemId, type, userId, exitReason, reservationId)) {
            statement.executeUpdate();
        }
    }

    private long number(String sql, Object... values) throws SQLException {
        try (var statement = Database.prepare(connection, sql, values); var row = statement.executeQuery()) {
            assertTrue(row.next(), "Expected an SQL test fixture row.");
            return row.getLong(1);
        }
    }
}
