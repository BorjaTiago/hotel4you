package pt.isep.hotel4you.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import pt.isep.hotel4you.data.DuplicateItemException;
import pt.isep.hotel4you.data.ItemRepository;
import pt.isep.hotel4you.data.NotEnoughStockException;
import pt.isep.hotel4you.domain.ExitReason;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.Permission;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.StockPricing;
import pt.isep.hotel4you.domain.StockUnit;
import pt.isep.hotel4you.domain.User;

/**
 * Creates, edits and lists the stock items and records stock entries, uses and exits.
 * Only a manager may do this. The receptionist and the manager may also import a supplier
 * stock file and read the imports (RF-28).
 */
public class StockService {

    private static final int MAX_NAME_LENGTH = 100;
    /** The column {@code stock_imports.supplier_name} is a VARCHAR(100). */
    private static final int MAX_SUPPLIER_LENGTH = 100;
    /** The largest quantity of one movement. The column {@code stock_movements.quantity} is a SMALLINT. */
    private static final int MAX_MOVEMENT_QUANTITY = 32767;
    /** The first item or line of a file is number 1. */
    private static final int FIRST_LINE_NUMBER = 1;
    private static final int MIN_MOVEMENT_QUANTITY = 1;
    private static final int NO_STOCK = 0;
    private static final String NOT_ENOUGH_STOCK = "A quantidade é maior que o stock do item.";

    private final ItemRepository itemRepository;
    /** One reader for each {@link StockFileFormat}. */
    private final Map<StockFileFormat, StockFileReader> readers = new EnumMap<>(StockFileFormat.class);

