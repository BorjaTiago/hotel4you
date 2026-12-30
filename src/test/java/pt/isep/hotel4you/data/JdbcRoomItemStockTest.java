package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockUnit;
import pt.isep.hotel4you.domain.StockMovement;

/** Tests that a room item and its stock movement are saved in one transaction, without a real database. */
class JdbcRoomItemStockTest {

    private static final String HASH = "$2a$12$abcdefghijklmnopqrstuuAbCdEfGhIjKlMnOpQrStUvWxYz01234";
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 6, 10, 30);

    private final RecordingDatabase database = new RecordingDatabase();
    private final JdbcRoomRepository repository = new JdbcRoomRepository(database);
    private final StockItem towels = new StockItem(4L, "toalhas", StockUnit.UNIT, 20);
    private final Manager manager = new Manager(1L, "Rui Costa", "rui", HASH);

    @Test
    @Tag("H4Y-190-AC-1")
    void onSaveItem_saveRoomItemAndUseInOneTransaction_whenMovementIsUse() {
        repository.saveItem(7L, 4L, 2, movement(MovementType.USE, 2));

        assertEquals(List.of("begin", "merge", "stock", "movement", "commit", "close"), database.events);
        assertTrue(database.values.containsAll(List.of(-2, "use")));
    }

    @Test
    @Tag("H4Y-190-AC-3")
    void onSaveItem_addToStock_whenMovementIsEntry() {
        repository.saveItem(7L, 4L, 2, movement(MovementType.ENTRY, 3));

        assertEquals(List.of("begin", "merge", "stock", "movement", "commit", "close"), database.events);
        assertTrue(database.values.containsAll(List.of(3, "in")));
    }

    @Test
    @Tag("H4Y-190-AC-6")
    void onSaveItem_saveOnlyRoomItem_whenNoMovement() {
        repository.saveItem(7L, 4L, 2, null);

        assertEquals(List.of("begin", "merge", "commit", "close"), database.events);
    }

    @Test
    @Tag("H4Y-190-AC-5")
    void onSaveItem_throwNotEnoughStockAndRollback_whenStockCheckFails() {
        database.stockFailure = new SQLException("check", "23000", 547);

        assertThrows(NotEnoughStockException.class,
                () -> repository.saveItem(7L, 4L, 2, movement(MovementType.USE, 2)));

        assertFalse(database.events.contains("commit"));
        assertFalse(database.events.contains("movement"));
        assertTrue(database.events.contains("rollback"));
        assertEquals("close", database.events.getLast());
    }

    @Test
    @Tag("H4Y-190-AC-7")
    void onSaveItem_rollbackAndKeepCause_whenMovementInsertFails() {
        database.movementFailure = new SQLException("down", "08001", 100);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> repository.saveItem(7L, 4L, 2, movement(MovementType.USE, 2)));

        assertEquals(Database.NOT_AVAILABLE, error.getMessage());
        assertSame(database.movementFailure, error.getCause());
        assertFalse(database.events.contains("commit"));
        assertTrue(database.events.contains("rollback"));
        assertEquals("close", database.events.getLast());
    }

    @Test
    @Tag("H4Y-190-AC-4")
    void onDeleteItem_deleteRoomItemAndSaveEntryInOneTransaction_whenMovementIsEntry() {
        assertTrue(repository.deleteItem(7L, 4L, movement(MovementType.ENTRY, 2)));

        assertEquals(List.of("begin", "delete", "stock", "movement", "commit", "close"), database.events);
        assertTrue(database.values.containsAll(List.of(2, "in")));
    }

    @Test
    @Tag("H4Y-190-AC-4")
    void onDeleteItem_returnFalseAndRollback_whenForeignKeyRefuses() {
        database.deleteFailure = new SQLException("fk", "23000", 547);

        assertFalse(repository.deleteItem(7L, 4L, movement(MovementType.ENTRY, 2)));

        assertFalse(database.events.contains("stock"));
        assertFalse(database.events.contains("commit"));
        assertTrue(database.events.contains("rollback"));
        assertEquals("close", database.events.getLast());
    }

    @Test
    @Tag("H4Y-190-AC-4")
    void onDeleteItem_saveNoMovement_whenRoomItemIsAlreadyGone() {
        database.deletedRows = 0;

        assertTrue(repository.deleteItem(7L, 4L, movement(MovementType.ENTRY, 2)));

        assertEquals(List.of("begin", "delete", "commit", "close"), database.events);
    }

    @Test
    @Tag("H4Y-190-AC-7")
    void onDeleteItem_rollback_whenMovementInsertFails() {
        database.movementFailure = new SQLException("down", "08001", 100);

        assertThrows(IllegalStateException.class,
                () -> repository.deleteItem(7L, 4L, movement(MovementType.ENTRY, 2)));

        assertFalse(database.events.contains("commit"));
        assertTrue(database.events.contains("rollback"));
    }

    private StockMovement movement(MovementType type, int quantity) {
        return new StockMovement(towels, type, quantity, null, NOW, manager);
    }

    /** Records the JDBC calls of the room item statements and the stock movement statements. */
    private static class RecordingDatabase extends Database {
        private final List<String> events = new ArrayList<>();
        private final List<Object> values = new ArrayList<>();
        private SQLException stockFailure;
        private SQLException movementFailure;
        private SQLException deleteFailure;
        private int deletedRows = 1;

        RecordingDatabase() {
            super(null);
        }

        @Override
        public Connection connect() {
            return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[] {Connection.class}, (proxy, method, args) -> {
                        switch (method.getName()) {
                            case "setAutoCommit" -> {
                                if (!(Boolean) args[0]) {
                                    events.add("begin");
                                }
                            }
                            case "prepareStatement" -> {
                                return statement((String) args[0]);
                            }
                            case "commit", "rollback", "close" -> events.add(method.getName());
                            default -> { }
                        }
                        return null;
                    });
        }

        private PreparedStatement statement(String sql) {
            return (PreparedStatement) Proxy.newProxyInstance(PreparedStatement.class.getClassLoader(),
                    new Class<?>[] {PreparedStatement.class}, (proxy, method, args) -> {
                        if (method.getName().startsWith("set")) {
                            values.add(args[1]);
                        }
                        if (method.getName().equals("executeUpdate")) {
                            return run(sql.trim());
                        }
                        return null;
                    });
        }

        private int run(String sql) throws SQLException {
            if (sql.startsWith("MERGE room_items")) {
                events.add("merge");
            } else if (sql.startsWith("DELETE FROM room_items")) {
                events.add("delete");
                fail(deleteFailure);
                return deletedRows;
            } else if (sql.startsWith("UPDATE items")) {
                events.add("stock");
                fail(stockFailure);
            } else if (sql.startsWith("INSERT INTO stock_movements")) {
                events.add("movement");
                fail(movementFailure);
            } else {
                throw new AssertionError("Unexpected SQL: " + sql);
            }
            return 1;
        }

        private static void fail(SQLException error) throws SQLException {
            if (error != null) {
                throw error;
            }
        }
    }
}
