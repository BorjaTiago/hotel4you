package pt.isep.hotel4you.data;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import pt.isep.hotel4you.domain.ReservationSummary;
import pt.isep.hotel4you.domain.ClientReservation;
import pt.isep.hotel4you.domain.Reservation;
import pt.isep.hotel4you.domain.ReservationPrice;
import pt.isep.hotel4you.domain.ReservationStatus;
import pt.isep.hotel4you.domain.ReservationStockCharge;

/** Reads and saves bookings in the SQL Server reservations table. */
public class JdbcReservationRepository implements ReservationRepository {
    private final Database database;

    /** @param database the connection factory */
    public JdbcReservationRepository(Database database) {
        this.database = database;
    }

    @Override
    public List<Reservation> findByRoom(long roomId) {
        String sql = "SELECT id, room_id, start_date, end_date, status "
                + "FROM reservations WHERE room_id = ? ORDER BY start_date, id";
        return query(sql, roomId);
    }

    @Override
    public List<Reservation> findByRooms(List<Long> roomIds) {
        if (roomIds.isEmpty()) {
            return List.of();
        }
        String sql = "SELECT id, room_id, start_date, end_date, status FROM reservations "
                + "WHERE room_id IN (" + String.join(", ", Collections.nCopies(roomIds.size(), "?"))
                + ") ORDER BY room_id, start_date, id";
        return query(sql, roomIds.toArray());
    }

