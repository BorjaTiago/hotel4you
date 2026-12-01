package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pt.isep.hotel4you.data.InMemoryItemRepository;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.Permission;
import pt.isep.hotel4you.domain.Receptionist;
import pt.isep.hotel4you.domain.RestaurantStaff;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.User;

/**
 * Tests that the screens load a supplier file and read the import reports through the facade
 * (H4Y-127 manager, H4Y-128 receptionist, H4Y-129 report).
 */
class StockImportFacadeTest {

    private static final String SUPPLIER = "Têxteis do Norte";

    private final User manager = new Manager(1L, "Rui Costa", "rui", "hash");
    private final User receptionist = new Receptionist(2L, "Ana Silva", "ana", "hash");
    private final User restaurantStaff = new RestaurantStaff(3L, "João Lima", "joao", "hash");

    @TempDir
    Path folder;

    private InMemoryItemRepository repository;
    private HotelFacade facade;
    private StockItem towel;

    @BeforeEach
    void setUp() {
        repository = new InMemoryItemRepository();
        facade = new HotelFacade(null, null, null, null, new StockService(repository), null, null,
                null, null, null, null, null, null, null, null);
        towel = repository.save(new StockItem(null, "Toalha", "unidade", 10));
    }

    private String file(String name, String content) throws IOException {
        Path path = folder.resolve(name);
        Files.writeString(path, content, StandardCharsets.UTF_8);
        return path.toString();
    }

    private String xmlFile(String items) throws IOException {
        return file("entrega.xml", """
                <?xml version="1.0" encoding="UTF-8"?>
                <delivery><supplier>%s</supplier><items>%s</items></delivery>
                """.formatted(SUPPLIER, items));
    }

    private static String xmlItem(String name, String unit, int quantity) {
        return "<item><name>%s</name><unit>%s</unit><quantity>%d</quantity></item>"
                .formatted(name, unit, quantity);
    }

    private String jsonFile(int towels) throws IOException {
        return file("entrega.json", """
                {"supplier": "%s", "items": [{"name": "Toalha", "unit": "unidade", "quantity": %d}]}
                """.formatted(SUPPLIER, towels));
    }

    /** Loads a file as the screen does: preview first, then the user confirms. */
    private StockImport load(String file, User user) {
        return facade.confirmImport(facade.prepareImport(file, user), user);
    }

    private int stockOf(StockItem item) {
        return repository.findById(item.getId()).orElseThrow().getStockQuantity();
    }

    private void assertNothingSaved() {
        assertEquals(10, stockOf(towel));
        assertTrue(repository.findImports().isEmpty());
    }

    @Test
    @Tag("H4Y-127-AC-1")
    void onImportStock_raiseStock_whenManagerLoadsXmlFile() throws IOException {
        StockImport result = load(xmlFile(xmlItem("Toalha", "unidade", 40)), manager);

        assertEquals(50, stockOf(towel));
        assertEquals(StockFileFormat.XML, result.getFileFormat());
        assertEquals(manager, result.getUser());
        assertEquals(1, result.getMovements().size());
    }

    @Test
    @Tag("H4Y-127-AC-5")
    void onImportStock_raiseStock_whenManagerLoadsJsonFile() throws IOException {
        StockImport result = load(jsonFile(7), manager);

        assertEquals(17, stockOf(towel));
        assertEquals(StockFileFormat.JSON, result.getFileFormat());
    }

    @Test
    @Tag("H4Y-127-AC-2")
    void onImportStock_createItem_whenManagerFileHasUnknownItem() throws IOException {
        load(xmlFile(xmlItem("Toalha", "unidade", 40)
                + xmlItem("Lençol", "unidade", 15)), manager);

        assertEquals(50, stockOf(towel));
        assertEquals(15, repository.findByName("Lençol").orElseThrow().getStockQuantity());
    }

