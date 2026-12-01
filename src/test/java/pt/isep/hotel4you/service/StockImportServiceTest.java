package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import pt.isep.hotel4you.data.InMemoryItemRepository;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.Receptionist;
import pt.isep.hotel4you.domain.RestaurantStaff;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.User;

/** Tests that hotel staff can import a supplier XML or JSON file into the stock and read the imports. */
class StockImportServiceTest {

    private static final String DENIED = "Só a receção e o gestor podem importar ficheiros de stock.";
    private static final String SUPPLIER = "Têxteis do Norte";

    @TempDir
    Path folder;

    private InMemoryItemRepository repository;
    private StockService service;
    private StockItem towel;
    private StockItem shampoo;

    @BeforeEach
    void setUp() {
        repository = new InMemoryItemRepository();
        service = new StockService(repository);
        towel = repository.save(new StockItem(null, "Toalha", "unidade", 10));
        shampoo = repository.save(new StockItem(null, "Champô", "frasco", 5));
    }

    private static User manager() {
        return new Manager(1L, "Rui Costa", "rui", "hash");
    }

    private static User receptionist() {
        return new Receptionist(2L, "Ana Silva", "ana", "hash");
    }

    private static String item(String name, String unit, String quantity) {
        return "<item><name>%s</name><unit>%s</unit><quantity>%s</quantity></item>"
                .formatted(name, unit, quantity);
    }

