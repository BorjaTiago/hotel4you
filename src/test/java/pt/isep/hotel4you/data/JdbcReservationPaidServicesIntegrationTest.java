package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import pt.isep.hotel4you.config.AppConfig;
import pt.isep.hotel4you.data.ReservationExtrasRepository.EditResult;
import pt.isep.hotel4you.domain.ExtraService;
import pt.isep.hotel4you.domain.ExtraType;
import pt.isep.hotel4you.domain.Receptionist;
import pt.isep.hotel4you.domain.ReservationExtra;
import pt.isep.hotel4you.domain.ReservationSummary;
import pt.isep.hotel4you.domain.RoomServiceType;
import pt.isep.hotel4you.service.ReservationPriceService;

/** Uses a migrated, disposable SQL Server database to check the paid service queries. */
@EnabledIfEnvironmentVariable(named = "H4Y_TEST_SQL_URL", matches = ".+")
class JdbcReservationPaidServicesIntegrationTest {
    private final Database database = new Database(new AppConfig(
            System.getenv("H4Y_TEST_SQL_URL"), System.getenv("H4Y_TEST_SQL_USER"),
            System.getenv("H4Y_TEST_SQL_PASSWORD")));
    private final JdbcReservationExtrasRepository repository = new JdbcReservationExtrasRepository(database);

    @Test
    @Tag("H4Y-108-AC-1")
    @Tag("H4Y-108-AC-2")
    void onEditPaidServices_keepTimedRequests_whenTheSameCatalogueEntryIsIncluded() throws SQLException {
        try (Connection connection = database.connect()) {
            Fixture fixture = seed(connection);
            try {
                long reservationId = fixture.reservationId();
                long spaId = fixture.spaId();
                var spa = new ExtraService(spaId, "Spa", ExtraType.PAID_SERVICE, new BigDecimal("40.00"));

                assertTrue(repository.findByReservation(reservationId, ExtraType.PAID_SERVICE).isEmpty());
                assertEquals(EditResult.ACCEPTED, repository.add(reservationId, spa, null));
                assertEquals(List.of(new ReservationExtra(spaId, "Spa", new BigDecimal("40.00"))),
                        repository.findByReservation(reservationId, ExtraType.PAID_SERVICE));
                assertTrue(repository.remove(reservationId, spaId, ExtraType.PAID_SERVICE, false));
                assertTrue(repository.findByReservation(reservationId, ExtraType.PAID_SERVICE).isEmpty());
                assertEquals(1L, number(connection, """
                        SELECT COUNT(*) FROM reservation_services
                        WHERE reservation_id = ? AND extra_price_id = ? AND used_at IS NOT NULL
                        """, reservationId, spaId));
            } finally {
                deleteFixture(connection, fixture);
            }
        }
    }

    @Test
    @Tag("H4Y-200-AC-1")
    void onAddExtra_storeBothCharges_whenTheSameCatalogueEntryIsAddedBeforeAndAfterCheckIn() throws SQLException {
        var reservations = new JdbcReservationRepository(database);
        try (Connection connection = database.connect()) {
            Fixture fixture = seed(connection);
            try {
                var drinks = new ExtraService(number(connection,
                        "SELECT id FROM extra_prices WHERE name = N'Bebidas'"),
                        "Bebidas", ExtraType.ROOM_EXTRA, new BigDecimal("7.00"));
                var spa = new ExtraService(fixture.spaId(), "Spa", ExtraType.PAID_SERVICE, new BigDecimal("40.00"));
                long id = fixture.reservationId();
                assertEquals(EditResult.ACCEPTED, repository.add(id, drinks, null));
                assertEquals(EditResult.ACCEPTED, repository.add(id, spa, null));
                assertTrue(reservations.checkIn(id));
                assertEquals(EditResult.ACCEPTED, repository.add(id, drinks, null));
                assertEquals(EditResult.ACCEPTED, repository.add(id, spa, null));

                for (ExtraService extra : List.of(drinks, spa)) {
                    assertEquals(List.of(
                            new ReservationExtra(extra.getId(), extra.getName(), extra.getPrice(), false),
                            new ReservationExtra(extra.getId(), extra.getName(), extra.getPrice(), true)),
                            repository.findByReservation(id, extra.getType()));
                    assertTrue(repository.remove(id, extra.getId(), extra.getType(), true));
                    assertEquals(List.of(new ReservationExtra(extra.getId(), extra.getName(), extra.getPrice())),
                            repository.findByReservation(id, extra.getType()));
                }
            } finally {
                deleteFixture(connection, fixture);
            }
        }
    }