    private List<Reservation> query(String sql, Object... values) {
        List<Reservation> reservations = new ArrayList<>();
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql, values);
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                reservations.add(new Reservation(result.getLong("id"), result.getLong("room_id"),
                        result.getDate("start_date").toLocalDate(),
                        result.getDate("end_date").toLocalDate(),
                        ReservationStatus.fromDatabase(result.getString("status"))));
            }
            return List.copyOf(reservations);
        } catch (SQLException error) {
            throw new IllegalStateException("Não foi possível consultar as reservas.", error);
        }
    }

    @Override
    public Reservation save(Reservation reservation) {
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                long id = insertReservation(connection, reservation);
                for (long location : reservation.getLocationIds()) {
                    insertLocation(connection, id, location);
                }
                connection.commit();
                return new Reservation(id, reservation.getClientId(), reservation.getRoomId(),
                        reservation.getStartDate(), reservation.getEndDate(),
                        reservation.getStatus(), reservation.getCreatedByUserId(),
                        reservation.getLocationIds());
            } catch (SQLException | RuntimeException error) {
                connection.rollback();
                throw error;
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Não foi possível guardar a reserva.", error);
        }
    }

    private static long insertReservation(Connection connection, Reservation reservation)
            throws SQLException {
        // The lock hints keep the checked rows and range locked until the insert ends.
        String sql = """
                INSERT INTO reservations
                    (customer_id, room_id, start_date, end_date, status, created_by_user_id)
                OUTPUT INSERTED.id
                SELECT ?, ?, ?, ?, ?, ?
                WHERE NOT EXISTS (
                    SELECT 1 FROM reservations WITH (UPDLOCK, HOLDLOCK)
                    WHERE room_id = ? AND status NOT IN ('cancelled', 'checked_out')
                    AND start_date < ? AND end_date > ?)
                """;
        try (PreparedStatement statement = Database.prepare(connection, sql,
                        reservation.getClientId(), reservation.getRoomId(),
                        Date.valueOf(reservation.getStartDate()), Date.valueOf(reservation.getEndDate()),
                        reservation.getStatus().name().toLowerCase(Locale.ROOT),
                        reservation.getCreatedByUserId(), reservation.getRoomId(),
                        Date.valueOf(reservation.getEndDate()), Date.valueOf(reservation.getStartDate()));
                ResultSet row = statement.executeQuery()) {
            if (!row.next()) {
                throw new RoomNotAvailableException();
            }
            return row.getLong("id");
        }
    }

    private static void insertLocation(Connection connection, long reservationId, long locationId)
            throws SQLException {
        // requires_reservation = 1 refuses a zone that the manager changed after the screen loaded.
        String sql = "INSERT INTO reservation_locations (reservation_id, location_id) "
                + "SELECT ?, id FROM locations WHERE id = ? AND requires_reservation = 1";
        try (PreparedStatement statement = Database.prepare(connection, sql, reservationId,
                locationId)) {
            if (statement.executeUpdate() != 1) {
                throw new IllegalStateException(
                        "Um dos locais escolhidos já não existe ou já não precisa de reserva.");
            }
        }
    }

    @Override
    public List<ClientReservation> findByClient(long clientId) {
        String sql = "SELECT r.id, rm.number, r.start_date, r.end_date, r.status "
                + "FROM reservations r JOIN rooms rm ON rm.id = r.room_id "
                + "WHERE r.customer_id = ? ORDER BY r.start_date DESC, r.id DESC";
        List<ClientReservation> reservations = new ArrayList<>();
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql, clientId);
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                reservations.add(new ClientReservation(result.getLong("id"), result.getInt("number"),
                        result.getDate("start_date").toLocalDate(),
                        result.getDate("end_date").toLocalDate(),
                        ReservationStatus.fromDatabase(result.getString("status"))));
            }
            return List.copyOf(reservations);
        } catch (SQLException error) {
            throw new IllegalStateException("Não foi possível consultar as reservas.", error);
        }
    }

    @Override
    public Optional<Reservation> findById(long id) {
        String sql = "SELECT id, customer_id, room_id, start_date, end_date, status, created_by_user_id "
                + "FROM reservations WHERE id = ?";
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql, id);
                ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                return Optional.empty();
            }
            return Optional.of(new Reservation(result.getLong("id"), result.getLong("customer_id"),
                    result.getLong("room_id"), result.getDate("start_date").toLocalDate(),
                    result.getDate("end_date").toLocalDate(),
                    ReservationStatus.fromDatabase(result.getString("status")),
                    result.getLong("created_by_user_id"), findLocationIds(connection, id)));
        } catch (SQLException error) {
            throw new IllegalStateException("Não foi possível consultar as reservas.", error);
        }
    }

    @Override
    public BigDecimal roomServiceCharges(long reservationId) {
        String sql = """
                SELECT COALESCE(SUM(unit_price), 0) FROM reservation_services
                WHERE reservation_id = ? AND used_at IS NOT NULL
                """;
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql, reservationId);
                ResultSet row = statement.executeQuery()) {
            row.next();
            return row.getBigDecimal(1);
        } catch (SQLException error) {
            throw new IllegalStateException(Database.NOT_AVAILABLE, error);
        }
    }

    @Override
    public List<ReservationStockCharge> findStockCharges(long reservationId) {
        String sql = """
                SELECT i.name, m.quantity, m.charged_unit_price, m.charged_vat_percent, m.charged_vat_amount
                FROM stock_movements m JOIN items i ON i.id = m.item_id
                WHERE m.reservation_id = ? ORDER BY m.id
                """;
        List<ReservationStockCharge> charges = new ArrayList<>();
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql, reservationId);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                charges.add(new ReservationStockCharge(rows.getString("name"), rows.getInt("quantity"),
                        rows.getBigDecimal("charged_unit_price"), rows.getBigDecimal("charged_vat_percent"),
                        rows.getBigDecimal("charged_vat_amount")));
            }
            return charges;
        } catch (SQLException error) {
            throw new IllegalStateException(Database.NOT_AVAILABLE, error);
        }
    }

    @Override
    public List<ReservationSummary> findActive() {
        String sql = """
                SELECT r.id, c.name, c.document, rm.number, r.start_date, r.end_date, r.status, t.base_price,
                    COALESCE(e.nightly, 0) AS nightly_extras, COALESCE(e.once, 0) AS once_extras,
                    COALESCE(s.nightly, 0) AS nightly_services, COALESCE(s.once, 0) AS once_services,
                    COALESCE(s.requests, 0) AS room_service, COALESCE(m.charges, 0) AS stock_charges,
                    STUFF((SELECT ', ' + l.name
                    FROM reservation_locations rl JOIN locations l ON l.id = rl.location_id
                    WHERE rl.reservation_id = r.id ORDER BY l.id
                    FOR XML PATH(''), TYPE).value('.', 'NVARCHAR(MAX)'), 1, 2, '') AS locations
                FROM reservations r JOIN rooms rm ON rm.id = r.room_id
                JOIN customers c ON c.id = r.customer_id
                JOIN room_types t ON t.id = rm.room_type_id
                OUTER APPLY (
                    SELECT SUM(CASE WHEN x.charged_once = 0 THEN x.unit_price END) AS nightly,
                           SUM(CASE WHEN x.charged_once = 1 THEN x.unit_price END) AS once
                    FROM reservation_extras x WHERE x.reservation_id = r.id
                ) e
                OUTER APPLY (
                    SELECT SUM(CASE WHEN x.used_at IS NULL AND x.charged_once = 0 THEN x.unit_price END) AS nightly,
                           SUM(CASE WHEN x.used_at IS NULL AND x.charged_once = 1 THEN x.unit_price END) AS once,
                           SUM(CASE WHEN x.used_at IS NOT NULL THEN x.unit_price END) AS requests
                    FROM reservation_services x WHERE x.reservation_id = r.id
                ) s
                OUTER APPLY (
                    SELECT SUM(CAST(ROUND(quantity * charged_unit_price, 2) AS DECIMAL(19,2))
                        + charged_vat_amount) AS charges
                    FROM stock_movements WHERE reservation_id = r.id
                ) m
                WHERE r.status IN ('reserved', 'checked_in') ORDER BY r.start_date, r.id
                """;
        List<ReservationSummary> reservations = new ArrayList<>();
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql);
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                LocalDate start = result.getDate("start_date").toLocalDate();
                LocalDate end = result.getDate("end_date").toLocalDate();
                BigDecimal once = result.getBigDecimal("once_extras").add(result.getBigDecimal("once_services"))
                        .add(result.getBigDecimal("room_service")).add(result.getBigDecimal("stock_charges"));
                var price = new ReservationPrice(result.getBigDecimal("base_price"),
                        result.getBigDecimal("nightly_extras"), result.getBigDecimal("nightly_services"),
                        ChronoUnit.DAYS.between(start, end), once);
                reservations.add(new ReservationSummary(result.getLong("id"),
                        result.getString("name"), result.getString("document"),
                        result.getInt("number"), start, end,
                        ReservationStatus.fromDatabase(result.getString("status")),
                        Objects.requireNonNullElse(result.getString("locations"), ""), price.total()));
            }
            return List.copyOf(reservations);
        } catch (SQLException error) {
            throw new IllegalStateException("Não foi possível consultar as reservas.", error);
        }
    }

    @Override
    public boolean checkIn(long id) {
        String sql = "UPDATE reservations SET status = 'checked_in', checked_in_at = SYSDATETIME() "
                + "WHERE id = ? AND status = 'reserved'";
        return update(sql, id, "Não foi possível guardar o check-in.");
    }

    @Override
    public boolean checkOut(long id) {
        String sql = "UPDATE reservations SET status = 'checked_out', checked_out_at = SYSDATETIME() "
                + "WHERE id = ? AND status = 'checked_in'";
        return update(sql, id, "Não foi possível guardar o check-out.");
    }

    @Override
    public boolean cancel(long id) {
        String sql = "UPDATE reservations SET status = 'cancelled' WHERE id = ? AND status = 'reserved'";
        return update(sql, id, "Não foi possível cancelar a reserva.");
    }

    @Override
    public boolean delete(long id) {
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                if (!lockReserved(connection, id)) {
                    connection.rollback();
                    return false;
                }
                execute(connection, "IF OBJECT_ID('dbo.reservation_extras', 'U') IS NOT NULL "
                        + "DELETE FROM reservation_extras WHERE reservation_id = ?", id);
                execute(connection, "IF OBJECT_ID('dbo.reservation_services', 'U') IS NOT NULL "
                        + "DELETE FROM reservation_services WHERE reservation_id = ? AND used_at IS NULL", id);
                execute(connection, "DELETE FROM reservation_locations WHERE reservation_id = ?", id);
                execute(connection, "IF OBJECT_ID('dbo.feedback', 'U') IS NOT NULL "
                        + "UPDATE feedback SET reservation_id = NULL WHERE reservation_id = ?", id);
                boolean deleted = execute(connection,
                        "DELETE FROM reservations WHERE id = ? AND status = 'reserved'", id) == 1;
                if (deleted) {
                    connection.commit();
                } else {
                    connection.rollback();
                }
                return deleted;
            } catch (SQLException error) {
                connection.rollback();
                throw error;
            }
        } catch (SQLException error) {
            throw new IllegalStateException("Não foi possível apagar a reserva.", error);
        }
    }

    /** Reads the reserved zones of a reservation, in id order. */
    private static List<Long> findLocationIds(Connection connection, long reservationId) throws SQLException {
        String sql = "SELECT location_id FROM reservation_locations WHERE reservation_id = ? ORDER BY location_id";
        try (PreparedStatement statement = Database.prepare(connection, sql, reservationId);
                ResultSet result = statement.executeQuery()) {
            List<Long> ids = new ArrayList<>();
            while (result.next()) {
                ids.add(result.getLong("location_id"));
            }
            return ids;
        }
    }

    // Lock the reserved row before deleting it and its linked records.
    private static boolean lockReserved(Connection connection, long reservationId) throws SQLException {
        String sql = "SELECT id FROM reservations WITH (UPDLOCK, HOLDLOCK) "
                + "WHERE id = ? AND status = 'reserved'";
        try (PreparedStatement statement = Database.prepare(connection, sql, reservationId);
                ResultSet rows = statement.executeQuery()) {
            return rows.next();
        }
    }

    private static int execute(Connection connection, String sql, long id) throws SQLException {
        try (PreparedStatement statement = Database.prepare(connection, sql, id)) {
            return statement.executeUpdate();
        }
    }

    private boolean update(String sql, long id, String errorMessage) {
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql, id)) {
            return statement.executeUpdate() == 1;
        } catch (SQLException error) {
            throw new IllegalStateException(errorMessage, error);
        }
    }
}
