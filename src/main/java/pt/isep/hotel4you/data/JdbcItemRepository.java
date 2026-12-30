package pt.isep.hotel4you.data;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import pt.isep.hotel4you.domain.ExitReason;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.Role;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.StockPricing;
import pt.isep.hotel4you.domain.StockUnit;
import pt.isep.hotel4you.domain.User;

/**
 * Stores and finds stock items in the SQL Server tables {@code items}, {@code stock_movements}
 * and {@code stock_imports}.
 */
public class JdbcItemRepository implements ItemRepository {

    /**
     * The SQL Server error of a failed CHECK or FOREIGN KEY constraint. In the stock UPDATE
     * only the CHECK {@code stock_quantity >= 0} can fail.
     */
    private static final int CONSTRAINT_FAILED = 547;

    private final Database database;

    /**
     * Creates the repository.
     *
     * @param database the database to read from and write to
     */
    public JdbcItemRepository(Database database) {
        this.database = database;
    }

    @Override
    public Optional<StockItem> findById(long id) {
        String sql = """
                SELECT id, name, unit, stock_quantity, unit_price, tax_percent, tax_location
                FROM items WHERE id = ?
                """;
        return findOne(sql, id);
    }

    @Override
    public Optional<StockItem> findByName(String name) {
        String sql = """
                SELECT id, name, unit, stock_quantity, unit_price, tax_percent, tax_location
                FROM items WHERE name = ?
                """;
        return findOne(sql, name);
    }

    @Override
    public Optional<StockItem> findBySupplierItem(String supplierPartyId, String supplierItemCode) {
        String sql = """
                SELECT i.id, i.name, i.unit, i.stock_quantity, i.unit_price, i.tax_percent,
                       i.tax_location
                FROM supplier_item_links l
                JOIN items i ON i.id = l.item_id
                WHERE l.supplier_party_id = ? AND l.supplier_item_code = ?
                """;
        return findOne(sql, supplierPartyId, supplierItemCode);
    }