    /**
     * Creates the service. It reads supplier XML and JSON files.
     *
     * @param itemRepository the item store
     */
    public StockService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
        List.of(new XmlStockFileReader(), new JsonStockFileReader())
                .forEach(reader -> readers.put(reader.format(), reader));
    }

    /**
     * Imports a supplier stock file (RF-28, Q-10). The extension of the file name gives the
     * format. The service reads and checks all items first: if one item is not valid, it
     * refuses the whole file and the stock does not change. Then it saves, in one transaction,
     * the import, an entry movement with the date and time of now for each item, and the new
     * stock. An item that is not in the catalogue is created with the unit of the file. When an
     * item is already in the catalogue with a different unit, the service refuses the whole file.
     *
     * @param file the path of the file, for example "entrega.xml"; the file is read as UTF-8
     * @param user the logged-in user who loads the file
     * @return the saved import, the report: the supplier, the time, the format, the user and
     *         one entry movement per item, in the order of the file
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws IllegalArgumentException if no file is chosen, the extension is not ".xml" or
     *         ".json", the file cannot be read, the file is not
     *         valid or does not follow the format, the supplier is blank or longer than 100
     *         characters, an item name is blank or longer than 100 characters, a unit is missing,
     *         unsupported or conflicts with the catalogue item unit, or a quantity is 0 or less
     *         or above {@value #MAX_MOVEMENT_QUANTITY}
     * @throws IllegalStateException if the database is not available; nothing is saved
     */
    public StockImport importStock(String file, User user) {
        return confirmImport(prepareImport(file, user), user);
    }

    /**
     * Reads and checks a supplier stock file and gives the preview of the import (UC-15 step 4,
     * teacher feedback of 2026-10-30). It saves nothing: the user reviews the items and
     * quantities, then confirms with {@link #confirmImport} or cancels.
     *
     * @param file the path of the file, for example "entrega.xml"; the file is read as UTF-8
     * @param user the logged-in user who loads the file
     * @return the preview: an import with no id and one entry movement per item, in the order
     *         of the file. Every item must have a valid {@link StockUnit} that matches the
     *         catalogue item when the item already exists; a unit conflict refuses the file.
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws IllegalArgumentException for the same file errors as {@link #importStock}
     * @throws IllegalStateException if the database is not available
     */
    public StockImport prepareImport(String file, User user) {
        checkImport(user);
        if (file == null || file.isBlank()) {
            throw new IllegalArgumentException("Escolha um ficheiro.");
        }
        String path = file.trim();
        StockFileFormat format = StockFileFormat.fromFileName(path);
        List<StockFileLine> lines = readers.get(format).read(readFile(path));
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("O ficheiro não tem itens.");
        }
        String supplier = checkText(lines.get(0).supplierName(), "fornecedor", MAX_SUPPLIER_LENGTH);
        String partyId = lines.get(0).supplierPartyId();
        String orderNumber = lines.get(0).orderNumber();
        LocalDate orderDate = lines.get(0).orderDate();
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        Map<String, StockUnit> unitsByCode = new HashMap<>();
        Map<String, StockUnit> unitsByName = new HashMap<>();
        List<StockMovement> entries = IntStream.range(0, lines.size())
                .mapToObj(i -> {
                    int lineNumber = i + FIRST_LINE_NUMBER;
                    StockFileLine line = lines.get(i);
                    if (!Objects.equals(partyId, line.supplierPartyId())) {
                        throw new IllegalArgumentException("O ficheiro só pode ter um fornecedor.");
                    }
                    StockMovement resolved = withCatalogueItem(
                            toEntry(line, lineNumber, supplier, now, user),
                            partyId, lineNumber, now, user);
                    checkFileUnit(resolved, unitsByCode, unitsByName);
                    return resolved;
                })
                .toList();
        return new StockImport(null, supplier, partyId, now, format, user, entries)
                .withOrder(orderNumber, orderDate);
    }

    /**
     * Saves a reviewed preview (UC-15 steps 5 and 6). The service checks the permission and the
     * data again and does not read the file again, so it saves the items and quantities that the
     * user saw. The import, the new items, the entry movements and the new stock are saved in
     * one transaction, with the user who confirms and the date and time of now.
     *
     * @param preview the preview from {@link #prepareImport}
     * @param user the logged-in user who confirms
     * @return the saved import, the report
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws IllegalArgumentException if there is no preview, the preview is already saved, it
     *         has no items, or its data is not valid
     * @throws IllegalStateException if the database is not available; nothing is saved
     */
    public StockImport confirmImport(StockImport preview, User user) {
        checkImport(user);
        if (preview == null) {
            throw new IllegalArgumentException("Carregue um ficheiro antes de confirmar.");
        }
        if (preview.getId() != null) {
            throw new IllegalArgumentException("Esta importação já foi guardada.");
        }
        if (preview.getMovements().isEmpty()) {
            throw new IllegalArgumentException("O ficheiro não tem itens.");
        }
        String supplier = checkText(preview.getSupplierName(), "fornecedor", MAX_SUPPLIER_LENGTH);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        List<StockMovement> reviewed = preview.getMovements();
        Map<String, StockUnit> unitsByCode = new HashMap<>();
        Map<String, StockUnit> unitsByName = new HashMap<>();
        List<StockMovement> entries = IntStream.range(0, reviewed.size())
                .mapToObj(i -> {
                    int lineNumber = i + FIRST_LINE_NUMBER;
                    StockMovement resolved = withCatalogueItem(
                            toEntry(reviewedLine(reviewed.get(i), preview, supplier),
                                    lineNumber, supplier, now, user),
                            preview.getSupplierPartyId(), lineNumber, now, user);
                    checkFileUnit(resolved, unitsByCode, unitsByName);
                    return resolved;
                })
                .toList();
        return itemRepository.saveImport(new StockImport(null, supplier,
                preview.getSupplierPartyId(), now, preview.getFileFormat(), user, entries)
                .withOrder(preview.getOrderNumber(), preview.getOrderDate()));
    }

    /**
     * Lists the supplier file imports, the newest first, each with its entry movements.
     *
     * @param user the logged-in user who asks
     * @return the imports; the items have their stock of now
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<StockImport> listImports(User user) {
        checkImport(user);
        return itemRepository.findImports();
    }

    /**
     * Lists the supplier file imports of one supplier, the newest first (H4Y-203).
     *
     * @param user the logged-in user who asks
     * @param supplierKey the supplier key of {@link StockImport#getSupplierKey()}, or null for
     *     the imports of all suppliers
     * @return the imports of the supplier, or all imports if the key is null
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<StockImport> listImports(User user, String supplierKey) {
        List<StockImport> imports = listImports(user);
        if (supplierKey == null) {
            return imports;
        }
        return imports.stream()
                .filter(stockImport -> supplierKey.equals(stockImport.getSupplierKey()))
                .toList();
    }

    /**
     * Lists the suppliers that have imports, for the filter of the import history (H4Y-203).
     * Each supplier shows once, with the name of its newest import, sorted by name. When two
     * suppliers have the same name (case ignored), each one with a party identifier shows the
     * identifier after the name, for example "ProductHero (11PT920)".
     *
     * @param user the logged-in user who asks
     * @return the suppliers; empty if there is no import
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<ImportSupplier> listImportSuppliers(User user) {
        Map<String, ImportSupplier> suppliers = new LinkedHashMap<>();
        for (StockImport stockImport : listImports(user)) {
            suppliers.putIfAbsent(stockImport.getSupplierKey(), new ImportSupplier(
                    stockImport.getSupplierKey(), stockImport.getSupplierName()));
        }
        Map<String, Long> nameCount = suppliers.values().stream().collect(Collectors.groupingBy(
                supplier -> supplier.name().toLowerCase(Locale.ROOT), Collectors.counting()));
        return suppliers.values().stream()
                .sorted(Comparator.comparing(ImportSupplier::name, String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(ImportSupplier::key))
                .map(supplier -> nameCount.get(supplier.name().toLowerCase(Locale.ROOT)) > 1
                        && !supplier.key().equals(supplier.name())
                        ? new ImportSupplier(supplier.key(),
                                supplier.name() + " (" + supplier.key() + ")")
                        : supplier)
                .toList();
    }

    /**
     * Gives the report of one supplier file import (H4Y-129): the supplier, the time, the
     * format, the user and the entry movement of each imported item. A valid file imports
     * every item (Q-10), so the report has no rejected items.
     *
     * @param importId the id of the import
     * @param user the logged-in user who asks
     * @return the import with its entry movements, in the order of the file
     * @throws AccessDeniedException if the user is not a receptionist or a manager
     * @throws StockImportNotFoundException if no import has this id
     * @throws IllegalStateException if the database is not available
     */
    public StockImport getImport(long importId, User user) {
        checkImport(user);
        return itemRepository.findImports().stream()
                .filter(saved -> saved.getId() != null && saved.getId() == importId)
                .findFirst()
                .orElseThrow(StockImportNotFoundException::new);
    }

    /**
     * Gives the entry with the name and the unit of the catalogue item, and refuses the file when
     * the line unit differs from the catalogue unit (H4Y-196, G12). The item that the supplier
     * links to the code comes first, then the item with the same name (case is not important).
     */
    private StockMovement withCatalogueItem(StockMovement entry, String supplierPartyId,
            int lineNumber, LocalDateTime now, User user) {
        StockItem item = entry.getItem();
        String code = entry.getSupplierItemCode();
        return resolveCatalogueItem(supplierPartyId, code, item.getName())
                .map(saved -> {
                    if (saved.getUnit() != item.getUnit()) {
                        throw new IllegalArgumentException("A unidade da linha " + lineNumber
                                + " não é a unidade do item " + saved.getName() + ".");
                    }
                    return StockMovement.importedEntry(
                            new StockItem(null, saved.getName(), saved.getUnit(), NO_STOCK,
                                    entry.getUnitPrice(), entry.getTaxPercent(),
                                    entry.getTaxLocation()),
                            entry.getQuantity(), now, user, code, entry.getPricing());
                })
                .orElse(entry);
    }

    /**
     * Checks that the same item does not appear with different units in the same file
     * (H4Y-196, G20). Two lines refer to the same item when they share the supplier item code or
     * the item name (case is not important).
     */
    private static void checkFileUnit(StockMovement entry, Map<String, StockUnit> unitsByCode,
            Map<String, StockUnit> unitsByName) {
        StockUnit unit = entry.getItem().getUnit();
        String code = entry.getSupplierItemCode();
        if (code != null && !code.isBlank()) {
            StockUnit previousByCode = unitsByCode.putIfAbsent(code.trim(), unit);
            if (previousByCode != null && previousByCode != unit) {
                throw new IllegalArgumentException(
                        "O item aparece com unidades diferentes no ficheiro.");
            }
        }
        String nameKey = entry.getItem().getName().toLowerCase(Locale.ROOT);
        StockUnit previousByName = unitsByName.putIfAbsent(nameKey, unit);
        if (previousByName != null && previousByName != unit) {
            throw new IllegalArgumentException(
                    "O item aparece com unidades diferentes no ficheiro.");
        }
    }

    private Optional<StockItem> resolveCatalogueItem(String supplierPartyId,
            String supplierItemCode, String itemName) {
        boolean hasLinkKey = supplierPartyId != null && !supplierPartyId.isBlank()
                && supplierItemCode != null && !supplierItemCode.isBlank();
        Optional<StockItem> linked = hasLinkKey
                ? itemRepository.findBySupplierItem(supplierPartyId, supplierItemCode)
                : Optional.empty();
        return linked.or(() -> itemRepository.findByName(itemName));
    }

    private static StockFileLine reviewedLine(StockMovement reviewed, StockImport preview,
            String supplier) {
        Optional<StockItem> item = Optional.ofNullable(reviewed.getItem());
        return new StockFileLine(supplier, preview.getSupplierPartyId(),
                reviewed.getSupplierItemCode(),
                item.map(StockItem::getName).orElse(null),
                item.map(StockItem::getUnit).orElse(null),
                reviewed.getQuantity(), reviewed.getUnitPrice(), reviewed.getTaxPercent(),
                reviewed.getTaxLocation(), preview.getOrderNumber(), preview.getOrderDate());
    }

    /** Reads the file as UTF-8 and drops a byte order mark at the start. */
    private static String readFile(String path) {
        try {
            String content = Files.readString(Path.of(path), StandardCharsets.UTF_8);
            return content.startsWith("\uFEFF") ? content.substring(1) : content;
        } catch (IOException | InvalidPathException e) {
            throw new IllegalArgumentException("Não foi possível ler o ficheiro.", e);
        }
    }

    /** Checks one line of the file and gives its entry movement. The item id is not known yet. */
    private static StockMovement toEntry(StockFileLine line, int number, String supplier,
            LocalDateTime now, User user) {
        String lineSupplier = Optional.ofNullable(line.supplierName()).map(String::trim)
                .orElse(null);
        if (!supplier.equals(lineSupplier)) {
            throw new IllegalArgumentException("O ficheiro só pode ter um fornecedor.");
        }
        String name = checkItemText(line.itemName(), "nome", MAX_NAME_LENGTH, number);
        StockUnit unit = line.unit();
        if (unit == null) {
            throw new IllegalArgumentException("Campo em falta no item " + number + ": unidade.");
        }
        if (line.quantity() < MIN_MOVEMENT_QUANTITY) {
            throw new IllegalArgumentException(
                    "A quantidade do item " + number + " tem de ser maior que zero.");
        }
        if (line.quantity() > MAX_MOVEMENT_QUANTITY) {
            throw new IllegalArgumentException(
                    "A quantidade máxima do item " + number + " é " + MAX_MOVEMENT_QUANTITY + ".");
        }
        StockPricing pricing = new StockPricing(line.unitPrice(), line.taxPercent(),
                line.taxLocation());
        return StockMovement.importedEntry(
                new StockItem(null, name, unit, NO_STOCK, line.unitPrice(), line.taxPercent(),
                        line.taxLocation()),
                line.quantity(), now, user, line.supplierItemCode(), pricing);
    }

    private static String checkItemText(String text, String field, int maxLength, int number) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(
                    "Campo em falta no item " + number + ": " + field + ".");
        }
        String clean = text.trim();
        if (clean.length() > maxLength) {
            throw new IllegalArgumentException("Campo " + field + " do item " + number
                    + ": máximo de " + maxLength + " caracteres.");
        }
        return clean;
    }

    private static void checkImport(User user) {
        if (!Permission.IMPORT_STOCK.allows(user)) {
            throw new AccessDeniedException(
                    "Só a receção e o gestor podem importar ficheiros de stock.");
        }
    }

    /**
     * Creates a stock item with zero stock.
     *
     * @param name the item name, the service trims it
     * @param unit the unit of measure
     * @param actor the logged-in user who asks
     * @return the new item with its id
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the name is blank or longer than 100 characters,
     *         or the unit is null
     * @throws StockItemNameTakenException if another item has this name,
     *         also when the database finds the same name at save time
     * @throws IllegalStateException if the database is not available
     */
    public StockItem createItem(String name, StockUnit unit, User actor) {
        checkManage(actor);
        String cleanName = checkText(name, "nome", MAX_NAME_LENGTH);
        StockUnit cleanUnit = checkUnit(unit);
        checkNameFree(cleanName, null);
        try {
            return itemRepository.save(new StockItem(null, cleanName, cleanUnit, NO_STOCK));
        } catch (DuplicateItemException e) {
            throw new StockItemNameTakenException();
        }
    }

    /**
     * Changes the name and the unit of an item. The stock quantity does not change.
     *
     * @param item the item with its id and the new name and unit
     * @param actor the logged-in user who asks
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalArgumentException if the name is blank or longer than 100 characters,
     *         or the unit is null
     * @throws StockItemNotFoundException if the item does not exist
     * @throws StockItemNameTakenException if another item has this name,
     *         also when the database finds the same name at save time
     * @throws IllegalStateException if the database is not available
     */
    public void editItem(StockItem item, User actor) {
        checkManage(actor);
        String cleanName = checkText(item.getName(), "nome", MAX_NAME_LENGTH);
        StockUnit cleanUnit = checkUnit(item.getUnit());
        if (item.getId() == null) {
            throw new StockItemNotFoundException();
        }
        StockItem stored = itemRepository.findById(item.getId()).orElseThrow(StockItemNotFoundException::new);
        checkNameFree(cleanName, stored.getId());
        StockItem changed = new StockItem(stored.getId(), cleanName, cleanUnit,
                stored.getStockQuantity(), stored.getUnitPrice(), stored.getTaxPercent(),
                stored.getTaxLocation());
        boolean updated;
        try {
            updated = itemRepository.update(changed);
        } catch (DuplicateItemException e) {
            throw new StockItemNameTakenException();
        }
        if (!updated) {
            throw new StockItemNotFoundException();
        }
    }

    private static StockUnit checkUnit(StockUnit unit) {
        if (unit == null) {
            throw new IllegalArgumentException("Campo em falta: unidade.");
        }
        return unit;
    }

    /**
     * Lists all stock items.
     *
     * @param actor the logged-in user who asks
     * @return the items ordered by name
     * @throws AccessDeniedException if the actor is not a manager
     * @throws IllegalStateException if the database is not available
     */
    public List<StockItem> listItems(User actor) {
        checkManage(actor);
        return itemRepository.findAll();
    }

    /**
     * Records a stock movement of an item with the date and time of now.
     * An entry adds the quantity to the stock of the item. A use or an exit subtracts it.
     *
     * <p>The service reads the saved item first, so the stock checks use the stock of the
     * database, not the stock of the given item. If another user lowers the stock at the same
     * time, the database refuses a stock below zero and the user sees the same message.
     * If the item is deleted after the save and before the read, the movement stays saved and
     * the user sees "O item não existe.".
     *
     * @param item the chosen item
     * @param type the kind of movement
     * @param quantity the quantity, from 1 to {@value #MAX_MOVEMENT_QUANTITY}
     * @param exitReason the reason of an exit; it must be null for an entry or a use
     * @param user the logged-in user who records the movement
     * @return the saved movement, with the item and its stock read after the save
     * @throws AccessDeniedException if the user is not a manager
     * @throws IllegalArgumentException if no item or type is chosen, an exit has no reason,
     *         an entry or a use has a reason, the quantity is 0 or less or above the maximum,
     *         an entry makes the stock go above the maximum, or a use or an exit is larger
     *         than the stock of the item
     * @throws StockItemNotFoundException if the item does not exist
     * @throws IllegalStateException if the database is not available
     */
    public StockMovement registerMovement(StockItem item, MovementType type, int quantity,
            ExitReason exitReason, User user) {
        checkManage(user);
        if (item == null) {
            throw new IllegalArgumentException("Escolha um item.");
        }
        if (type == null) {
            throw new IllegalArgumentException("Escolha o tipo de movimento.");
        }
        checkExitReason(type, exitReason);
        if (quantity < 1) {
            throw new IllegalArgumentException("A quantidade tem de ser maior que zero.");
        }
        if (quantity > MAX_MOVEMENT_QUANTITY) {
            throw new IllegalArgumentException("A quantidade máxima é " + MAX_MOVEMENT_QUANTITY + ".");
        }
        if (item.getId() == null) {
            throw new StockItemNotFoundException();
        }
        StockItem stored = itemRepository.findById(item.getId())
                .orElseThrow(StockItemNotFoundException::new);
        checkStockLimits(stored, type, quantity);
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        boolean saved;
        try {
            saved = itemRepository.addMovement(
                    new StockMovement(stored, type, quantity, exitReason, now, user));
        } catch (NotEnoughStockException e) {
            throw new IllegalArgumentException(NOT_ENOUGH_STOCK, e);
        }
        if (!saved) {
            throw new StockItemNotFoundException();
        }
        StockItem changed = itemRepository.findById(item.getId())
                .orElseThrow(StockItemNotFoundException::new);
        return new StockMovement(changed, type, quantity, exitReason, now, user);
    }

    /** Only an exit has a reason, and an exit must have one (Q-34). */
    private static void checkExitReason(MovementType type, ExitReason exitReason) {
        if (type == MovementType.EXIT && exitReason == null) {
            throw new IllegalArgumentException("Escolha o motivo da saída.");
        }
        if (type != MovementType.EXIT && exitReason != null) {
            throw new IllegalArgumentException("Só a saída tem motivo.");
        }
    }

    /** An entry keeps the stock in the INT column. A use or an exit keeps the stock at 0 or more. */
    private static void checkStockLimits(StockItem stored, MovementType type, int quantity) {
        if (type == MovementType.ENTRY) {
            if ((long) stored.getStockQuantity() + quantity > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("O stock do item ficaria acima do máximo.");
            }
        } else if (quantity > stored.getStockQuantity()) {
            throw new IllegalArgumentException(NOT_ENOUGH_STOCK);
        }
    }

    /**
     * Turns the text of the screen into a whole number. The screen has no number rule (RNF-07).
     *
     * @param text the text, for example "5" or "-3"
     * @return the number; {@link #registerMovement} checks the range
     * @throws IllegalArgumentException if the text is not a whole number
     */
    public int parseQuantity(String text) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("A quantidade tem de ser um número inteiro.");
        }
    }

    private void checkManage(User actor) {
        if (!Permission.MANAGE_STOCK.allows(actor)) {
            throw new AccessDeniedException("Só o gestor pode gerir o stock.");
        }
    }

    private static String checkText(String text, String field, int maxLength) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Campo em falta: " + field + ".");
        }
        String clean = text.trim();
        if (clean.length() > maxLength) {
            throw new IllegalArgumentException("Campo " + field + ": máximo de " + maxLength + " caracteres.");
        }
        return clean;
    }

    /** Throws if another item (not the one with {@code ownId}) has this name. */
    private void checkNameFree(String name, Long ownId) {
        Optional<StockItem> same = itemRepository.findByName(name);
        if (same.isPresent() && !same.get().getId().equals(ownId)) {
            throw new StockItemNameTakenException();
        }
    }
}
