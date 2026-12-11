package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import pt.isep.hotel4you.config.AppConfig;
import pt.isep.hotel4you.domain.ExtraType;
import pt.isep.hotel4you.domain.RoomServiceType;

/** Checks the room service catalogue on a disposable SQL Server database with v24. */
@EnabledIfEnvironmentVariable(named = "H4Y_TEST_SQL_URL", matches = ".+")
class JdbcRoomServiceCatalogueIntegrationTest {
    private final Database database = new Database(new AppConfig(
            System.getenv("H4Y_TEST_SQL_URL"), System.getenv("H4Y_TEST_SQL_USER"),
            System.getenv("H4Y_TEST_SQL_PASSWORD")));

    @Test
    @Tag("H4Y-191-AC-1")
    @Tag("H4Y-191-AC-2")
    @Tag("H4Y-191-AC-4")
    void onInsertRoomService_listNewTypeWithInitialTypes_whenCatalogueHasV24() throws SQLException {
        var prices = new JdbcExtraPriceRepository(database);
        var requests = new JdbcRoomServiceRequestRepository(database);
        String name = "Serviço de teste " + UUID.randomUUID();
        BigDecimal price = new BigDecimal("7.50");

        try (var connection = database.connect()) {
            assertTrue(connection.getCatalog().startsWith("hotel4you_test_"),
                    "Use a disposable SQL Server database named hotel4you_test_*.");
            try {
                assertTrue(prices.insertRoomService(name, price));
                assertFalse(prices.insertRoomService(name, new BigDecimal("99.00")));

                var saved = prices.findAll().stream()
                        .filter(entry -> name.equals(entry.getName())).findFirst().orElseThrow();
                assertEquals(ExtraType.ROOM_SERVICE, saved.getType());
                assertEquals(price, saved.getPrice());

                var types = requests.findServiceTypes();
                assertEquals(List.of(RoomServiceType.FOOD, RoomServiceType.DRINK, RoomServiceType.LAUNDRY),
                        types.subList(0, 3));
                assertTrue(types.contains(new RoomServiceType(name)));
                assertFalse(types.contains(new RoomServiceType("Spa")));
                assertFalse(types.contains(new RoomServiceType("Vista mar")));
            } finally {
                try (var statement = Database.prepare(connection,
                        "DELETE FROM extra_prices WHERE name = ? AND type = 'ROOM_SERVICE'", name)) {
                    statement.executeUpdate();
                }
            }
        }
    }
}