    @Test
    @Tag("H4Y-200-AC-6")
    @Tag("H4Y-200-AC-7")
    @Tag("H4Y-200-AC-8")
    void onListActive_matchPriceDetailsAfterEachEdit_whenChargesHaveDifferentFrequencies() throws SQLException {
        var reservations = new JdbcReservationRepository(database);
        var prices = new ReservationPriceService(reservations, new JdbcRoomRepository(database),
                new JdbcRoomTypeRepository(database), repository);
        var actor = new Receptionist(1L, "Reception", "reception", "hash");
        try (Connection connection = database.connect()) {
            assertTrue(connection.getCatalog().startsWith("hotel4you_test_"),
                    "Use a disposable SQL Server database named hotel4you_test_*.");
            String type = "test_" + UUID.randomUUID().toString().substring(0, 12);
            long typeId = number(connection, """
                    INSERT INTO room_types (name, capacity, base_price) OUTPUT INSERTED.id VALUES (?, 2, 80.00)
                    """, type);
            try {
                Fixture fixture = seed(connection, type);
                try {
                    long id = fixture.reservationId();
                    var sea = new ExtraService(number(connection, "SELECT id FROM extra_prices WHERE name = 'Vista mar'"),
                            "Vista mar", ExtraType.ROOM_EXTRA, new BigDecimal("15.00"));
                    var mountain = new ExtraService(number(connection,
                            "SELECT id FROM extra_prices WHERE name = 'Vista montanha'"),
                            "Vista montanha", ExtraType.ROOM_EXTRA, new BigDecimal("15.00"));
                    var spa = new ExtraService(fixture.spaId(), "Spa", ExtraType.PAID_SERVICE, new BigDecimal("40.00"));

                    assertEquals(new BigDecimal("250.00"), active(reservations, id).totalPrice());
                    assertEquals(EditResult.ACCEPTED, repository.add(id, sea, mountain.getId()));
                    assertEquals(new BigDecimal("295.00"), active(reservations, id).totalPrice());
                    assertTrue(reservations.checkIn(id));
                    assertEquals(EditResult.ACCEPTED, repository.add(id, mountain, sea.getId()));
                    assertEquals(List.of(new ReservationExtra(mountain.getId(), mountain.getName(), mountain.getPrice())),
                            repository.findByReservation(id, ExtraType.ROOM_EXTRA));
                    assertEquals(new BigDecimal("295.00"), active(reservations, id).totalPrice());
                    assertEquals(EditResult.ACCEPTED, repository.add(id, sea, mountain.getId()));
                    assertEquals(EditResult.ACCEPTED, repository.add(id, spa, null));
                    assertEquals(EditResult.ALREADY_INCLUDED, repository.add(id, spa, null));
                    assertEquals(new BigDecimal("335.00"), active(reservations, id).totalPrice());
                    assertEquals(prices.quote(id, actor).total(), active(reservations, id).totalPrice());
                    assertTrue(repository.remove(id, sea.getId(), ExtraType.ROOM_EXTRA, false));
                    assertEquals(new BigDecimal("290.00"), active(reservations, id).totalPrice());
                    assertTrue(repository.remove(id, spa.getId(), ExtraType.PAID_SERVICE, true));
                    assertEquals(new BigDecimal("250.00"), active(reservations, id).totalPrice());

                    update(connection, "UPDATE room_types SET base_price = NULL WHERE id = ?", typeId);
                    assertNull(active(reservations, id).totalPrice());
                    assertNull(prices.quote(id, actor).total());
                    assertTrue(reservations.checkOut(id));
                    assertEquals(EditResult.INACTIVE, repository.add(id, spa, null));
                    assertFalse(repository.remove(id, spa.getId(), ExtraType.PAID_SERVICE, true));
                } finally {
                    deleteFixture(connection, fixture);
                }
            } finally {
                update(connection, "DELETE FROM room_types WHERE id = ?", typeId);
            }
        }
    }

