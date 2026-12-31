package pt.isep.hotel4you.data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.StockPricing;

/** Keeps stock items in memory. Unit tests use it instead of the database. */
public class InMemoryItemRepository implements ItemRepository {

    private final Map<Long, StockItem> items = new HashMap<>();
    private final List<StockMovement> movements = new ArrayList<>();
    private final List<StockImport> imports = new ArrayList<>();
    private final Map<String, Long> links = new LinkedHashMap<>();
    private long nextId = 1;
    private long nextImportId = 1;
    private boolean failImport;

    @Override
    public Optional<StockItem> findById(long id) {
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public Optional<StockItem> findByName(String name) {
        return items.values().stream()
                .filter(item -> item.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    @Override
    public Optional<StockItem> findBySupplierItem(String supplierPartyId, String supplierItemCode) {
        return Optional.ofNullable(links.get(linkKey(supplierPartyId, supplierItemCode)))
                .map(items::get);
    }

    private static String linkKey(String supplierPartyId, String supplierItemCode) {
        return supplierPartyId + "\0" + supplierItemCode;
    }

    private static boolean isPresent(String text) {
        return text != null && !text.isBlank();
    }

    @Override
    public List<StockItem> findAll() {
        return new ArrayList<>(items.values());
    }

    @Override
    public StockItem save(StockItem item) {
        StockItem saved = new StockItem(nextId++, item.getName(), item.getUnit(),
                item.getStockQuantity());
        items.put(saved.getId(), saved);
        return saved;
    }

    @Override
    public boolean update(StockItem item) {
        if (!items.containsKey(item.getId())) {
            return false;
        }
        items.put(item.getId(), item);
        return true;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Like the CHECK of the database, it refuses a stock below zero.
     */
    @Override
    public boolean addMovement(StockMovement movement) {
        Long id = movement.getItem().getId();
        StockItem item = id == null ? null : items.get(id);
        if (item == null) {
            return false;
        }
        int change = movement.getType() == MovementType.ENTRY
                ? movement.getQuantity() : -movement.getQuantity();
        int newStock = item.getStockQuantity() + change;
        if (newStock < 0) {
            throw new NotEnoughStockException();
        }
        items.put(item.getId(), new StockItem(item.getId(), item.getName(), item.getUnit(),
                newStock, item.getUnitPrice(), item.getTaxPercent(), item.getTaxLocation()));
        movements.add(movement);
        return true;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Like the database transaction, it saves all items, movements and the import, or
     * nothing. It finds an item by name without case; a missing item starts with stock 0.
     */
    @Override
    public StockImport saveImport(StockImport stockImport) {
        if (failImport) {
            failImport = false;
            throw new IllegalStateException(Database.NOT_AVAILABLE);
        }
        Map<Long, StockItem> newItems = new HashMap<>(items);
        Map<String, Long> newLinks = new LinkedHashMap<>(links);
        long newNextId = nextId;
        String supplierPartyId = stockImport.getSupplierPartyId();
        List<StockMovement> saved = new ArrayList<>();
        int lineNumber = 1;
        for (StockMovement movement : stockImport.getMovements()) {
            StockItem given = movement.getItem();
            String supplierItemCode = movement.getSupplierItemCode();
            boolean hasLink = isPresent(supplierPartyId) && isPresent(supplierItemCode);
            String key = hasLink ? linkKey(supplierPartyId, supplierItemCode) : null;
            StockItem item = hasLink && newLinks.containsKey(key)
                    ? newItems.get(newLinks.get(key)) : null;
            if (item == null) {
                item = newItems.values().stream()
                        .filter(other -> other.getName().equalsIgnoreCase(given.getName()))
                        .min(Comparator.comparingLong(StockItem::getId))
                        .orElse(null);
            }
            if (item == null) {
                item = new StockItem(newNextId++, given.getName(), given.getUnit(), 0);
            } else if (item.getUnit() != given.getUnit()) {
                throw new IllegalArgumentException("A unidade da linha " + lineNumber
                        + " não é a unidade do item " + item.getName() + ".");
            }
            lineNumber++;
            if (hasLink) {
                newLinks.putIfAbsent(key, item.getId());
            }
            java.math.BigDecimal unitPrice = movement.getUnitPrice();
            java.math.BigDecimal taxPercent = movement.getTaxPercent();
            String taxLocation = isPresent(movement.getTaxLocation())
                    ? movement.getTaxLocation() : null;
            java.math.BigDecimal latestPrice = unitPrice != null ? unitPrice : item.getUnitPrice();
            java.math.BigDecimal latestTax = unitPrice != null ? taxPercent : item.getTaxPercent();
            String latestLocation = unitPrice != null ? taxLocation : item.getTaxLocation();
            StockItem changed = new StockItem(item.getId(), item.getName(), item.getUnit(),
                    item.getStockQuantity() + movement.getQuantity(), latestPrice, latestTax,
                    latestLocation);
            newItems.put(changed.getId(), changed);
            saved.add(StockMovement.importedEntry(changed, movement.getQuantity(),
                    movement.getDateTime(), movement.getUser(), supplierItemCode,
                    new StockPricing(unitPrice, taxPercent, taxLocation)));
        }
        String orderNumber = isPresent(stockImport.getOrderNumber())
                ? stockImport.getOrderNumber() : null;
        StockImport result = new StockImport(nextImportId++, stockImport.getSupplierName(),
                supplierPartyId, stockImport.getImportedAt(), stockImport.getFileFormat(),
                stockImport.getUser(), saved)
                .withOrder(orderNumber, stockImport.getOrderDate());
        items.clear();
        items.putAll(newItems);
        links.clear();
        links.putAll(newLinks);
        nextId = newNextId;
        movements.addAll(saved);
        imports.add(result);
        return result;
    }

    /**
     * {@inheritDoc}
     *
     * <p>The newest import comes first; for the same time, the higher id comes first.
     */
    @Override
    public List<StockImport> findImports() {
        List<StockImport> newestFirst = new ArrayList<>(imports);
        newestFirst.sort((a, b) -> {
            int byTime = b.getImportedAt().compareTo(a.getImportedAt());
            return byTime != 0 ? byTime : Long.compare(b.getId(), a.getId());
        });
        return newestFirst;
    }

    /**
     * Makes the next {@link #saveImport} fail like a database that is not available.
     * Nothing is saved.
     */
    public void failNextImport() {
        failImport = true;
    }

    /**
     * Returns a copy of the saved movements, in the order of saving.
     *
     * @return the movements
     */
    public List<StockMovement> movements() {
        return List.copyOf(movements);
    }

    /**
     * Returns how many supplier item links are stored.
     *
     * @return the number of links
     */
    public int linkCount() {
        return links.size();
    }

    /**
     * Returns how many items are stored.
     *
     * @return the number of items
     */
    public int count() {
        return items.size();
    }
}
