package pt.isep.hotel4you.data;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import pt.isep.hotel4you.domain.Room;
import pt.isep.hotel4you.domain.RoomItem;
import pt.isep.hotel4you.domain.RoomSummary;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.StockUnit;

/** Stores rooms in SQL Server. */
public class JdbcRoomRepository implements RoomRepository {

    private static final int FOREIGN_KEY_ERROR = 547;

    private final Database database;

    /**
     * Creates the repository.
     *
     * @param database the database connection provider
     */
    public JdbcRoomRepository(Database database) {
        this.database = database;
    }

    @Override
    public List<Room> findAll() {
        String sql = "SELECT r.id, r.number, f.number AS floor_number, t.name AS room_type_name "
                + "FROM rooms r JOIN floors f ON f.id = r.floor_id "
                + "JOIN room_types t ON t.id = r.room_type_id ORDER BY r.number";
        List<Room> rooms = new ArrayList<>();
        try (Connection connection = database.connect();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                rooms.add(new Room(
                        result.getLong("id"),
                        result.getInt("number"),
                        result.getInt("floor_number"),
                        result.getString("room_type_name")));
            }
            return List.copyOf(rooms);
        } catch (SQLException e) {
            throw persistenceError(e);
        }
    }

    @Override
    public Optional<Room> findById(long id) {
        String sql = "SELECT r.id, r.number, f.number AS floor_number, t.name AS room_type_name "
                + "FROM rooms r JOIN floors f ON f.id = r.floor_id "
                + "JOIN room_types t ON t.id = r.room_type_id WHERE r.id = ?";
        try (Connection connection = database.connect();
                PreparedStatement statement = prepareLong(connection, sql, id);
                ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                return Optional.empty();
            }
            return Optional.of(new Room(
                    result.getLong("id"),
                    result.getInt("number"),
                    result.getInt("floor_number"),
                    result.getString("room_type_name")));
        } catch (SQLException e) {
            throw persistenceError(e);
        }
    }

    @Override
    public List<RoomSummary> findSummaries() {
        String sql = "SELECT r.id, r.number, f.number AS floor_number, f.description, t.name AS room_type_name, "
                + "t.base_price FROM rooms r JOIN floors f ON f.id = r.floor_id "
                + "JOIN room_types t ON t.id = r.room_type_id ORDER BY r.number";
        List<RoomSummary> rooms = new ArrayList<>();
        try (Connection connection = database.connect();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                rooms.add(new RoomSummary(
                        result.getLong("id"),
                        result.getInt("number"),
                        result.getInt("floor_number"),
                        result.getString("description"),
                        result.getString("room_type_name"),
                        result.getBigDecimal("base_price")));
            }
            return List.copyOf(rooms);
        } catch (SQLException e) {
            throw persistenceError(e);
        }
    }

    @Override
    public Room save(Room room, int floorLimit) {
        if (floorLimit < 1) {
            throw new IllegalArgumentException("O limite de quartos deve ser positivo.");
        }
        try (Connection connection = database.connect()) {
            return saveInTransaction(connection, room, floorLimit);
        } catch (SQLException e) {
            throw persistenceError(e);
        }
    }

    @Override
    public Room update(Room room, int floorLimit) {
        if (floorLimit < 1) {
            throw new IllegalArgumentException("O limite de quartos deve ser positivo.");
        }
        try (Connection connection = database.connect()) {
            return updateInTransaction(connection, room, floorLimit);
        } catch (SQLException e) {
            throw persistenceError(e);
        }
    }

    private static Room updateInTransaction(Connection connection, Room room, int floorLimit)
            throws SQLException {
        connection.setAutoCommit(false);
        try {
            long floorId = findFloorIdForUpdate(connection, room.getFloorNumber());
            long roomTypeId = findRoomTypeId(connection, room.getRoomTypeName());
            if (countOtherRoomsOnFloor(connection, floorId, room.getId()) >= floorLimit) {
                throw new RoomLimitExceededException(floorLimit);
            }
            updateRoom(connection, room, floorId, roomTypeId);
            connection.commit();
            return room;
        } catch (SQLException e) {
            rollback(connection, e);
            if (isDuplicateKey(e)) {
                throw new DuplicateRoomException();
            }
            throw e;
        } catch (RuntimeException e) {
            rollback(connection, e);
            throw e;
        }
    }

    private static int countOtherRoomsOnFloor(Connection connection, long floorId, long roomId)
            throws SQLException {
        String sql = "SELECT COUNT(*) FROM rooms WHERE floor_id = ? AND id <> ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, floorId);
            statement.setLong(2, roomId);
            try (ResultSet result = statement.executeQuery()) {
                result.next();
                return result.getInt(1);
            }
        }
    }

    private static void updateRoom(
            Connection connection, Room room, long floorId, long roomTypeId) throws SQLException {
        String sql = "UPDATE rooms SET number = ?, floor_id = ?, room_type_id = ? WHERE id = ?";
        try (PreparedStatement statement = prepareInsert(connection, sql, room, floorId, roomTypeId)) {
            statement.setLong(4, room.getId());
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("O quarto indicado não existe.");
            }
        }
    }

    private static Room saveInTransaction(Connection connection, Room room, int floorLimit)
            throws SQLException {
        connection.setAutoCommit(false);
        try {
            long floorId = findFloorIdForUpdate(connection, room.getFloorNumber());
            long roomTypeId = findRoomTypeId(connection, room.getRoomTypeName());
            if (countByFloorId(connection, floorId) >= floorLimit) {
                throw new RoomLimitExceededException(floorLimit);
            }
            long roomId = insertRoom(connection, room, floorId, roomTypeId);
            connection.commit();
            return new Room(roomId, room.getNumber(), room.getFloorNumber(), room.getRoomTypeName());
        } catch (SQLException e) {
            rollback(connection, e);
            if (isDuplicateKey(e)) {
                throw new DuplicateRoomException();
            }
            throw e;
        } catch (RuntimeException e) {
            rollback(connection, e);
            throw e;
        }
    }

    private static long findFloorIdForUpdate(Connection connection, int floorNumber)
            throws SQLException {
        String sql = "SELECT id FROM floors WITH (UPDLOCK, HOLDLOCK) WHERE number = ?";
        try (PreparedStatement statement = prepareInt(connection, sql, floorNumber);
                ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                throw new IllegalArgumentException("O piso indicado não existe.");
            }
            return result.getLong("id");
        }
    }

    private static long findRoomTypeId(Connection connection, String roomTypeName)
            throws SQLException {
        try (PreparedStatement statement = Database.prepare(connection,
                "SELECT id FROM room_types WHERE name = ?", roomTypeName);
                ResultSet result = statement.executeQuery()) {
            if (!result.next()) {
                throw new IllegalArgumentException("O tipo de quarto indicado não existe.");
            }
            return result.getLong("id");
        }
    }

    private static int countByFloorId(Connection connection, long floorId) throws SQLException {
        try (PreparedStatement statement = prepareLong(connection,
                "SELECT COUNT(*) FROM rooms WHERE floor_id = ?", floorId);
                ResultSet result = statement.executeQuery()) {
            result.next();
            return result.getInt(1);
        }
    }

    private static long insertRoom(
            Connection connection, Room room, long floorId, long roomTypeId) throws SQLException {
        String sql = "INSERT INTO rooms (number, floor_id, room_type_id) "
                + "OUTPUT INSERTED.id VALUES (?, ?, ?)";
        try (PreparedStatement statement = prepareInsert(connection, sql, room, floorId, roomTypeId);
                ResultSet keys = statement.executeQuery()) {
            if (!keys.next()) {
                throw new SQLException("SQL Server did not return the room identifier.");
            }
            return keys.getLong(1);
        }
    }

    private static PreparedStatement prepareInt(Connection connection, String sql, int value)
            throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setInt(1, value);
        return statement;
    }

    private static PreparedStatement prepareLong(Connection connection, String sql, long value)
            throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setLong(1, value);
        return statement;
    }

    @Override
    public boolean delete(long id) {
        try (Connection connection = database.connect();
                PreparedStatement statement = prepareLong(connection, "DELETE FROM rooms WHERE id = ?", id)) {
            if (statement.executeUpdate() == 0) {
                throw new IllegalArgumentException("O quarto indicado não existe.");
            }
            return true;
        } catch (SQLException e) {
            if (e.getErrorCode() == FOREIGN_KEY_ERROR) {
                return false;
            }
            throw persistenceError(e);
        }
    }

    @Override
    public List<RoomItem> findItems(long roomId) {
        String sql = "SELECT i.id, i.name, i.unit, i.stock_quantity, ri.quantity "
                + "FROM room_items ri JOIN items i ON i.id = ri.item_id "
                + "WHERE ri.room_id = ? ORDER BY i.name";
        List<RoomItem> roomItems = new ArrayList<>();
        try (Connection connection = database.connect();
                PreparedStatement statement = prepareLong(connection, sql, roomId);
                ResultSet result = statement.executeQuery()) {
            while (result.next()) {
                StockItem item = new StockItem(result.getLong("id"), result.getString("name"),
                        StockUnit.fromStorage(result.getString("unit")),
                        result.getInt("stock_quantity"));
                roomItems.add(new RoomItem(item, result.getInt("quantity")));
            }
            return List.copyOf(roomItems);
        } catch (SQLException e) {
            throw persistenceError(e);
        }
    }

    /**
     * {@inheritDoc}
     * The MERGE uses WITH (HOLDLOCK). Without it, two saves of the same new room item at the same
     * time can both take the "not matched" path. Then the second INSERT fails on the primary key.
     * The MERGE and the stock movement run in one transaction.
     */
    @Override
    public void saveItem(long roomId, long itemId, int quantity, StockMovement movement) {
        String sql = "MERGE room_items WITH (HOLDLOCK) AS target "
                + "USING (SELECT ? AS room_id, ? AS item_id, ? AS quantity) AS source "
                + "ON target.room_id = source.room_id AND target.item_id = source.item_id "
                + "WHEN MATCHED THEN UPDATE SET quantity = source.quantity "
                + "WHEN NOT MATCHED THEN INSERT (room_id, item_id, quantity) "
                + "VALUES (source.room_id, source.item_id, source.quantity);";
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setLong(1, roomId);
                    statement.setLong(2, itemId);
                    statement.setInt(3, quantity);
                    statement.executeUpdate();
                }
                saveMovement(connection, movement);
                connection.commit();
            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        } catch (SQLException e) {
            throw persistenceError(e);
        }
    }

    /**
     * {@inheritDoc}
     * It returns false only on SQL error 547. That refusal is reserved for a later table that
     * references room_items (open question Q-36). Deleting a row that does not exist returns true.
     * The DELETE and the stock movement run in one transaction.
     */
    @Override
    public boolean deleteItem(long roomId, long itemId, StockMovement movement) {
        String sql = "DELETE FROM room_items WHERE room_id = ? AND item_id = ?";
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            int deleted;
            try {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.setLong(1, roomId);
                    statement.setLong(2, itemId);
                    deleted = statement.executeUpdate();
                }
            } catch (SQLException e) {
                rollback(connection, e);
                if (e.getErrorCode() == FOREIGN_KEY_ERROR) {
                    return false;
                }
                throw e;
            }
            try {
                if (deleted > 0) {
                    saveMovement(connection, movement);
                }
                connection.commit();
                return true;
            } catch (SQLException | RuntimeException e) {
                rollback(connection, e);
                throw e;
            }
        } catch (SQLException e) {
            throw persistenceError(e);
        }
    }

    /** Saves the stock movement of a room item on the open transaction. A null movement saves nothing. */
    private static void saveMovement(Connection connection, StockMovement movement) throws SQLException {
        if (movement != null && !JdbcItemRepository.applyMovement(connection, movement)) {
            throw new IllegalArgumentException("O item não existe no catálogo.");
        }
    }

    private static PreparedStatement prepareInsert(
            Connection connection, String sql, Room room, long floorId, long roomTypeId)
            throws SQLException {
        PreparedStatement statement = connection.prepareStatement(sql);
        statement.setInt(1, room.getNumber());
        statement.setLong(2, floorId);
        statement.setLong(3, roomTypeId);
        return statement;
    }

    private static boolean isDuplicateKey(SQLException error) {
        return error.getErrorCode() == 2601 || error.getErrorCode() == 2627;
    }

    private static void rollback(Connection connection, Exception cause) {
        try {
            connection.rollback();
        } catch (SQLException rollbackError) {
            cause.addSuppressed(rollbackError);
        }
    }

    private static IllegalStateException persistenceError(SQLException error) {
        return new IllegalStateException(Database.NOT_AVAILABLE, error);
    }
}
