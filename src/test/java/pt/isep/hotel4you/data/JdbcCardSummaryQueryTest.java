package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.CardState;
import pt.isep.hotel4you.domain.CardSummary;
import pt.isep.hotel4you.domain.CardType;

/** Tests that the list of all cards uses one connection and one query (H4Y-202). */
class JdbcCardSummaryQueryTest {

    /** A database that gives fixed rows and counts the connections and the queries. */
    private static class RowsDatabase extends Database {

        private final List<Map<String, Object>> rows;
        private final List<String> queries = new ArrayList<>();
        private int connections;

        RowsDatabase(List<Map<String, Object>> rows) {
            super(null);
            this.rows = rows;
        }

        @Override
        public Connection connect() {
            connections++;
            return proxy(Connection.class, (method, args) -> {
                if (!method.equals("prepareStatement")) {
                    return null;
                }
                queries.add((String) args[0]);
                return proxy(PreparedStatement.class,
                        (name, values) -> name.equals("executeQuery") ? resultSet() : null);
            });
        }

        private ResultSet resultSet() {
            int[] position = {-1};
            boolean[] wasNull = {false};
            return proxy(ResultSet.class, (method, args) -> {
                if (method.equals("next")) {
                    return ++position[0] < rows.size();
                }
                if (method.equals("wasNull")) {
                    return wasNull[0];
                }
                if (!method.startsWith("get")) {
                    return null;
                }
                Map<String, Object> row = rows.get(position[0]);
                assertTrue(row.containsKey((String) args[0]), "Unknown column " + args[0]);
                Object value = row.get((String) args[0]);
                wasNull[0] = value == null;
                if (value == null && method.equals("getLong")) {
                    return 0L;
                }
                return value == null && method.equals("getInt") ? (Object) 0 : value;
            });
        }

        private interface Call {
            Object run(String method, Object[] args);
        }

        private static <T> T proxy(Class<T> type, Call call) {
            return type.cast(Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type},
                    (proxy, method, args) -> call.run(method.getName(), args)));
        }
    }

    private static Map<String, Object> row(long id, String number, Long reservationId, Long userId,
            boolean active, Timestamp blockedAt, String owner, Integer roomNumber) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", id);
        row.put("card_number", number);
        row.put("reservation_id", reservationId);
        row.put("user_id", userId);
        row.put("is_master", userId != null);
        row.put("active", active);
        row.put("blocked_at", blockedAt);
        row.put("access_code_hash", null);
        row.put("owner_name", owner);
        row.put("room_number", roomNumber);
        return row;
    }

    @Test
    @Tag("H4Y-202-AC-1")
    void onFindSummaries_useOneConnectionAndOneQuery_whenManyCardsExist() {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (long id = 1; id <= 50; id++) {
            rows.add(row(id, String.valueOf(10000 + id), id, null, true, null, "Maria Sousa", 202));
        }
        RowsDatabase database = new RowsDatabase(rows);

        assertEquals(50, new JdbcCardRepository(database).findSummaries().size());
        assertEquals(1, database.connections);
        assertEquals(1, database.queries.size());
    }

    @Test
    @Tag("H4Y-202-AC-1")
    void onFindSummaries_readOwnerRoomAndState_whenClientAndMasterCardsExist() {
        Timestamp blockedAt = Timestamp.valueOf(LocalDateTime.of(2026, 12, 1, 10, 0));
        RowsDatabase database = new RowsDatabase(List.of(
                row(1, "12345", 7L, null, true, null, "Maria Sousa", 202),
                row(2, "12346", 8L, null, false, null, "João Lima", 301),
                row(3, "90001", null, 1L, false, blockedAt, "Rui Costa", null)));

        assertEquals(List.of(
                new CardSummary("12345", CardType.CLIENT, 7L, "Maria Sousa", 202, CardState.ACTIVE),
                new CardSummary("12346", CardType.CLIENT, 8L, "João Lima", 301, CardState.DISABLED),
                new CardSummary("90001", CardType.MASTER, null, "Rui Costa", null, CardState.BLOCKED)),
                new JdbcCardRepository(database).findSummaries());
    }
}
