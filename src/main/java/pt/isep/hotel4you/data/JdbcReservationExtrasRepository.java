package pt.isep.hotel4you.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import pt.isep.hotel4you.domain.ExtraService;
import pt.isep.hotel4you.domain.ExtraType;
import pt.isep.hotel4you.domain.ReservationExtra;
import pt.isep.hotel4you.domain.ReservationStatus;

/** Stores reservation extras and their price snapshots in SQL Server. */
public class JdbcReservationExtrasRepository implements ReservationExtrasRepository {
    /** The requests can point to any catalogue type, so {@code used_at} selects them. */
    private static final String FIND_REQUESTS =
            "SELECT x.extra_price_id, p.name, x.unit_price, CAST(1 AS BIT) AS charged_once "
            + "FROM reservation_services x JOIN extra_prices p ON p.id = x.extra_price_id "
            + "WHERE x.reservation_id = ? AND x.used_at IS NOT NULL AND x.unit_price IS NOT NULL "
            + "ORDER BY x.used_at, x.id";

    private final Database database;

    /**
     * Creates the repository.
     * @param database the connection provider
     */
    public JdbcReservationExtrasRepository(Database database) {
        this.database = database;
    }

    @Override
    public List<ReservationExtra> findByReservation(long reservationId, ExtraType type) {
        String sql = type == ExtraType.ROOM_SERVICE ? FIND_REQUESTS
                : "SELECT x.extra_price_id, p.name, x.unit_price, x.charged_once FROM " + tableFor(type) + " x "
                + "JOIN extra_prices p ON p.id = x.extra_price_id "
                + "WHERE x.reservation_id = ?" + includedOnly(type) + " ORDER BY x.extra_price_id, x.charged_once";
        List<ReservationExtra> items = new ArrayList<>();
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql, reservationId);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                items.add(new ReservationExtra(rows.getLong("extra_price_id"),
                        rows.getString("name"), rows.getBigDecimal("unit_price"), rows.getBoolean("charged_once")));
            }
            return items;
        } catch (SQLException error) {
            throw new IllegalStateException("Não foi possível consultar os extras da reserva.", error);
        }
    }

    @Override
    public EditResult add(long reservationId, ExtraService extra, Long replacedExtraId) {
        ExtraType type = extra.getType();
        String table = tableFor(type);
        return edit(reservationId, (connection, status) -> {
            boolean view = replacedExtraId != null;
            boolean checkedIn = status == ReservationStatus.CHECKED_IN;
            boolean chargedOnce = view ? replaceView(connection, reservationId, replacedExtraId, checkedIn) : checkedIn;
            String sql = "INSERT INTO " + table + " (reservation_id, extra_price_id, unit_price, charged_once) "
                    + "SELECT ?, ?, ?, ? WHERE NOT EXISTS (SELECT 1 FROM " + table + " x "
                    + "WHERE x.reservation_id = ? AND x.extra_price_id = ? AND (x.charged_once = ? OR ? = 1)"
                    + includedOnly(type) + ")";
            try (PreparedStatement statement = Database.prepare(connection, sql,
                    reservationId, extra.getId(), extra.getPrice(), chargedOnce,
                    reservationId, extra.getId(), chargedOnce, view)) {
                int inserted = statement.executeUpdate();
                return inserted == 0 && checkedIn ? EditResult.ALREADY_INCLUDED : EditResult.ACCEPTED;
            }
        });
    }

    @Override
    public boolean remove(long reservationId, long extraPriceId, ExtraType type, boolean chargedOnce) {
        return edit(reservationId, (connection, status) -> {
            deleteExtra(connection, reservationId, extraPriceId, type, chargedOnce);
            return EditResult.ACCEPTED;
        }) == EditResult.ACCEPTED;
    }

    private static void deleteExtra(Connection connection, long reservationId, long extraPriceId, ExtraType type,
            boolean chargedOnce) throws SQLException {
        String sql = "DELETE x FROM " + tableFor(type) + " x WHERE x.reservation_id = ? "
                + "AND x.extra_price_id = ? AND x.charged_once = ?" + includedOnly(type);
        try (PreparedStatement statement = Database.prepare(connection, sql, reservationId, extraPriceId, chargedOnce)) {
            statement.executeUpdate();
        }
    }

    private static boolean replaceView(Connection connection, long reservationId, long extraPriceId,
            boolean defaultFrequency) throws SQLException {
        String sql = "DELETE FROM reservation_extras OUTPUT DELETED.charged_once "
                + "WHERE reservation_id = ? AND extra_price_id = ?";
        try (PreparedStatement statement = Database.prepare(connection, sql, reservationId, extraPriceId);
                ResultSet previousView = statement.executeQuery()) {
            return previousView.next() ? previousView.getBoolean(1) : defaultFrequency;
        }
    }

    private static String tableFor(ExtraType type) {
        return switch (type) {
            case ROOM_EXTRA -> "reservation_extras";
            case PAID_SERVICE -> "reservation_services";
            case ROOM_SERVICE -> throw new IllegalArgumentException("Escolha uma categoria de extras da reserva.");
        };
    }

    private static String includedOnly(ExtraType type) {
        return type == ExtraType.PAID_SERVICE ? " AND x.used_at IS NULL" : "";
    }

    private EditResult edit(long reservationId, Change change) {
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            return edit(connection, reservationId, change);
        } catch (SQLException error) {
            throw new IllegalStateException("Não foi possível alterar os extras da reserva.", error);
        }
    }

    private static EditResult edit(Connection connection, long reservationId, Change change) throws SQLException {
        try {
            ReservationStatus status = lockStatus(connection, reservationId);
            if (status == null || !status.allowsExtraChanges()) {
                connection.rollback();
                return EditResult.INACTIVE;
            }
            EditResult result = change.apply(connection, status);
            connection.commit();
            return result;
        } catch (SQLException | RuntimeException error) {
            connection.rollback();
            throw error;
        }
    }

    private static ReservationStatus lockStatus(Connection connection, long reservationId) throws SQLException {
        String sql = "SELECT status FROM reservations WITH (UPDLOCK, HOLDLOCK) WHERE id = ?";
        try (PreparedStatement statement = Database.prepare(connection, sql, reservationId);
                ResultSet row = statement.executeQuery()) {
            return row.next() ? ReservationStatus.fromDatabase(row.getString("status")) : null;
        }
    }

    private interface Change {
        EditResult apply(Connection connection, ReservationStatus status) throws SQLException;
    }
}
