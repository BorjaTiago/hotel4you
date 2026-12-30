package pt.isep.hotel4you.domain;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * One load of a supplier stock file. It keeps the supplier, the time, the file format, the user
 * who loaded the file, the order number and date when present, and the entry movement of each
 * item of the file. It is the import report.
 */
public class StockImport {

    private final Long id;
    private final String supplierName;
    private final String supplierPartyId;
    private final LocalDateTime importedAt;
    private final StockFileFormat fileFormat;
    private final User user;
    private final List<StockMovement> movements;
    private final String orderNumber;
    private final LocalDate orderDate;

    /**
     * Creates a stock import.
     *
     * @param id the identifier, or null if the import is not saved yet
     * @param supplierName the supplier of the file
     * @param importedAt the date and time of the load
     * @param fileFormat the format of the file
     * @param user the user who loaded the file
     * @param movements the entry movement of each item, in the order of the file
     */
    public StockImport(Long id, String supplierName, LocalDateTime importedAt,
            StockFileFormat fileFormat, User user, List<StockMovement> movements) {
        this(id, supplierName, null, importedAt, fileFormat, user, movements, null, null);
    }

    /**
     * Creates a stock import linked to a supplier party.
     *
     * @param id the identifier, or null if the import is not saved yet
     * @param supplierName the supplier of the file
     * @param supplierPartyId the identifier of the supplier party, or null if there is none
     * @param importedAt the date and time of the load
     * @param fileFormat the format of the file
     * @param user the user who loaded the file
     * @param movements the entry movement of each item, in the order of the file
     */
    public StockImport(Long id, String supplierName, String supplierPartyId,
            LocalDateTime importedAt, StockFileFormat fileFormat, User user,
            List<StockMovement> movements) {
        this(id, supplierName, supplierPartyId, importedAt, fileFormat, user, movements, null,
                null);
    }

    /**
     * Creates a stock import with its supplier party and order header data.
     *
     * @param id the identifier, or null if the import is not saved yet
     * @param supplierName the supplier of the file
     * @param supplierPartyId the identifier of the supplier party, or null if there is none
     * @param importedAt the date and time of the load
     * @param fileFormat the format of the file
     * @param user the user who loaded the file
     * @param movements the entry movement of each item, in the order of the file
     * @param orderNumber the order number from the file header, or null
     * @param orderDate the order date from the file header, or null
     */
    @SuppressWarnings("java:S107")
    public StockImport(Long id, String supplierName, String supplierPartyId,
            LocalDateTime importedAt, StockFileFormat fileFormat, User user,
            List<StockMovement> movements, String orderNumber, LocalDate orderDate) {
        this.id = id;
        this.supplierName = supplierName;
        this.supplierPartyId = supplierPartyId;
        this.importedAt = importedAt;
        this.fileFormat = fileFormat;
        this.user = user;
        this.movements = List.copyOf(movements);
        this.orderNumber = orderNumber;
        this.orderDate = orderDate;
    }

    /**
     * Returns the identifier.
     *
     * @return the identifier, or null if the import is not saved yet
     */
    public Long getId() {
        return id;
    }

    /**
     * Returns the supplier of the file.
     *
     * @return the supplier name
     */
    public String getSupplierName() {
        return supplierName;
    }

    /**
     * Returns the identifier of the supplier party.
     *
     * @return the supplier party identifier, or null if there is none
     */
    public String getSupplierPartyId() {
        return supplierPartyId;
    }

    /**
     * Returns the key of the supplier for the import history filter (H4Y-203). Two suppliers can
     * have the same name, so the key is the supplier party identifier. An import saved before
     * the identifier was kept has none, so its key is the supplier name.
     *
     * @return the supplier party identifier, or the supplier name if there is no identifier
     */
    public String getSupplierKey() {
        if (supplierPartyId == null || supplierPartyId.isBlank()) {
            return supplierName;
        }
        return supplierPartyId;
    }

    /**
     * Returns the date and time of the load.
     *
     * @return the date and time
     */
    public LocalDateTime getImportedAt() {
        return importedAt;
    }

    /**
     * Returns the format of the file.
     *
     * @return the file format
     */
    public StockFileFormat getFileFormat() {
        return fileFormat;
    }

    /**
     * Returns the user who loaded the file.
     *
     * @return the user
     */
    public User getUser() {
        return user;
    }

    /**
     * Returns the entry movement of each item of the file.
     *
     * @return the movements, in the order of the file; the list cannot change
     */
    public List<StockMovement> getMovements() {
        return movements;
    }

    /**
     * Returns the order number from the supplier file header.
     *
     * @return the order number, or null if not present
     */
    public String getOrderNumber() {
        return orderNumber;
    }

    /**
     * Returns the order date from the supplier file header.
     *
     * @return the order date, or null if not present
     */
    public LocalDate getOrderDate() {
        return orderDate;
    }
}
