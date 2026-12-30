package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockUnit;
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

    /** A database that answers the lookups of an import from a script and records the SQL. */
    private static class ScriptedDatabase extends Database {

        private static final Map<String, Object> ITEM_ROW = Map.of("id", 5L, "name", "Toalha",
                "unit", "unidade", "stock_quantity", 10);

        private static final LocalDateTime LOADED_AT = LocalDateTime.of(2026, 12, 14, 10, 0);

        private static final Map<String, Object> IMPORT_ROW = Map.ofEntries(
                Map.entry("id", 7L), Map.entry("loaded_at", LOADED_AT),
                Map.entry("supplier_name", "Catering"),
                Map.entry("supplier_party_id", "964070328"), Map.entry("file_format", "json"),
                Map.entry("user_id", 1L), Map.entry("user_name", "Rui Costa"),
                Map.entry("username", "rui"), Map.entry("password_hash", "hash"),
                Map.entry("role", "MANAGER"), Map.entry("quantity", 40),
                Map.entry("moved_at", LOADED_AT), Map.entry("item_id", 5L),
                Map.entry("item_name", "Toalha"), Map.entry("unit", "unidade"),
                Map.entry("stock_quantity", 10));

        private final List<String> statements = new ArrayList<>();
        private final List<Object> bound = new ArrayList<>();
        private final boolean linkFound;
        private final boolean nameFound;

        ScriptedDatabase(boolean linkFound, boolean nameFound) {
            super(null);
            this.linkFound = linkFound;
            this.nameFound = nameFound;
        }

        @Override
        public Connection connect() {
            return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[] {Connection.class}, (proxy, method, args) -> {
                        if (method.getName().equals("prepareStatement")) {
                            String sql = args[0].toString();
                            statements.add(sql);
                            return statement(sql);
                        }
                        return null;
                    });
        }

        private PreparedStatement statement(String sql) {
            return (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class<?>[] {PreparedStatement.class}, (proxy, method, args) ->
                            switch (method.getName()) {
                                case "executeQuery" -> rows(answer(sql));
                                case "executeUpdate" -> 1;
                                case "setString" -> {
                                    bound.add(args[1]);
                                    yield null;
                                }
                                default -> null;
                            });
        }

        private Map<String, Object> answer(String sql) {
            if (sql.contains("INSERT INTO stock_imports")) {
                return Map.of("id", 7L);
            }
            if (sql.contains("FROM stock_imports i")) {
                return IMPORT_ROW;
            }
            if (sql.contains("INSERT INTO items")) {
                return Map.of("id", 9L);
            }
            if (sql.contains("supplier_item_links l") && linkFound) {
                return ITEM_ROW;
            }
            if (sql.contains("UPPER(name)") && nameFound) {
                return ITEM_ROW;
            }
            return null;
        }

        private static ResultSet rows(Map<String, Object> row) {
            boolean[] read = {false};
            return (ResultSet) Proxy.newProxyInstance(ResultSet.class.getClassLoader(),
                    new Class<?>[] {ResultSet.class}, (proxy, method, args) ->
                            switch (method.getName()) {
                                case "next" -> row != null && !read[0] && (read[0] = true);
                                case "getLong" -> row.get(args[0]);
                                case "getString" -> row.get(args[0]);
                                case "getInt" -> row.get(args[0]);
                                case "getObject" -> row.get(args[0]);
                                case "wasNull" -> false;
                                default -> null;
                            });
        }

        private int indexOf(String text) {
            for (int i = 0; i < statements.size(); i++) {
                if (statements.get(i).contains(text)) {
                    return i;
                }
            }
            return -1;
        }
    }

    private static StockImport linkedDelivery(String partyId, String code) {
        User user = new Manager(1L, "Rui Costa", "rui", "hash");
        LocalDateTime now = LocalDateTime.of(2026, 12, 14, 10, 0);
        StockMovement entry = new StockMovement(new StockItem(null, "Toalha", StockUnit.UNIT, 0),
                MovementType.ENTRY, 40, null, now, user, code);
        return new StockImport(null, "Têxteis do Norte", partyId, now, StockFileFormat.XML, user,
                List.of(entry));
    }

    private static void assertLinkInserted(ScriptedDatabase database) {
        assertNotNull(database.statements);
        assertTrue(database.indexOf("INSERT INTO supplier_item_links") >= 0);
        assertTrue(database.statements.stream().noneMatch(sql -> sql.contains("INSERT")
                && sql.contains("supplier_item_links") && !sql.contains("IF NOT EXISTS")));
    }

    @Test
    @Tag("H4Y-195-AC-4")
    void onSaveImport_useLinkedItemAndSkipNameLookup_whenLinkExists() {
        ScriptedDatabase database = new ScriptedDatabase(true, true);

        new JdbcItemRepository(database).saveImport(linkedDelivery("P1", "A-1"));

        assertEquals(-1, database.indexOf("UPPER(name)"));
        assertEquals(-1, database.indexOf("INSERT INTO items"));
        assertLinkInserted(database);
    }

    @Test
    @Tag("H4Y-195-AC-5")
    void onSaveImport_findByNameWithoutCaseAndLink_whenNoLinkExists() {
        ScriptedDatabase database = new ScriptedDatabase(false, true);

        new JdbcItemRepository(database).saveImport(linkedDelivery("P1", "A-1"));

        assertTrue(database.indexOf("supplier_item_links l") < database.indexOf("UPPER(name)"));
        assertTrue(database.statements.get(database.indexOf("UPPER(name)")).contains("ORDER BY id"));
        assertEquals(-1, database.indexOf("INSERT INTO items"));
        assertLinkInserted(database);
    }

    @Test
    @Tag("H4Y-195-AC-3")
    void onSaveImport_createItemAndLink_whenNeitherLinkNorNameExists() {
        ScriptedDatabase database = new ScriptedDatabase(false, false);

        new JdbcItemRepository(database).saveImport(linkedDelivery("P1", "A-1"));

        assertTrue(database.indexOf("UPPER(name)") < database.indexOf("INSERT INTO items"));
        assertTrue(database.indexOf("INSERT INTO items") < database.indexOf("IF NOT EXISTS"));
    }

    @Test
    @Tag("H4Y-195-AC-6")
    void onSaveImport_skipLinkStatements_whenPartyOrCodeIsBlank() {
        ScriptedDatabase database = new ScriptedDatabase(true, true);

        new JdbcItemRepository(database).saveImport(linkedDelivery("", "A-1"));
        new JdbcItemRepository(database).saveImport(linkedDelivery("P1", " "));

        assertEquals(-1, database.indexOf("supplier_item_links"));
    }

    @Test
    @Tag("H4Y-195-AC-6")
    void onFindBySupplierItem_keepSqlCause_whenSqlFails() {
        JdbcItemRepository repository = new JdbcItemRepository(new FailingDatabase());

        assertSqlCause(assertThrows(IllegalStateException.class,
                () -> repository.findBySupplierItem("P1", "A-1")));
    }

    private static StockImport towelDelivery() {
        User user = new Manager(1L, "Rui Costa", "rui", "hash");
        LocalDateTime now = LocalDateTime.of(2026, 11, 27, 10, 0);
        StockMovement entry = new StockMovement(new StockItem(null, "Toalha", StockUnit.UNIT, 0),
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
    @Tag("H4Y-203-AC-1")
    void onSaveImport_saveSupplierPartyId_whenImportHasPartyId() {
        ScriptedDatabase database = new ScriptedDatabase(true, true);

        new JdbcItemRepository(database).saveImport(linkedDelivery("964070328", "A-1"));

        String insert = database.statements.get(database.indexOf("INSERT INTO stock_imports"));
        assertTrue(insert.contains("supplier_party_id"));
        assertTrue(database.bound.contains("964070328"));
    }

    @Test
    @Tag("H4Y-203-AC-1")
    void onFindImports_readSupplierPartyId_whenImportHasPartyId() {
        ScriptedDatabase database = new ScriptedDatabase(false, false);

        List<StockImport> imports = new JdbcItemRepository(database).findImports();

        assertTrue(database.statements.get(0).contains("i.supplier_party_id"));
        assertEquals(1, imports.size());
        assertEquals("964070328", imports.get(0).getSupplierPartyId());
        assertEquals("964070328", imports.get(0).getSupplierKey());
    }

    @Test
    @Tag("H4Y-125-AC-4")
    void onFindImports_keepSqlCause_whenSqlFails() {
        JdbcItemRepository repository = new JdbcItemRepository(new FailingDatabase());

        assertSqlCause(assertThrows(IllegalStateException.class, repository::findImports));
    }
}