    private static String delivery(String supplier, String items) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <delivery>
                  <supplier>%s</supplier>
                  <items>%s</items>
                </delivery>
                """.formatted(supplier, items);
    }

    private String file(String name, String content) throws IOException {
        Path path = folder.resolve(name);
        Files.writeString(path, content, StandardCharsets.UTF_8);
        return path.toString();
    }

    private String knownItemsFile() throws IOException {
        return file("entrega.xml", delivery(SUPPLIER,
                item("Toalha", "unidade", "40") + item("Champô", "frasco", "12")));
    }

    private int stockOf(StockItem item) {
        return repository.findById(item.getId()).orElseThrow().getStockQuantity();
    }

    private void assertNothingChanged() {
        assertEquals(10, stockOf(towel));
        assertEquals(5, stockOf(shampoo));
        assertEquals(2, repository.count());
        assertTrue(repository.movements().isEmpty());
        assertTrue(repository.findImports().isEmpty());
    }

    @Test
    @Tag("H4Y-125-AC-1")
    void onImportStock_addEntryForEachItem_whenFileListsKnownItems() throws IOException {
        LocalDateTime before = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        User user = manager();

        StockImport result = service.importStock(knownItemsFile(), user);

        assertEquals(50, stockOf(towel));
        assertEquals(17, stockOf(shampoo));
        List<StockMovement> movements = result.getMovements();
        assertEquals(2, movements.size());
        assertEquals("Toalha", movements.get(0).getItem().getName());
        assertEquals(40, movements.get(0).getQuantity());
        assertEquals(50, movements.get(0).getItem().getStockQuantity());
        assertEquals("Champô", movements.get(1).getItem().getName());
        assertEquals(12, movements.get(1).getQuantity());
        for (StockMovement movement : movements) {
            assertEquals(MovementType.ENTRY, movement.getType());
            assertNull(movement.getExitReason());
            assertSame(user, movement.getUser());
            assertEquals(result.getImportedAt(), movement.getDateTime());
        }
        assertTrue(!result.getImportedAt().isBefore(before));
        assertEquals(0, result.getImportedAt().getNano());
    }

    @Test
    @Tag("H4Y-125-AC-1")
    void onImportStock_saveImportWithSupplierAndFormat_whenFileIsValid() throws IOException {
        User user = manager();

        StockImport result = service.importStock(knownItemsFile(), user);

        assertNotNull(result.getId());
        assertEquals(SUPPLIER, result.getSupplierName());
        assertEquals(StockFileFormat.XML, result.getFileFormat());
        assertSame(user, result.getUser());
        assertEquals(1, repository.findImports().size());
        assertEquals(2, repository.movements().size());
    }

    @Test
    @Tag("H4Y-125-AC-1")
    void onImportStock_addEntry_whenReceptionistLoadsFile() throws IOException {
        service.importStock(knownItemsFile(), receptionist());

        assertEquals(50, stockOf(towel));
    }

    @Test
    @Tag("H4Y-125-AC-1")
    void onImportStock_matchItem_whenNameHasOtherCaseAndSpaces() throws IOException {
        String path = file("entrega.xml", delivery(SUPPLIER, item("  TOALHA ", "unidade", "3")));

        service.importStock(path, manager());

        assertEquals(13, stockOf(towel));
        assertEquals(2, repository.count());
    }

    @Test
    @Tag("H4Y-125-AC-2")
    void onImportStock_createItem_whenFileListsUnknownItem() throws IOException {
        String path = file("entrega.xml", delivery(SUPPLIER,
                item("Toalha", "unidade", "1") + item("Roupão", "unidade", "8")));

        StockImport result = service.importStock(path, manager());

        assertEquals(3, repository.count());
        StockItem robe = repository.findByName("Roupão").orElseThrow();
        assertEquals("unidade", robe.getUnit());
        assertEquals(8, robe.getStockQuantity());
        assertEquals(11, stockOf(towel));
        assertEquals(2, result.getMovements().size());
        assertEquals(robe.getId(), result.getMovements().get(1).getItem().getId());
    }

    @Test
    @Tag("H4Y-125-AC-2")
    void onImportStock_keepUnitOfKnownItem_whenFileGivesOtherUnit() throws IOException {
        String path = file("entrega.xml", delivery(SUPPLIER, item("Champô", "caixa", "2")));

        service.importStock(path, manager());

        StockItem stored = repository.findById(shampoo.getId()).orElseThrow();
        assertEquals("frasco", stored.getUnit());
        assertEquals(7, stored.getStockQuantity());
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onImportStock_throwAndKeepStock_whenFileIsNotValidXml() throws IOException {
        String path = file("entrega.xml", "<delivery><supplier>A</supplier><items>");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("O ficheiro XML não é válido.", error.getMessage());
        assertNothingChanged();
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onImportStock_throwAndKeepStock_whenFileDoesNotFollowFormat() throws IOException {
        String path = file("entrega.xml", "<delivery><items>" + item("Toalha", "unidade", "1")
                + "</items></delivery>");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("O ficheiro XML não segue o formato: falta <supplier>.", error.getMessage());
        assertNothingChanged();
    }

    @Test
    @Tag("H4Y-125-AC-3")
    @Tag("H4Y-126-AC-4")
    void onImportStock_throwAndKeepStock_whenExtensionIsNotXmlOrJson() throws IOException {
        String path = file("entrega.txt", delivery(SUPPLIER, item("Toalha", "unidade", "1")));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("O ficheiro tem de ser XML ou JSON.", error.getMessage());
        assertNothingChanged();
    }

    private static String jsonDelivery(String items) {
        return """
                {
                  "supplier": "Têxteis do Norte",
                  "items": [%s]
                }
                """.formatted(items);
    }

    private static String jsonItem(String name, String unit, int quantity) {
        return "{\"name\": \"%s\", \"unit\": \"%s\", \"quantity\": %d}"
                .formatted(name, unit, quantity);
    }

    @Test
    @Tag("H4Y-126-AC-1")
    void onImportStock_addEntryForEachItem_whenJsonFileListsKnownItems() throws IOException {
        String path = file("entrega.json", jsonDelivery(jsonItem("Toalha", "unidade", 40)
                + ", " + jsonItem("Champô", "frasco", 12)));

        StockImport result = service.importStock(path, manager());

        assertEquals(StockFileFormat.JSON, result.getFileFormat());
        assertEquals(SUPPLIER, result.getSupplierName());
        assertEquals(50, stockOf(towel));
        assertEquals(17, stockOf(shampoo));
        assertEquals(List.of(40, 12),
                result.getMovements().stream().map(StockMovement::getQuantity).toList());
        assertEquals(1, service.listImports(manager()).size());
    }

    @Test
    @Tag("H4Y-126-AC-2")
    void onImportStock_createItem_whenJsonFileListsUnknownItem() throws IOException {
        String path = file("entrega.json", jsonDelivery(jsonItem("Toalha", "unidade", 1)
                + ", " + jsonItem("Roupão", "unidade", 8)));

        service.importStock(path, manager());

        assertEquals(8, repository.findByName("Roupão").orElseThrow().getStockQuantity());
        assertEquals(11, stockOf(towel));
    }

    @Test
    @Tag("H4Y-126-AC-3")
    void onImportStock_throwAndKeepStock_whenJsonFileIsNotValid() throws IOException {
        String path = file("entrega.json", "{\"supplier\": \"A\", \"items\": [");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("O ficheiro JSON não é válido.", error.getMessage());
        assertNothingChanged();
    }

    @Test
    @Tag("H4Y-126-AC-3")
    void onImportStock_refuseWholeFile_whenOneJsonItemIsInvalid() throws IOException {
        String path = file("entrega.json", jsonDelivery(jsonItem("Toalha", "unidade", 4)
                + ", " + jsonItem("Lençol", "unidade", 0)));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("A quantidade do item 2 tem de ser maior que zero.", error.getMessage());
        assertNothingChanged();
    }

    @Test
    @Tag("H4Y-126-AC-5")
    void onImportStock_updateStockAndSaveImport_whenJsonFileHasKnownAndUnknownItems()
            throws IOException {
        String path = file("entrega.json", jsonDelivery(jsonItem("Toalha", "unidade", 40)
                + ", " + jsonItem("Champô", "frasco", 12) + ", " + jsonItem("Roupão", "unidade", 8)));

        StockImport result = service.importStock(path, receptionist());

        assertEquals(StockFileFormat.JSON, result.getFileFormat());
        assertEquals(3, result.getMovements().size());
        assertEquals(50, stockOf(towel));
        assertEquals(17, stockOf(shampoo));
        assertEquals(8, repository.findByName("Roupão").orElseThrow().getStockQuantity());
        assertEquals(List.of(result.getId()),
                service.listImports(manager()).stream().map(StockImport::getId).toList());
    }

    @Test
    @Tag("H4Y-125-AC-3")
    @Tag("H4Y-126-AC-4")
    void onImportStock_throwAndKeepStock_whenJsonContentHasXmlExtension() throws IOException {
        String path = file("entrega.xml", jsonDelivery(jsonItem("Toalha", "unidade", 1)));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("O ficheiro XML não é válido.", error.getMessage());
        assertNothingChanged();
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onImportStock_throwAndKeepStock_whenFileDoesNotExist() {
        String path = folder.resolve("falta.xml").toString();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("Não foi possível ler o ficheiro.", error.getMessage());
        assertNothingChanged();
    }

    @ParameterizedTest
    @Tag("H4Y-125-AC-3")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void onImportStock_throw_whenNoFileIsChosen(String path) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("Escolha um ficheiro.", error.getMessage());
        assertNothingChanged();
    }

    static Stream<Arguments> badLines() {
        String longName = "n".repeat(101);
        String longUnit = "u".repeat(21);
        return Stream.of(
                Arguments.of(SUPPLIER, item("Lençol", "unidade", "0"),
                        "A quantidade do item 2 tem de ser maior que zero."),
                Arguments.of(SUPPLIER, item("Lençol", "unidade", "-4"),
                        "A quantidade do item 2 tem de ser maior que zero."),
                Arguments.of(SUPPLIER, item("Lençol", "unidade", "32768"),
                        "A quantidade máxima do item 2 é 32767."),
                Arguments.of(SUPPLIER, item(" ", "unidade", "1"),
                        "Campo em falta no item 2: nome."),
                Arguments.of(SUPPLIER, item("Lençol", "", "1"),
                        "Campo em falta no item 2: unidade."),
                Arguments.of(SUPPLIER, item(longName, "unidade", "1"),
                        "Campo nome do item 2: máximo de 100 caracteres."),
                Arguments.of(SUPPLIER, item("Lençol", longUnit, "1"),
                        "Campo unidade do item 2: máximo de 20 caracteres."),
                Arguments.of(" ", item("Lençol", "unidade", "1"),
                        "Campo em falta: fornecedor."),
                Arguments.of("f".repeat(101), item("Lençol", "unidade", "1"),
                        "Campo fornecedor: máximo de 100 caracteres."));
    }

    @ParameterizedTest
    @Tag("H4Y-125-AC-3")
    @MethodSource("badLines")
    void onImportStock_refuseWholeFile_whenOneItemIsInvalid(String supplier, String badItem,
            String message) throws IOException {
        String path = file("entrega.xml", delivery(supplier, item("Toalha", "unidade", "4") + badItem));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals(message, error.getMessage());
        assertNothingChanged();
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onImportStock_throwAndKeepStock_whenUserIsRestaurantStaff() throws IOException {
        String path = knownItemsFile();
        User staff = new RestaurantStaff(3L, "João Lima", "joao", "hash");

        AccessDeniedException error = assertThrows(AccessDeniedException.class,
                () -> service.importStock(path, staff));

        assertEquals(DENIED, error.getMessage());
        assertNothingChanged();
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onImportStock_throwAndKeepStock_whenNoUserIsLoggedIn() throws IOException {
        String path = knownItemsFile();

        assertThrows(AccessDeniedException.class, () -> service.importStock(path, null));
        assertNothingChanged();
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onImportStock_throwAndKeepStock_whenSaveFails() throws IOException {
        String path = knownItemsFile();
        repository.failNextImport();

        assertThrows(IllegalStateException.class, () -> service.importStock(path, manager()));
        assertNothingChanged();
    }

    @Test
    @Tag("H4Y-125-AC-4")
    void onListImports_returnImportsNewestFirstWithItems_whenTwoFilesWereImported()
            throws IOException {
        StockImport first = service.importStock(knownItemsFile(), manager());
        String second = file("segunda.xml", delivery("Limpezas Sul", item("Roupão", "unidade", "6")));
        StockImport last = service.importStock(second, receptionist());

        List<StockImport> imports = service.listImports(manager());

        assertEquals(List.of(last.getId(), first.getId()),
                imports.stream().map(StockImport::getId).toList());
        StockImport found = imports.get(1);
        assertEquals(SUPPLIER, found.getSupplierName());
        assertEquals(List.of("Toalha", "Champô"),
                found.getMovements().stream().map(m -> m.getItem().getName()).toList());
        assertEquals(List.of(40, 12),
                found.getMovements().stream().map(StockMovement::getQuantity).toList());
    }

    @Test
    @Tag("H4Y-125-AC-4")
    void onListImports_returnEmpty_whenNothingWasImported() {
        assertTrue(service.listImports(receptionist()).isEmpty());
    }

    @Test
    @Tag("H4Y-125-AC-4")
    void onListImports_throw_whenUserIsRestaurantStaff() {
        User staff = new RestaurantStaff(3L, "João Lima", "joao", "hash");

        AccessDeniedException error = assertThrows(AccessDeniedException.class,
                () -> service.listImports(staff));

        assertEquals(DENIED, error.getMessage());
    }

    @Test
    @Tag("H4Y-125-AC-5")
    void onImportStock_updateStockAndSaveImport_whenFileHasKnownAndUnknownItems()
            throws IOException {
        String path = file("entrega.xml", delivery(SUPPLIER, item("Toalha", "unidade", "40")
                + item("Champô", "frasco", "12") + item("Roupão", "unidade", "8")));

        StockImport result = service.importStock(path, manager());

        assertEquals(3, result.getMovements().size());
        assertEquals(50, stockOf(towel));
        assertEquals(17, stockOf(shampoo));
        assertEquals(8, repository.findByName("Roupão").orElseThrow().getStockQuantity());
        assertEquals(List.of(result.getId()),
                service.listImports(manager()).stream().map(StockImport::getId).toList());
    }

    @Test
    @Tag("H4Y-125-AC-1")
    void onGetMovements_throw_whenListIsChanged() throws IOException {
        StockImport result = service.importStock(knownItemsFile(), manager());

        assertThrows(UnsupportedOperationException.class, () -> result.getMovements().clear());
    }
}
