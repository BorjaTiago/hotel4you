package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks how the JDBC repository reports errors from SQL Server. */
class JdbcExtraPriceRepositoryTest {
    @Test
    @Tag("H4Y-191-AC-1")
    void onInsertRoomService_reportMissingMigration_whenTypeConstraintRejectsInsert() {
        SQLException failure = new SQLException("CHECK constraint \"ck_extra_prices_type\".", "23000", 547);
        JdbcExtraPriceRepository repository = repositoryWithInsertFailure(failure);

        var error = assertThrows(IllegalStateException.class,
                () -> repository.insertRoomService("Engomar camisa", BigDecimal.TEN));

        assertEquals("Falta aplicar a migração v24 para criar serviços de quarto.", error.getMessage());
        assertSame(failure, error.getCause());
    }

    @Test
    @Tag("H4Y-191-AC-1")
    void onInsertRoomService_keepDatabaseError_whenOtherCheckConstraintRejectsInsert() {
        SQLException failure = new SQLException("CHECK constraint \"ck_extra_prices_price\".", "23000", 547);
        JdbcExtraPriceRepository repository = repositoryWithInsertFailure(failure);

        var error = assertThrows(IllegalStateException.class,
                () -> repository.insertRoomService("Engomar camisa", BigDecimal.TEN));

        assertEquals(Database.NOT_AVAILABLE, error.getMessage());
        assertSame(failure, error.getCause());
    }

    private static JdbcExtraPriceRepository repositoryWithInsertFailure(SQLException failure) {
        Database database = new Database(null) {
            @Override
            public Connection connect() {
                var statement = (PreparedStatement) Proxy.newProxyInstance(
                        PreparedStatement.class.getClassLoader(), new Class<?>[] {PreparedStatement.class},
                        (proxy, method, args) -> switch (method.getName()) {
                            case "setNString", "setBigDecimal", "close" -> null;
                            case "executeUpdate" -> throw failure;
                            default -> throw new UnsupportedOperationException(method.getName());
                        });
                return (Connection) Proxy.newProxyInstance(
                        Connection.class.getClassLoader(), new Class<?>[] {Connection.class},
                        (proxy, method, args) -> switch (method.getName()) {
                            case "prepareStatement" -> statement;
                            case "close" -> null;
                            default -> throw new UnsupportedOperationException(method.getName());
                        });
            }
        };
        return new JdbcExtraPriceRepository(database);
    }
}