    @Override
    public List<StockItem> findAll() {
        String sql = """
                SELECT id, name, unit, stock_quantity, unit_price, tax_percent, tax_location
                FROM items ORDER BY name
                """;
        List<StockItem> items = new ArrayList<>();
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                items.add(toItem(rows));
            }
            return items;
        } catch (SQLException e) {
            throw new IllegalStateException(Database.NOT_AVAILABLE, e);
        }
    }

    @Override
    public StockItem save(StockItem item) {
        String sql = """
                INSERT INTO items (name, unit, stock_quantity)
                OUTPUT INSERTED.id
                VALUES (?, ?, ?)
                """;
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql, item.getName(),
                        item.getUnit().name(), item.getStockQuantity());
                ResultSet row = statement.executeQuery()) {
            row.next();
            return new StockItem(row.getLong("id"), item.getName(), item.getUnit(),
                    item.getStockQuantity());
        } catch (SQLException e) {
            if (isDuplicateKey(e)) {
                throw new DuplicateItemException();
            }
            throw new IllegalStateException(Database.NOT_AVAILABLE, e);
        }
    }

    @Override
    public boolean update(StockItem item) {
        String sql = "UPDATE items SET name = ?, unit = ? WHERE id = ?";
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql, item.getName(),
                        item.getUnit().name(), item.getId())) {
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            if (isDuplicateKey(e)) {
                throw new DuplicateItemException();
            }
            throw new IllegalStateException(Database.NOT_AVAILABLE, e);
        }
    }

    /**
     * {@inheritDoc}
     *
     * <p>When a statement fails, the method calls a rollback, so the stock does not change.
     * The CHECK {@code stock_quantity >= 0} refuses a stock below zero (SQL error 547), also when
     * another user lowered the stock at the same time. Every other SQL error shows the
     * "not available" message.
     */
    @Override
    public boolean addMovement(StockMovement movement) {
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            return saveMovement(connection, movement);
        } catch (SQLException e) {
            throw new IllegalStateException(Database.NOT_AVAILABLE, e);
        }
    }

    private static boolean saveMovement(Connection connection, StockMovement movement)
            throws SQLException {
        try {
            if (!applyMovement(connection, movement)) {
                connection.rollback();
                return false;
            }
            connection.commit();
            return true;
        } catch (SQLException | RuntimeException e) {
            connection.rollback();
            throw e;
        }
    }

    /**
     * Changes the stock of the item and inserts the movement, on an open transaction. The caller
     * commits or rolls back. The room items use it too (H4Y-190).
     *
     * @param connection the connection, with auto-commit off
     * @param movement the movement to save
     * @return true if the movement was saved, false if no item has the id of the movement item
     * @throws NotEnoughStockException if the stock of the item would go below zero
     * @throws SQLException if a statement fails
     */
    static boolean applyMovement(Connection connection, StockMovement movement) throws SQLException {
        if (!updateStock(connection, movement)) {
            return false;
        }
        insertMovement(connection, movement);
        return true;
    }

    private static boolean updateStock(Connection connection, StockMovement movement)
            throws SQLException {
        String sql = "UPDATE items SET stock_quantity = stock_quantity + ? WHERE id = ?";
        try (PreparedStatement statement = Database.prepare(connection, sql,
                stockChange(movement), movement.getItem().getId())) {
            return statement.executeUpdate() > 0;
        } catch (SQLException e) {
            if (e.getErrorCode() == CONSTRAINT_FAILED) {
                throw new NotEnoughStockException();
            }
            throw e;
        }
    }

    /** Gives the quantity to add to the stock: positive for an entry, negative for a use or an exit. */
    private static int stockChange(StockMovement movement) {
        return movement.getType() == MovementType.ENTRY
                ? movement.getQuantity() : -movement.getQuantity();
    }

    private static void insertMovement(Connection connection, StockMovement movement)
            throws SQLException {
        String sql = """
                INSERT INTO stock_movements (item_id, type, exit_reason, quantity, moved_at, user_id)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = Database.prepare(connection, sql,
                movement.getItem().getId(), typeCode(movement.getType()),
                reasonCode(movement.getExitReason()), movement.getQuantity(),
                movement.getDateTime(), movement.getUser().getId())) {
            statement.executeUpdate();
        }
    }

    /** Gives the code of the type in the {@code stock_movements.type} column. */
    private static String typeCode(MovementType type) {
        return switch (type) {
            case ENTRY -> "in";
            case USE -> "use";
            case EXIT -> "out";
        };
    }

    /** Gives the code of the reason in the {@code stock_movements.exit_reason} column, or null. */
    private static String reasonCode(ExitReason reason) {
        if (reason == null) {
            return null;
        }
        return switch (reason) {
            case DISCARD -> "discard";
            case RETURN -> "return";
            case LOSS -> "loss";
        };
    }

    /**
     * {@inheritDoc}
     *
     * <p>All statements run in one transaction. The item is read with an update lock, so two
     * imports of the same new item at the same time do not create it twice. When a statement
     * fails, the method calls a rollback, so nothing is saved.
     */
    @Override
    public StockImport saveImport(StockImport stockImport) {
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try {
                StockImport saved = insertImport(connection, stockImport);
                connection.commit();
                return saved;
            } catch (SQLException | RuntimeException e) {
                connection.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new IllegalStateException(Database.NOT_AVAILABLE, e);
        }
    }

    private static StockImport insertImport(Connection connection, StockImport stockImport)
            throws SQLException {
        String sql = """
                INSERT INTO stock_imports (loaded_at, user_id, supplier_name, file_format,
                                           supplier_party_id, order_number, order_date)
                OUTPUT INSERTED.id
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """;
        String partyId = isPresent(stockImport.getSupplierPartyId())
                ? stockImport.getSupplierPartyId() : null;
        String orderNumber = isPresent(stockImport.getOrderNumber())
                ? stockImport.getOrderNumber() : null;
        LocalDate orderDate = stockImport.getOrderDate();
        long importId;
        try (PreparedStatement statement = Database.prepare(connection, sql,
                stockImport.getImportedAt(), stockImport.getUser().getId(),
                stockImport.getSupplierName(), formatCode(stockImport.getFileFormat()), partyId,
                orderNumber, orderDate);
                ResultSet row = statement.executeQuery()) {
            row.next();
            importId = row.getLong("id");
        }
        String supplierPartyId = stockImport.getSupplierPartyId();
        List<StockMovement> saved = new ArrayList<>();
        int lineNumber = 1;
        for (StockMovement movement : stockImport.getMovements()) {
            saved.add(insertImportEntry(connection, importId, supplierPartyId, lineNumber++,
                    movement));
        }
        return new StockImport(importId, stockImport.getSupplierName(), supplierPartyId,
                stockImport.getImportedAt(), stockImport.getFileFormat(), stockImport.getUser(),
                saved).withOrder(orderNumber, orderDate);
    }

    private static StockMovement insertImportEntry(Connection connection, long importId,
            String supplierPartyId, int lineNumber, StockMovement movement) throws SQLException {
        String supplierItemCode = movement.getSupplierItemCode();
        boolean hasLink = isPresent(supplierPartyId) && isPresent(supplierItemCode);
        StockItem item = hasLink ? lockItemByLink(connection, supplierPartyId, supplierItemCode)
                : null;
        if (item == null) {
            item = lockItem(connection, movement.getItem().getName());
        }
        if (item == null) {
            item = insertItem(connection, movement.getItem());
        } else if (item.getUnit() != movement.getItem().getUnit()) {
            throw new IllegalArgumentException("A unidade da linha " + lineNumber
                    + " não é a unidade do item " + item.getName() + ".");
        }
        BigDecimal unitPrice = movement.getUnitPrice();
        BigDecimal taxPercent = movement.getTaxPercent();
        String taxLocation = isPresent(movement.getTaxLocation()) ? movement.getTaxLocation() : null;
        if (unitPrice != null) {
            String update = """
                    UPDATE items
                    SET stock_quantity = stock_quantity + ?, unit_price = ?, tax_percent = ?,
                        tax_location = ?
                    WHERE id = ?
                    """;
            try (PreparedStatement statement = Database.prepare(connection, update,
                    movement.getQuantity(), unitPrice, taxPercent, taxLocation, item.getId())) {
                statement.executeUpdate();
            }
        } else {
            String update = "UPDATE items SET stock_quantity = stock_quantity + ? WHERE id = ?";
            try (PreparedStatement statement = Database.prepare(connection, update,
                    movement.getQuantity(), item.getId())) {
                statement.executeUpdate();
            }
        }
        String insert = """
                INSERT INTO stock_movements (item_id, type, quantity, moved_at, user_id, import_id,
                                             unit_price, tax_percent, tax_location)
                VALUES (?, 'in', ?, ?, ?, ?, ?, ?, ?)
                """;
        try (PreparedStatement statement = Database.prepare(connection, insert, item.getId(),
                movement.getQuantity(), movement.getDateTime(), movement.getUser().getId(),
                importId, unitPrice, taxPercent, taxLocation)) {
            statement.executeUpdate();
        }
        if (hasLink) {
            insertLinkIfMissing(connection, item.getId(), supplierPartyId, supplierItemCode);
        }
        BigDecimal latestPrice = unitPrice != null ? unitPrice : item.getUnitPrice();
        BigDecimal latestTax = unitPrice != null ? taxPercent : item.getTaxPercent();
        String latestLocation = unitPrice != null ? taxLocation : item.getTaxLocation();
        StockItem changed = new StockItem(item.getId(), item.getName(), item.getUnit(),
                item.getStockQuantity() + movement.getQuantity(), latestPrice, latestTax,
                latestLocation);
        return StockMovement.importedEntry(changed, movement.getQuantity(), movement.getDateTime(),
                movement.getUser(), supplierItemCode,
                new StockPricing(unitPrice, taxPercent, taxLocation));
    }

    private static boolean isPresent(String text) {
        return text != null && !text.isBlank();
    }

    /** Reads the item of this supplier code and locks its rows until the end of the transaction. */
    private static StockItem lockItemByLink(Connection connection, String supplierPartyId,
            String supplierItemCode) throws SQLException {
        String sql = """
                SELECT i.id, i.name, i.unit, i.stock_quantity, i.unit_price, i.tax_percent,
                       i.tax_location
                FROM supplier_item_links l WITH (UPDLOCK, HOLDLOCK)
                JOIN items i WITH (UPDLOCK, HOLDLOCK) ON i.id = l.item_id
                WHERE l.supplier_party_id = ? AND l.supplier_item_code = ?
                """;
        try (PreparedStatement statement = Database.prepare(connection, sql, supplierPartyId,
                supplierItemCode);
                ResultSet row = statement.executeQuery()) {
            return row.next() ? toItem(row) : null;
        }
    }

    /**
     * Reads the item with this name, without case, and locks its row until the end of the
     * transaction. If several items match, the one with the lowest id wins.
     */
    private static StockItem lockItem(Connection connection, String name) throws SQLException {
        String sql = """
                SELECT TOP 1 id, name, unit, stock_quantity, unit_price, tax_percent, tax_location
                FROM items WITH (UPDLOCK, HOLDLOCK)
                WHERE UPPER(name) = UPPER(?)
                ORDER BY id ASC
                """;
        try (PreparedStatement statement = Database.prepare(connection, sql, name);
                ResultSet row = statement.executeQuery()) {
            return row.next() ? toItem(row) : null;
        }
    }

    private static void insertLinkIfMissing(Connection connection, Long itemId,
            String supplierPartyId, String supplierItemCode) throws SQLException {
        String sql = """
                IF NOT EXISTS (SELECT 1 FROM supplier_item_links
                               WHERE supplier_party_id = ? AND supplier_item_code = ?)
                    INSERT INTO supplier_item_links (item_id, supplier_party_id, supplier_item_code)
                    VALUES (?, ?, ?)
                """;
        try (PreparedStatement statement = Database.prepare(connection, sql, supplierPartyId,
                supplierItemCode, itemId, supplierPartyId, supplierItemCode)) {
            statement.executeUpdate();
        }
    }

    private static StockItem insertItem(Connection connection, StockItem item)
            throws SQLException {
        String sql = """
                INSERT INTO items (name, unit, stock_quantity)
                OUTPUT INSERTED.id
                VALUES (?, ?, 0)
                """;
        try (PreparedStatement statement = Database.prepare(connection, sql, item.getName(),
                item.getUnit().name());
                ResultSet row = statement.executeQuery()) {
            row.next();
            return new StockItem(row.getLong("id"), item.getName(), item.getUnit(), 0);
        }
    }

    /** Gives the code of the format in the {@code stock_imports.file_format} column. */
    private static String formatCode(StockFileFormat format) {
        return format.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public List<StockImport> findImports() {
        String sql = """
                SELECT i.id, i.loaded_at, i.supplier_name, i.supplier_party_id, i.file_format,
                       i.order_number, i.order_date,
                       u.id AS user_id, u.name AS user_name, u.username, u.password_hash,
                       r.name AS role,
                       m.quantity, m.moved_at,
                       m.unit_price AS move_unit_price, m.tax_percent AS move_tax_percent,
                       m.tax_location AS move_tax_location,
                       it.id AS item_id, it.name AS item_name, it.unit, it.stock_quantity,
                       it.unit_price AS item_unit_price, it.tax_percent AS item_tax_percent,
                       it.tax_location AS item_tax_location
                FROM stock_imports i
                JOIN users u ON u.id = i.user_id
                JOIN roles r ON r.id = u.role_id
                LEFT JOIN stock_movements m ON m.import_id = i.id
                LEFT JOIN items it ON it.id = m.item_id
                ORDER BY i.loaded_at DESC, i.id DESC, m.id
                """;
        Map<Long, ImportRows> imports = new LinkedHashMap<>();
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql);
                ResultSet rows = statement.executeQuery()) {
            while (rows.next()) {
                ImportRows found = imports.get(rows.getLong("id"));
                if (found == null) {
                    found = new ImportRows(rows);
                    imports.put(found.id, found);
                }
                found.addMovement(rows);
            }
        } catch (SQLException e) {
            throw new IllegalStateException(Database.NOT_AVAILABLE, e);
        }
        return imports.values().stream().map(ImportRows::toImport).toList();
    }

    /** Collects the rows of one import of {@link #findImports}. */
    private static final class ImportRows {

        private final long id;
        private final LocalDateTime importedAt;
        private final String supplierName;
        private final String supplierPartyId;
        private final StockFileFormat fileFormat;
        private final String orderNumber;
        private final LocalDate orderDate;
        private final User user;
        private final List<StockMovement> movements = new ArrayList<>();

        private ImportRows(ResultSet row) throws SQLException {
            id = row.getLong("id");
            importedAt = row.getObject("loaded_at", LocalDateTime.class);
            supplierName = row.getString("supplier_name");
            supplierPartyId = row.getString("supplier_party_id");
            fileFormat = StockFileFormat.valueOf(
                    row.getString("file_format").toUpperCase(Locale.ROOT));
            orderNumber = row.getString("order_number");
            orderDate = row.getObject("order_date", LocalDate.class);
            user = JdbcUserRepository.createUser(row.getLong("user_id"),
                    row.getString("user_name"), row.getString("username"),
                    row.getString("password_hash"), Role.valueOf(row.getString("role")));
        }

        /** Adds the movement of the row. A row of an import without movements has none. */
        private void addMovement(ResultSet row) throws SQLException {
            long itemId = row.getLong("item_id");
            if (row.wasNull()) {
                return;
            }
            StockItem item = new StockItem(itemId, row.getString("item_name"),
                    StockUnit.fromStorage(row.getString("unit")), row.getInt("stock_quantity"),
                    row.getBigDecimal("item_unit_price"), row.getBigDecimal("item_tax_percent"),
                    row.getString("item_tax_location"));
            movements.add(StockMovement.importedEntry(item, row.getInt("quantity"),
                    row.getObject("moved_at", LocalDateTime.class), user, null,
                    new StockPricing(row.getBigDecimal("move_unit_price"),
                            row.getBigDecimal("move_tax_percent"),
                            row.getString("move_tax_location"))));
        }

        private StockImport toImport() {
            return new StockImport(id, supplierName, supplierPartyId, importedAt, fileFormat, user,
                    movements).withOrder(orderNumber, orderDate);
        }
    }

    private Optional<StockItem> findOne(String sql, Object... values) {
        try (Connection connection = database.connect();
                PreparedStatement statement = Database.prepare(connection, sql, values);
                ResultSet rows = statement.executeQuery()) {
            if (!rows.next()) {
                return Optional.empty();
            }
            return Optional.of(toItem(rows));
        } catch (SQLException e) {
            throw new IllegalStateException(Database.NOT_AVAILABLE, e);
        }
    }

    private static boolean isDuplicateKey(SQLException error) {
        return error.getErrorCode() == 2601 || error.getErrorCode() == 2627;
    }

    private static StockItem toItem(ResultSet row) throws SQLException {
        return new StockItem(row.getLong("id"), row.getString("name"),
                StockUnit.fromStorage(row.getString("unit")), row.getInt("stock_quantity"),
                row.getBigDecimal("unit_price"), row.getBigDecimal("tax_percent"),
                row.getString("tax_location"));
    }
}
