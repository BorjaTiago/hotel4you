package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pt.isep.hotel4you.utils.OrderTestFixtures.XML_ITEM_CODE;
import static pt.isep.hotel4you.utils.OrderTestFixtures.XML_PARTY_ID;
import static pt.isep.hotel4you.utils.OrderTestFixtures.cateringJson;
import static pt.isep.hotel4you.utils.OrderTestFixtures.orderXml;
import static pt.isep.hotel4you.utils.OrderTestFixtures.productHeroXml;
import static pt.isep.hotel4you.utils.OrderTestFixtures.xmlLine;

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
import pt.isep.hotel4you.domain.StockUnit;
import pt.isep.hotel4you.domain.User;

/**
 * Tests that the screens load a supplier Order file and read the import reports through the
 * facade (H4Y-127 manager, H4Y-128 receptionist, H4Y-129 report, H4Y-195 Order format).
 */
class StockImportFacadeTest {

    private static final String TOWEL = "Toalha de banho 400g cinza";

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
        towel = repository.save(new StockItem(null, TOWEL, StockUnit.UNIT, 10));
    }

    private String file(String name, String content) throws IOException {
        Path path = folder.resolve(name);
        Files.writeString(path, content, StandardCharsets.UTF_8);
        return path.toString();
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
        assertEquals(0, repository.linkCount());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_raiseStockAndLinkItem_whenManagerLoadsXmlFile() throws IOException {
        StockImport result = load(file("pedido.xml", productHeroXml()), manager);

        assertEquals(510, stockOf(towel));
        assertEquals(StockFileFormat.XML, result.getFileFormat());
        assertEquals(manager, result.getUser());
        assertEquals(1, result.getMovements().size());
        assertEquals(towel.getId(), repository.findBySupplierItem(XML_PARTY_ID, XML_ITEM_CODE)
                .orElseThrow().getId());
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onImportStock_createItemsAndLinks_whenManagerLoadsJsonFile() throws IOException {
        StockImport result = load(file("pedido.json", cateringJson()), manager);

        assertEquals(StockFileFormat.JSON, result.getFileFormat());
        assertEquals(10000, repository.findByName("Croissant Brioche délifrance").orElseThrow()
                .getStockQuantity());
        assertEquals(200, repository.findByName("Pão Campagne Francês").orElseThrow()
                .getStockQuantity());
        assertEquals(3, repository.linkCount());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_createItem_whenManagerFileHasUnknownItem() throws IOException {
        load(file("pedido.xml", orderXml(xmlLine(1),
                xmlLine(2, "NEW-1", "Lençol", "Unit", "15", null, "5.00", "EUR", "23"))), manager);

        assertEquals(15, repository.findByName("Lençol").orElseThrow().getStockQuantity());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_throwAndKeepStock_whenFileIsNotValid() throws IOException {
        String bad = file("pedido.xml", "isto não é XML");

        assertThrows(IllegalArgumentException.class, () -> load(bad, manager));
        assertThrows(IllegalArgumentException.class, () -> load(bad, receptionist));
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_throwAndKeepStock_whenExtensionIsUnknown() throws IOException {
        String text = file("pedido.txt", productHeroXml());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> load(text, manager));

        assertEquals("O ficheiro tem de ser XML ou JSON.", error.getMessage());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_throwAccessDeniedAndKeepStock_whenRestaurantStaffLoadsFile()
            throws IOException {
        String order = file("pedido.xml", productHeroXml());

        assertThrows(AccessDeniedException.class, () -> load(order, restaurantStaff));
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onCanUse_showImportMenuOnlyToReceptionAndManager_whenImportPermission() {
        assertTrue(facade.canUse(manager, Permission.IMPORT_STOCK));
        assertTrue(facade.canUse(receptionist, Permission.IMPORT_STOCK));
        assertFalse(facade.canUse(restaurantStaff, Permission.IMPORT_STOCK));
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_raiseStock_whenReceptionistLoadsXmlFile() throws IOException {
        StockImport result = load(file("pedido.xml", productHeroXml()), receptionist);

        assertEquals(510, stockOf(towel));
        assertEquals(receptionist, result.getUser());
    }

    @Test
    @Tag("H4Y-195-AC-4")
    void onImportStock_useLinkedItem_whenReceptionistFileHasKnownSupplierCode()
            throws IOException {
        load(file("antes.xml", orderXml(xmlLine(1, XML_ITEM_CODE, "Toalha de banho", "Unit", "5",
                null, "2.51", "EUR", "23"))), receptionist);
        StockItem linked = repository.findByName("Toalha de banho").orElseThrow();

        load(file("pedido.xml", productHeroXml()), receptionist);

        assertEquals(505, stockOf(linked));
        assertEquals(10, stockOf(towel));
        assertEquals(1, repository.linkCount());
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onImportStock_raiseStock_whenReceptionistLoadsJsonFile() throws IOException {
        load(file("pedido.json", cateringJson()), receptionist);

        assertEquals(10000, repository.findByName("Croissant Brioche délifrance").orElseThrow()
                .getStockQuantity());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onListImports_returnSavedImports_whenManagerOpensReports() throws IOException {
        StockImport first = load(file("pedido.xml", productHeroXml()), manager);

        List<StockImport> imports = facade.listImports(manager);

        assertEquals(List.of(first.getId()), imports.stream().map(StockImport::getId).toList());
    }

    @Test
    @Tag("H4Y-203-AC-1")
    void onListImports_returnOnlySupplierImports_whenManagerChoosesSupplier() throws IOException {
        load(file("pedido.xml", productHeroXml()), manager);
        StockImport catering = load(file("pedido.json", cateringJson()), manager);

        List<StockImport> imports = facade.listImports(manager, "964070328");

        assertEquals(List.of(catering.getId()), imports.stream().map(StockImport::getId).toList());
    }

    @Test
    @Tag("H4Y-203-AC-2")
    void onListImportSuppliers_returnSuppliersWithImports_whenManagerOpensReports()
            throws IOException {
        load(file("pedido.xml", productHeroXml()), manager);
        load(file("pedido.json", cateringJson()), manager);

        List<ImportSupplier> suppliers = facade.listImportSuppliers(manager);

        assertEquals(List.of(new ImportSupplier("964070328", "L'industrie Alimentaire"),
                new ImportSupplier("11PT920", "ProductHero")), suppliers);
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onGetImport_returnImportWithItems_whenManagerChoosesImport() throws IOException {
        StockImport saved = load(file("pedido.json", cateringJson()), manager);

        StockImport report = facade.getImport(saved.getId(), manager);

        assertEquals("L'industrie Alimentaire", report.getSupplierName());
        assertEquals(List.of("Croissant Brioche délifrance", "Pão Campagne Francês",
                "Pão Campagne Francês"),
                report.getMovements().stream().map(m -> m.getItem().getName()).toList());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onPrepareImport_showPreviewAndSaveNothing_whenUserHasNotConfirmed() throws IOException {
        StockImport preview = facade.prepareImport(file("pedido.xml", productHeroXml()),
                receptionist);

        assertEquals(1, preview.getMovements().size());
        assertEquals(XML_PARTY_ID, preview.getSupplierPartyId());
        assertEquals(XML_ITEM_CODE, preview.getMovements().get(0).getSupplierItemCode());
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
