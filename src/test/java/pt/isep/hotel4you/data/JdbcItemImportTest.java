package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.User;

/** Tests that the supplier file import of the item repository saves all or nothing. */
class JdbcItemImportTest {

    /** A database whose SQL statements fail. It records the calls on the connection. */
    private static class FailingDatabase extends Database {

        private final List<String> calls = new ArrayList<>();

        FailingDatabase() {
            super(null);
        }

        @Override
        public Connection connect() {
            return (Connection) Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[] {Connection.class},
                    (proxy, method, args) -> {
                        calls.add(method.getName());
                        if (method.getName().equals("prepareStatement")) {
                            throw new SQLException("Table not found");
                        }
                        return null;
                    });
        }
    }

    private static StockImport towelDelivery() {
        User user = new Manager(1L, "Rui Costa", "rui", "hash");
        LocalDateTime now = LocalDateTime.of(2026, 11, 27, 10, 0);
        StockMovement entry = new StockMovement(new StockItem(null, "Toalha", "unidade", 0),
                MovementType.ENTRY, 40, null, now, user);
        return new StockImport(null, "Têxteis do Norte", now, StockFileFormat.XML, user,
                List.of(entry));
    }

    private static void assertSqlCause(IllegalStateException error) {
        assertEquals(Database.NOT_AVAILABLE, error.getMessage());
        assertInstanceOf(SQLException.class, error.getCause());
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onSaveImport_rollBackAndKeepSqlCause_whenSqlFails() {
        FailingDatabase database = new FailingDatabase();
        JdbcItemRepository repository = new JdbcItemRepository(database);

        assertSqlCause(assertThrows(IllegalStateException.class,
                () -> repository.saveImport(towelDelivery())));
        assertTrue(database.calls.contains("setAutoCommit"));
        assertTrue(database.calls.contains("rollback"));
        assertFalse(database.calls.contains("commit"));
    }

    @Test
    @Tag("H4Y-125-AC-4")
    void onFindImports_keepSqlCause_whenSqlFails() {
        JdbcItemRepository repository = new JdbcItemRepository(new FailingDatabase());

        assertSqlCause(assertThrows(IllegalStateException.class, repository::findImports));
    }
}