    @Test
    @Tag("H4Y-127-AC-3")
    @Tag("H4Y-128-AC-3")
    void onImportStock_throwAndKeepStock_whenFileIsNotValid() throws IOException {
        String bad = file("entrega.xml", "isto não é XML");

        assertThrows(IllegalArgumentException.class, () -> load(bad, manager));
        assertThrows(IllegalArgumentException.class, () -> load(bad, receptionist));
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-127-AC-6")
    void onImportStock_throwAndKeepStock_whenExtensionIsUnknown() throws IOException {
        String text = file("entrega.txt", "Toalha;unidade;40");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> load(text, manager));

        assertEquals("O ficheiro tem de ser XML ou JSON.", error.getMessage());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-127-AC-4")
    void onImportStock_throwAccessDeniedAndKeepStock_whenRestaurantStaffLoadsFile()
            throws IOException {
        String delivery = xmlFile(xmlItem("Toalha", "unidade", 40));

        assertThrows(AccessDeniedException.class,
                () -> load(delivery, restaurantStaff));
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-127-AC-4")
    @Tag("H4Y-128-AC-5")
    void onCanUse_showImportMenuOnlyToReceptionAndManager_whenImportPermission() {
        assertTrue(facade.canUse(manager, Permission.IMPORT_STOCK));
        assertTrue(facade.canUse(receptionist, Permission.IMPORT_STOCK));
        assertFalse(facade.canUse(restaurantStaff, Permission.IMPORT_STOCK));
    }

    @Test
    @Tag("H4Y-128-AC-1")
    void onImportStock_raiseStock_whenReceptionistLoadsXmlFile() throws IOException {
        StockImport result = load(xmlFile(xmlItem("Toalha", "unidade", 40)),
                receptionist);

        assertEquals(50, stockOf(towel));
        assertEquals(receptionist, result.getUser());
    }

    @Test
    @Tag("H4Y-128-AC-2")
    void onImportStock_createItem_whenReceptionistFileHasUnknownItem() throws IOException {
        load(xmlFile(xmlItem("Toalha", "unidade", 40)
                + xmlItem("Lençol", "unidade", 15)), receptionist);

        assertEquals(50, stockOf(towel));
        assertTrue(repository.findByName("Lençol").isPresent());
    }

    @Test
    @Tag("H4Y-128-AC-4")
    void onImportStock_raiseStock_whenReceptionistLoadsJsonFile() throws IOException {
        load(jsonFile(7), receptionist);

        assertEquals(17, stockOf(towel));
    }

    @Test
    @Tag("H4Y-129-AC-4")
    void onListImports_returnSavedImports_whenManagerOpensReports() throws IOException {
        StockImport first = load(xmlFile(xmlItem("Toalha", "unidade", 40)), manager);

        List<StockImport> imports = facade.listImports(manager);

        assertEquals(List.of(first.getId()), imports.stream().map(StockImport::getId).toList());
    }

    @Test
    @Tag("H4Y-129-AC-4")
    void onGetImport_returnImportWithItems_whenManagerChoosesImport() throws IOException {
        StockImport saved = load(xmlFile(xmlItem("Toalha", "unidade", 40)
                + xmlItem("Lençol", "unidade", 15)), manager);

        StockImport report = facade.getImport(saved.getId(), manager);

        assertEquals(SUPPLIER, report.getSupplierName());
        assertEquals(List.of("Toalha", "Lençol"),
                report.getMovements().stream().map(m -> m.getItem().getName()).toList());
    }

    @Test
    @Tag("H4Y-127-AC-8")
    @Tag("H4Y-128-AC-6")
    void onPrepareImport_showPreviewAndSaveNothing_whenUserHasNotConfirmed() throws IOException {
        StockImport preview = facade.prepareImport(xmlFile(xmlItem("Toalha", "unidade", 40)),
                receptionist);

        assertEquals(1, preview.getMovements().size());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-129-AC-3")
    void onGetImport_throwNotFound_whenImportDoesNotExist() {
        StockImportNotFoundException error = assertThrows(StockImportNotFoundException.class,
                () -> facade.getImport(99L, manager));

        assertEquals("A importação não existe.", error.getMessage());
    }
}
