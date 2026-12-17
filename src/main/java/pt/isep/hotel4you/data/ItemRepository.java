package pt.isep.hotel4you.data;

import java.util.List;
import java.util.Optional;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;

/** Stores and finds the stock items of the hotel. */
public interface ItemRepository {

    /**
     * Finds an item by id.
     *
     * @param id the item id
     * @return the item, or empty if it does not exist
     * @throws IllegalStateException if the database is not available
     */
    Optional<StockItem> findById(long id);

    /**
     * Finds an item by name. The match is not case sensitive,
     * because the database uses the CI_AS collation.
     *
     * @param name the item name
     * @return the item, or empty if no item has this name
     * @throws IllegalStateException if the database is not available
     */
    Optional<StockItem> findByName(String name);

    /**
     * Finds the item that a supplier links to one of its item codes.
     *
     * @param supplierPartyId the identifier of the supplier party
     * @param supplierItemCode the code of the item at the supplier
     * @return the linked item, or empty if the supplier has no link for this code
     * @throws IllegalStateException if the database is not available
     */
    Optional<StockItem> findBySupplierItem(String supplierPartyId, String supplierItemCode);

    /**
     * Lists all items.
     *
     * @return the items ordered by name
     * @throws IllegalStateException if the database is not available
     */
    List<StockItem> findAll();

    /**
     * Saves a new item.
     *
     * @param item the new item, its id is ignored
     * @return the saved item with its new id
     * @throws DuplicateItemException if another item has this name
     * @throws IllegalStateException if the database is not available
     */
    StockItem save(StockItem item);

    /**
     * Changes the name and the unit of a saved item. The quantity stays the same.
     *
     * @param item the item with its id and new values
     * @return true if the item was changed, false if no item has this id
     * @throws DuplicateItemException if another item has this name
     * @throws IllegalStateException if the database is not available
     */
    boolean update(StockItem item);

    /**
     * Saves a stock movement and changes the stock of the item.
     * An {@link pt.isep.hotel4you.domain.MovementType#ENTRY} adds the quantity.
     * A {@link pt.isep.hotel4you.domain.MovementType#USE} or an
     * {@link pt.isep.hotel4you.domain.MovementType#EXIT} subtracts it.
     * Both changes are saved together, or none is saved.
     *
     * @param movement the movement, with the saved item, the type, the quantity, the exit reason,
     *        the date and the user
     * @return true if the movement was saved, false if no item has the id of the movement item
     * @throws NotEnoughStockException if the stock of the item would go below zero
     * @throws IllegalStateException if the database is not available
     */
    boolean addMovement(StockMovement movement);

    /**
     * Saves the load of a supplier file. For each movement it finds the item by the link of the
     * supplier party and the supplier item code. If there is no link, it finds the item by name
     * (case is not important); a missing item is created with the unit of the movement and
     * stock 0. Then it adds the quantity to the stock, saves an entry movement linked to the
     * import and saves the link, if the supplier party and the code are given and the link does
     * not exist. The import, the new items, the links, the movements and the stock are saved
     * together, or none is saved (RF-28, Q-10).
     *
     * @param stockImport the import, with the supplier, the time, the format, the user and one
     *        entry movement per file item; the ids of the import and of the items are ignored
     * @return the saved import with its id; each movement has the saved item with its stock
     *         after the import
     * @throws IllegalStateException if the database is not available; nothing is saved
     */
    StockImport saveImport(StockImport stockImport);

    /**
     * Lists all supplier file loads, the newest first, each with its entry movements in the
     * order of the file.
     *
     * @return the imports; the items have their stock of now
     * @throws IllegalStateException if the database is not available
     */
    List<StockImport> findImports();
}
