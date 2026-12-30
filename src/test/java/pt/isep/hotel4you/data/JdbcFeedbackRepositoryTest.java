package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.Client;
import pt.isep.hotel4you.domain.ClientReservation;
import pt.isep.hotel4you.domain.DocumentType;
import pt.isep.hotel4you.domain.Feedback;
import pt.isep.hotel4you.domain.FeedbackType;
import pt.isep.hotel4you.domain.ReservationStatus;

/** Checks the feedback SQL with JDBC doubles (H4Y-111, H4Y-131, H4Y-192, H4Y-193, H4Y-216). */
class JdbcFeedbackRepositoryTest {
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 27, 10, 5);
    private static final Client CLIENT = new Client(7L, "Maria Sousa", DocumentType.CC, "12345678",
            LocalDate.of(1990, 5, 1), "912345678", "PT", null, null);
    private static final ClientReservation RESERVATION = new ClientReservation(21L, 202,
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 4), ReservationStatus.CHECKED_OUT);
    private static final String NO_ID = "null:" + Types.INTEGER;

    private final RecordingDatabase database = new RecordingDatabase();
    private final JdbcFeedbackRepository repository = new JdbcFeedbackRepository(database);

    @Test
    @Tag("H4Y-111-AC-1")
    void onSave_insertSuggestionWithClient_whenClientIsGiven() {
        Feedback feedback = repository.save(CLIENT, null, FeedbackType.SUGGESTION, "Mais toalhas.");

        String sql = database.sql.replaceAll("\\s+", " ");
        assertTrue(sql.contains(
                "INSERT INTO feedback (customer_id, reservation_id, type, description, created_at)"));
        assertTrue(sql.contains("OUTPUT INSERTED.id, INSERTED.created_at"));
        assertTrue(sql.contains("SELECT ?, ?, ?, ?, SYSDATETIME()"));
        assertEquals(List.of(7L, NO_ID, "suggestion", "Mais toalhas.", NO_ID, NO_ID, 7L), database.bound);
        assertEquals(12L, feedback.getId());
        assertSame(CLIENT, feedback.getClient());
        assertEquals(FeedbackType.SUGGESTION, feedback.getType());
        assertEquals("Mais toalhas.", feedback.getDescription());
        assertEquals(NOW, feedback.getCreatedAt());
        assertEquals(List.of("result", "statement", "connection"), database.closed);
    }

    @Test
    @Tag("H4Y-111-AC-2")
    void onSave_insertComplaintWithNullClient_whenNoClientIsGiven() {
        Feedback feedback = repository.save(null, null, FeedbackType.COMPLAINT, "Barulho.");

        assertEquals(List.of(NO_ID, NO_ID, "complaint", "Barulho.", NO_ID, NO_ID, NO_ID), database.bound);
        assertNull(feedback.getClient());
        assertNull(feedback.getReservation());
        assertEquals(NOW, feedback.getCreatedAt());
    }

    @Test
    @Tag("H4Y-192-AC-1")
    void onSave_insertComplaintWithReservation_whenReservationIsOfClient() {
        Feedback feedback = repository.save(CLIENT, RESERVATION, FeedbackType.COMPLAINT, "Frio.");

        String sql = database.sql.replaceAll("\\s+", " ");
        assertTrue(sql.contains(
                "WHERE ? IS NULL OR EXISTS (SELECT 1 FROM reservations WHERE id = ? AND customer_id = ?)"));
        assertEquals(List.of(7L, 21L, "complaint", "Frio.", 21L, 21L, 7L), database.bound);
        assertSame(RESERVATION, feedback.getReservation());
        assertSame(CLIENT, feedback.getClient());
    }

    @Test
    @Tag("H4Y-192-AC-5")
    void onSave_throwReservationNotOfClient_whenNoRowIsInserted() {
        database.inserted = false;

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> repository.save(CLIENT, RESERVATION, FeedbackType.COMPLAINT, "Frio."));

        assertEquals("A reserva já não existe ou não é deste cliente.", error.getMessage());
        assertEquals(List.of("result", "statement", "connection"), database.closed);
    }

    @Test
    @Tag("H4Y-111-AC-1")
    void onSave_throwClientGone_whenClientWasRemoved() {
        database.failure = new SQLException("fk", "23000", 547);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> repository.save(CLIENT, null, FeedbackType.SUGGESTION, "Mais toalhas."));

        assertEquals("O cliente já não existe. Escolha outro cliente ou registe sem cliente.",
                error.getMessage());
    }

    @Test
    @Tag("H4Y-111-AC-1")
    void onSave_throwNotAvailable_whenDatabaseFails() {
        SQLException failure = new SQLException("down");
        database.failure = failure;

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> repository.save(null, null, FeedbackType.SUGGESTION, "Mais toalhas."));

        assertEquals(Database.NOT_AVAILABLE, error.getMessage());
        assertSame(failure, error.getCause());
    }

    @Test
    @Tag("H4Y-131-AC-1")
    @Tag("H4Y-193-AC-1")
    @Tag("H4Y-193-AC-2")
    void onFindByType_readComplaintsNewestFirstWithClientAndReservation_whenRowsExist() {
        LocalDateTime earlier = NOW.minusHours(1);
        database.rows = List.of(
                Map.ofEntries(Map.entry("id", 13L), Map.entry("type", "complaint"),
                        Map.entry("description", "Barulho."), Map.entry("created_at", Timestamp.valueOf(NOW))),
                Map.ofEntries(Map.entry("id", 12L), Map.entry("type", "complaint"),
                        Map.entry("description", "Frio."),
                        Map.entry("created_at", Timestamp.valueOf(earlier)),
                        Map.entry("customer_id", 7L), Map.entry("customer_name", "Maria Sousa"),
                        Map.entry("document_type", "cc"), Map.entry("document", "12345678"),
                        Map.entry("birth_date", Date.valueOf(LocalDate.of(1990, 5, 1))),
                        Map.entry("phone", "912345678"), Map.entry("nationality", "PT"),
                        Map.entry("reservation_id", 21L), Map.entry("room_number", 202),
                        Map.entry("start_date", Date.valueOf(LocalDate.of(2026, 12, 1))),
                        Map.entry("end_date", Date.valueOf(LocalDate.of(2026, 12, 4))),
                        Map.entry("reservation_status", "checked_out")));

        List<Feedback> list = repository.findByType(FeedbackType.COMPLAINT);

        String sql = database.sql.replaceAll("\\s+", " ");
        assertTrue(sql.contains("FROM feedback f LEFT JOIN customers c ON c.id = f.customer_id"));
        assertTrue(sql.contains("LEFT JOIN reservations r ON r.id = f.reservation_id"));
        assertTrue(sql.contains("LEFT JOIN rooms rm ON rm.id = r.room_id"));
        assertTrue(sql.contains("WHERE f.type = ?"));
        assertTrue(sql.contains("ORDER BY f.created_at DESC, f.id DESC"));
        assertEquals(List.of("complaint"), database.bound);
        assertEquals(2, list.size());
        Feedback noClient = list.get(0);
        assertEquals(13L, noClient.getId());
        assertEquals(FeedbackType.COMPLAINT, noClient.getType());
        assertEquals("Barulho.", noClient.getDescription());
        assertEquals(NOW, noClient.getCreatedAt());
        assertNull(noClient.getClient());
        assertNull(noClient.getReservation());
        Feedback linked = list.get(1);
        assertEquals(earlier, linked.getCreatedAt());
        assertEquals(7L, linked.getClient().getId());
        assertEquals("Maria Sousa", linked.getClient().getName());
        assertEquals(DocumentType.CC, linked.getClient().getDocumentType());
        assertEquals(new ClientReservation(21L, 202, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 4),
                ReservationStatus.CHECKED_OUT), linked.getReservation());
        assertEquals(List.of("result", "statement", "connection"), database.closed);
    }

    @Test
    @Tag("H4Y-193-AC-3")
    void onFindByType_bindSuggestion_whenTypeIsSuggestion() {
        database.rows = List.of();

        repository.findByType(FeedbackType.SUGGESTION);

        assertEquals(List.of("suggestion"), database.bound);
    }

    @Test
    @Tag("H4Y-131-AC-2")
    @Tag("H4Y-193-AC-4")
    void onFindByType_returnEmptyList_whenNoRowOfTypeExists() {
        database.rows = List.of();

        assertTrue(repository.findByType(FeedbackType.COMPLAINT).isEmpty());
        assertEquals(List.of("result", "statement", "connection"), database.closed);
    }

    @Test
    @Tag("H4Y-131-AC-4")
    void onFindByType_throwNotAvailable_whenDatabaseFails() {
        SQLException failure = new SQLException("down");
        database.failure = failure;
        database.rows = List.of();

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> repository.findByType(FeedbackType.COMPLAINT));

        assertEquals(Database.NOT_AVAILABLE, error.getMessage());
        assertSame(failure, error.getCause());
    }

    @Test
    @Tag("H4Y-201-AC-3")
    @Tag("H4Y-201-AC-5")
    void onFindByReservation_readFeedbackOfReservationNewestFirst_whenRowsExist() {
        LocalDateTime earlier = NOW.minusHours(1);
        Map<String, Object> reservation = Map.of("reservation_id", 21L, "room_number", 202,
                "start_date", Date.valueOf(LocalDate.of(2026, 12, 1)),
                "end_date", Date.valueOf(LocalDate.of(2026, 12, 4)), "reservation_status", "checked_in");
        Map<String, Object> suggestion = new HashMap<>(reservation);
        suggestion.putAll(Map.of("id", 14L, "type", "suggestion", "description", "Mais toalhas.",
                "created_at", Timestamp.valueOf(NOW)));
        Map<String, Object> complaint = new HashMap<>(reservation);
        complaint.putAll(Map.of("id", 12L, "type", "complaint", "description", "Frio.",
                "created_at", Timestamp.valueOf(earlier)));
        database.rows = List.of(suggestion, complaint);

        List<Feedback> list = repository.findByReservation(21L);

        String sql = database.sql.replaceAll("\\s+", " ");
        assertTrue(sql.contains("LEFT JOIN reservations r ON r.id = f.reservation_id"));
        assertTrue(sql.contains("WHERE f.reservation_id = ?"));
        assertTrue(sql.contains("ORDER BY f.created_at DESC, f.id DESC"));
        assertEquals(List.of(21L), database.bound);
        assertEquals(2, list.size());
        assertEquals(FeedbackType.SUGGESTION, list.get(0).getType());
        assertEquals("Mais toalhas.", list.get(0).getDescription());
        assertEquals(NOW, list.get(0).getCreatedAt());
        assertEquals(FeedbackType.COMPLAINT, list.get(1).getType());
        assertEquals(earlier, list.get(1).getCreatedAt());
        assertEquals(21L, list.get(1).getReservation().id());
        assertEquals(List.of("result", "statement", "connection"), database.closed);
    }

    @Test
    @Tag("H4Y-201-AC-4")
    void onFindByReservation_returnEmptyList_whenReservationHasNoFeedback() {
        database.rows = List.of();

        assertTrue(repository.findByReservation(21L).isEmpty());
        assertEquals(List.of(21L), database.bound);
    }

    @Test
    @Tag("H4Y-201-AC-3")
    void onFindByReservation_throwNotAvailable_whenDatabaseFails() {
        database.failure = new SQLException("down");
        database.rows = List.of();

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> repository.findByReservation(21L));

        assertEquals(Database.NOT_AVAILABLE, error.getMessage());
    }

    @Test
    @Tag("H4Y-216-AC-1")
    void onSaveByCard_bindTypeTextAndCard_whenCardIsActive() {
        assertTrue(repository.saveByCard(5L, FeedbackType.COMPLAINT, "Frio."));

        assertEquals(List.of("complaint", "Frio.", 5L), database.bound);
        assertEquals(List.of("statement", "connection"), database.closed);
    }

    @Test
    @Tag("H4Y-216-AC-6")
    void onSaveByCard_returnFalse_whenNoRowIsInserted() {
        database.inserted = false;

        assertFalse(repository.saveByCard(5L, FeedbackType.COMPLAINT, "Frio."));
    }

    @Test
    @Tag("H4Y-216-AC-1")
    void onSaveByCard_throwNotAvailable_whenDatabaseFails() {
        database.failure = new SQLException("down");

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> repository.saveByCard(5L, FeedbackType.COMPLAINT, "Frio."));

        assertEquals(Database.NOT_AVAILABLE, error.getMessage());
    }

    private static class RecordingDatabase extends Database {
        private final List<String> closed = new ArrayList<>();
        private final List<Object> bound = new ArrayList<>();
        private String sql;
        private SQLException failure;
        private boolean inserted = true;
        private List<Map<String, Object>> rows;

        RecordingDatabase() {
            super(null);
        }

        @Override
        public Connection connect() {
            return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                    new Class<?>[] {Connection.class}, (proxy, method, args) -> {
                        if (method.getName().equals("close")) {
                            closed.add("connection");
                            return null;
                        }
                        if (method.getName().equals("prepareStatement")) {
                            sql = (String) args[0];
                            return statement();
                        }
                        throw new UnsupportedOperationException(method.getName());
                    });
        }

        private PreparedStatement statement() {
            return (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(), new Class<?>[] {PreparedStatement.class},
                    (proxy, method, args) -> switch (method.getName()) {
                        case "setLong", "setString", "setObject" -> {
                            bound.add(args[1]);
                            yield null;
                        }
                        case "setNull" -> {
                            bound.add("null:" + args[1]);
                            yield null;
                        }
                        case "executeUpdate" -> {
                            if (failure != null) {
                                throw failure;
                            }
                            yield inserted ? 1 : 0;
                        }
                        case "executeQuery" -> {
                            if (failure != null) {
                                throw failure;
                            }
                            yield rows == null ? result() : rows(rows.iterator());
                        }
                        case "close" -> {
                            closed.add("statement");
                            yield null;
                        }
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private ResultSet result() {
            return (ResultSet) Proxy.newProxyInstance(ResultSet.class.getClassLoader(),
                    new Class<?>[] {ResultSet.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> inserted;
                        case "getLong" -> 12L;
                        case "getTimestamp" -> Timestamp.valueOf(NOW);
                        case "close" -> {
                            closed.add("result");
                            yield null;
                        }
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }

        private ResultSet rows(Iterator<Map<String, Object>> next) {
            Map<?, ?>[] current = new Map<?, ?>[1];
            return (ResultSet) Proxy.newProxyInstance(ResultSet.class.getClassLoader(),
                    new Class<?>[] {ResultSet.class}, (proxy, method, args) -> switch (method.getName()) {
                        case "next" -> {
                            current[0] = next.hasNext() ? next.next() : null;
                            yield current[0] != null;
                        }
                        case "getObject", "getLong", "getInt", "getString", "getTimestamp", "getDate" ->
                                current[0].get(args[0]);
                        case "close" -> {
                            closed.add("result");
                            yield null;
                        }
                        default -> throw new UnsupportedOperationException(method.getName());
                    });
        }
    }
}