    private static ReservationSummary active(JdbcReservationRepository reservations, long id) {
        return reservations.findActive().stream().filter(row -> row.id() == id).findFirst().orElseThrow();
    }

    @Test
    @Tag("H4Y-215-AC-1")
    @Tag("H4Y-215-AC-7")
    void onPreviewCheckout_matchListTotal_whenBillIncludesAProductAndRoomService() throws SQLException {
        var reservations = new JdbcReservationRepository(database);
        var pricing = new ReservationPriceService(reservations, new JdbcRoomRepository(database),
                new JdbcRoomTypeRepository(database), repository);
        var actor = new Receptionist(1L, "Reception", "reception", "hash");
        try (Connection connection = database.connect()) {
            assertTrue(connection.getCatalog().startsWith("hotel4you_test_"),
                    "Use a disposable SQL Server database named hotel4you_test_*.");
            String type = "test_" + UUID.randomUUID().toString().substring(0, 12);
            long typeId = number(connection, """
                    INSERT INTO room_types (name, capacity, base_price) OUTPUT INSERTED.id VALUES (?, 2, 80.00)
                    """, type);
            Fixture fixture = seed(connection, type);
            long itemId = number(connection, """
                    INSERT INTO items (name, unit) OUTPUT INSERTED.id VALUES (?, 'Unit')
                    """, "Bill test " + UUID.randomUUID());
            try {
                long reservationId = fixture.reservationId();
                assertTrue(reservations.checkIn(reservationId));
                update(connection, """
                        INSERT INTO stock_movements (item_id, type, quantity, moved_at, user_id,
                            reservation_id, charged_unit_price, charged_vat_percent, charged_vat_amount)
                        SELECT ?, 'use', 2, SYSDATETIME(), created_by_user_id, id, 2.50, 23, 1.15
                        FROM reservations WHERE id = ?
                        """, itemId, reservationId);

                var bill = pricing.previewCheckout(reservationId, actor);
                assertEquals(new BigDecimal("10.00"), bill.roomServiceCharges());
                assertEquals(new BigDecimal("6.15"), bill.stockCharges().getFirst().total());
                assertEquals(new BigDecimal("256.15"), bill.total());
                assertEquals(bill.total(), active(reservations, reservationId).totalPrice());
            } finally {
                update(connection, "DELETE FROM stock_movements WHERE item_id = ?", itemId);
                update(connection, "DELETE FROM items WHERE id = ?", itemId);
                deleteFixture(connection, fixture);
                update(connection, "DELETE FROM room_types WHERE id = ?", typeId);
            }
        }
    }

