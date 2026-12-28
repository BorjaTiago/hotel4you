package pt.isep.hotel4you.data;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import pt.isep.hotel4you.domain.RoomServiceRequest;
import pt.isep.hotel4you.domain.RoomServiceType;

/** Saves the room service requests in the SQL Server table {@code reservation_services}. */
public class JdbcRoomServiceRequestRepository implements RoomServiceRequestRepository {
    private static final String ROOM_SERVICE_TYPES =
            "(type = 'ROOM_SERVICE' OR name IN (N'Comida', N'Bebidas', N'Lavandaria'))";
    private static final String FIND_TYPES = "SELECT name FROM extra_prices WHERE " + ROOM_SERVICE_TYPES
            + " ORDER BY CASE name WHEN N'Comida' THEN 0 WHEN N'Bebidas' THEN 1 WHEN N'Lavandaria' THEN 2 "
            + "ELSE 3 END, name";
    private static final String FIND_EXTRA =
            "SELECT id, price FROM extra_prices WHERE name = ? AND " + ROOM_SERVICE_TYPES;
    private static final String INSERT =
            "INSERT INTO reservation_services (reservation_id, extra_price_id, unit_price, used_at) "
            + "OUTPUT INSERTED.id, INSERTED.reservation_id, INSERTED.used_at "
            + "SELECT TOP (1) r.id, ?, ?, SYSDATETIME() FROM reservations r "
            + "JOIN rooms ro ON ro.id = r.room_id "
            + "WHERE ro.number = ? AND r.status = 'checked_in' "
            + "ORDER BY r.id";

    private final Database database;

    /**
     * Creates the repository.
     *
     * @param database the database to use
     */
    public JdbcRoomServiceRequestRepository(Database database) {
        this.database = database;
    }

    @Override
    public List<RoomServiceType> findServiceTypes() {
        List<RoomServiceType> types = new ArrayList<>();
        try (Connection connection = database.connect();
                PreparedStatement statement = connection.prepareStatement(FIND_TYPES);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                types.add(new RoomServiceType(rows.getString("name")));
            }
            return types;
        } catch (SQLException error) {
            throw new IllegalStateException(Database.NOT_AVAILABLE, error);
        }
    }

    /**
     * Reads the catalogue entry of the type, then inserts the request with one SQL statement
     * that also checks the check-in of the room.
     *
     * @param roomNumber the room number
     * @param type the service type
     * @return the saved request, or empty if the room has no reservation with check-in
     * @throws IllegalStateException if the catalogue has no entry or no price for the type, or
     *         the database is not available
     */
    @Override
    public Optional<RoomServiceRequest> save(int roomNumber, RoomServiceType type) {
        try (Connection connection = database.connect()) {
            long extraId;
            BigDecimal price;
            try (PreparedStatement statement = connection.prepareStatement(FIND_EXTRA)) {
                statement.setString(1, type.catalogueName());
                try (ResultSet row = statement.executeQuery()) {
                    if (!row.next()) {
                        throw new IllegalStateException("O serviço escolhido não está disponível para pedidos de quarto.");
                    }
                    extraId = row.getLong("id");
                    price = row.getBigDecimal("price");
                    if (price == null) {
                        throw new IllegalStateException("Falta o preço do serviço " + type.displayName()
                                + ". O gestor tem de definir o preço em Preços extra.");
                    }
                }
            }
            try (PreparedStatement statement = connection.prepareStatement(INSERT)) {
                statement.setLong(1, extraId);
                statement.setBigDecimal(2, price);
                statement.setInt(3, roomNumber);
                try (ResultSet row = statement.executeQuery()) {
                    if (!row.next()) {
                        return Optional.empty();
                    }
                    return Optional.of(new RoomServiceRequest(row.getLong("id"),
                            row.getLong("reservation_id"), roomNumber, type, price,
                            row.getTimestamp("used_at").toLocalDateTime()));
                }
            }
        } catch (SQLException error) {
            throw new IllegalStateException(Database.NOT_AVAILABLE, error);
        }
    }
}