    @Test
    @Tag("H4Y-214-AC-1")
    @Tag("H4Y-214-AC-2")
    @Tag("H4Y-214-AC-3")
    @Tag("H4Y-214-AC-4")
    @Tag("H4Y-214-AC-5")
    void onRegisterRoomService_chargeEachRequestOnce_whenStayHasThreeNights() throws SQLException {
        var reservations = new JdbcReservationRepository(database);
        var requests = new JdbcRoomServiceRequestRepository(database);
        var prices = new ReservationPriceService(reservations, new JdbcRoomRepository(database),
                new JdbcRoomTypeRepository(database), repository);
        var actor = new Receptionist(1L, "Reception", "reception", "hash");
        try (Connection connection = database.connect()) {
            assertTrue(connection.getCatalog().startsWith("hotel4you_test_"),
                    "Use a disposable SQL Server database named hotel4you_test_*.");
            String suffix = UUID.randomUUID().toString().substring(0, 12);
            var service = new RoomServiceType("Service " + suffix);
            long serviceId = number(connection, """
                    INSERT INTO extra_prices (name, type, price) OUTPUT INSERTED.id VALUES (?, 'ROOM_SERVICE', 4.50)
                    """, service.catalogueName());
            long typeId = number(connection, """
                    INSERT INTO room_types (name, capacity, base_price) OUTPUT INSERTED.id VALUES (?, 2, 80.00)
                    """, "test_" + suffix);
            Fixture fixture = seed(connection, "test_" + suffix);
            try {
                long id = fixture.reservationId();
                assertTrue(requests.save(32000, service).isEmpty());
                assertEquals(new BigDecimal("250.00"), active(reservations, id).totalPrice());

                assertTrue(reservations.checkIn(id));
                assertTrue(requests.save(32000, service).isPresent());
                assertEquals(new BigDecimal("254.50"), active(reservations, id).totalPrice());
                assertEquals(new BigDecimal("254.50"), prices.quote(id, actor).total());
                assertEquals(List.of(
                        new ReservationExtra(fixture.spaId(), "Spa", new BigDecimal("10.00"), true),
                        new ReservationExtra(serviceId, service.catalogueName(), new BigDecimal("4.50"), true)),
                        repository.findByReservation(id, ExtraType.ROOM_SERVICE));

                update(connection, "UPDATE extra_prices SET price = NULL WHERE id = ?", serviceId);
                assertThrows(IllegalStateException.class, () -> requests.save(32000, service));
                assertEquals(new BigDecimal("254.50"), active(reservations, id).totalPrice());
            } finally {
                deleteFixture(connection, fixture);
                update(connection, "DELETE FROM room_types WHERE id = ?", typeId);
                update(connection, "DELETE FROM extra_prices WHERE id = ?", serviceId);
            }
        }
    }

    private static Fixture seed(Connection connection) throws SQLException {
        return seed(connection, "duplo");
    }

    private static Fixture seed(Connection connection, String type) throws SQLException {
        try (var statement = connection.createStatement();
                ResultSet rows = statement.executeQuery("SELECT DB_NAME()")) {
            assertTrue(rows.next());
            assertTrue(rows.getString(1).startsWith("hotel4you_test_"),
                    "Use a disposable SQL Server database named hotel4you_test_*.");
        }
        long spaId = number(connection, "SELECT id FROM extra_prices WHERE name = 'Spa'");
        connection.setAutoCommit(false);
        try {
            String document = UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            long clientId = number(connection, """
                    INSERT INTO customers (name, document, document_type, birth_date, phone, nationality)
                    OUTPUT INSERTED.id VALUES ('Paid service test', ?, 'OTHER', '1990-01-01', '912345678', 'PT')
                    """, document);
            long roomId = number(connection, """
                    INSERT INTO rooms (number, floor_id, room_type_id) OUTPUT INSERTED.id
                    SELECT 32000, f.id, t.id FROM floors f CROSS JOIN room_types t
                    WHERE f.number = 2 AND t.name = ?
                    """, type);
            long reservationId = number(connection, """
                    INSERT INTO reservations (customer_id, room_id, start_date, end_date, created_by_user_id)
                    OUTPUT INSERTED.id SELECT ?, ?, '2026-12-01', '2026-12-04', id
                    FROM users WHERE username = 'rececionista'
                    """, clientId, roomId);
            update(connection, """
                    INSERT INTO reservation_services (reservation_id, extra_price_id, unit_price, used_at)
                    VALUES (?, ?, 10.00, SYSDATETIME())
                    """, reservationId, spaId);
            connection.commit();
            return new Fixture(reservationId, spaId, clientId, roomId);
        } catch (SQLException | RuntimeException error) {
            connection.rollback();
            throw error;
        } finally {
            connection.setAutoCommit(true);
        }
    }

    private static void deleteFixture(Connection connection, Fixture fixture) throws SQLException {
        update(connection, "DELETE FROM reservation_extras WHERE reservation_id = ?", fixture.reservationId());
        update(connection, "DELETE FROM reservation_services WHERE reservation_id = ?", fixture.reservationId());
        update(connection, "DELETE FROM reservations WHERE id = ?", fixture.reservationId());
        update(connection, "DELETE FROM rooms WHERE id = ?", fixture.roomId());
        update(connection, "DELETE FROM customers WHERE id = ?", fixture.clientId());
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

    private record Fixture(long reservationId, long spaId, long clientId, long roomId) {
    }
}
