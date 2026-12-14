package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pt.isep.hotel4you.utils.OrderTestFixtures.XML_ITEM_CODE;
import static pt.isep.hotel4you.utils.OrderTestFixtures.XML_PARTY_ID;
import static pt.isep.hotel4you.utils.OrderTestFixtures.cateringJson;
import static pt.isep.hotel4you.utils.OrderTestFixtures.legacyDeliveryXml;
import static pt.isep.hotel4you.utils.OrderTestFixtures.orderXml;
import static pt.isep.hotel4you.utils.OrderTestFixtures.productHeroXml;
import static pt.isep.hotel4you.utils.OrderTestFixtures.xmlLine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pt.isep.hotel4you.data.InMemoryItemRepository;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.Receptionist;
import pt.isep.hotel4you.domain.RestaurantStaff;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;

/**
 * Tests the preview of a supplier Order file before the save: prepareImport checks the file and
 * saves nothing, confirmImport saves the reviewed items and the supplier item links.
 */
class StockImportPreviewServiceTest {

    private static final String TOWEL = "Toalha de banho 400g cinza";
    private static final String OLD_TOWEL = "Toalha de banho";

    private final Manager manager = new Manager(1L, "Rui Costa", "rui", "hash");
    private final Receptionist receptionist = new Receptionist(2L, "Ana Silva", "ana", "hash");

    @TempDir
    Path folder;

    private InMemoryItemRepository repository;
    private StockService service;
    private StockItem towel;

    @BeforeEach
    void setUp() {
        repository = new InMemoryItemRepository();
        service = new StockService(repository);
        towel = repository.save(new StockItem(null, TOWEL, "unidade", 10));
    }

    private String file(String name, String content) throws IOException {
        Path path = folder.resolve(name);
        Files.writeString(path, content, StandardCharsets.UTF_8);
        return path.toString();
    }

    private int stockOf(StockItem item) {
        return repository.findById(item.getId()).orElseThrow().getStockQuantity();
    }

    private void assertNothingSaved() {
        assertEquals(10, stockOf(towel));
        assertEquals(1, repository.count());
        assertTrue(repository.findImports().isEmpty());
        assertTrue(repository.movements().isEmpty());
        assertEquals(0, repository.linkCount());
    }

    /** Imports an older file that links the supplier code to an item with another description. */
    private StockItem importLinkedItem() throws IOException {
        service.importStock(file("antes.xml", orderXml(xmlLine(1, XML_ITEM_CODE, OLD_TOWEL, "Unit",
                "5", null, "2.51", "EUR", "23"))), manager);
        return repository.findByName(OLD_TOWEL).orElseThrow();
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onPrepareImport_returnUnsavedPreviewAndSaveNothing_whenFileIsValid() throws IOException {
        StockImport preview = service.prepareImport(file("pedido.xml", productHeroXml()),
                receptionist);

        assertNull(preview.getId());
        assertEquals("ProductHero", preview.getSupplierName());
        assertEquals(StockFileFormat.XML, preview.getFileFormat());
        assertEquals(List.of(TOWEL),
                preview.getMovements().stream().map(m -> m.getItem().getName()).toList());
        assertEquals(List.of(500),
                preview.getMovements().stream().map(StockMovement::getQuantity).toList());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onPrepareImport_carrySupplierPartyAndItemCode_whenFileIsValid() throws IOException {
        StockImport preview = service.prepareImport(file("pedido.xml", productHeroXml()), manager);

        assertEquals(XML_PARTY_ID, preview.getSupplierPartyId());
        assertEquals(XML_ITEM_CODE, preview.getMovements().get(0).getSupplierItemCode());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onPrepareImport_showCatalogueUnit_whenItemIsInCatalogue() throws IOException {
        StockImport preview = service.prepareImport(file("pedido.xml", orderXml(
                xmlLine(1, XML_ITEM_CODE, "toalha de banho 400g CINZA", "Box", "4", "40", "2.51",
                        "EUR", "23"),
                xmlLine(2, "NEW-1", "Lençol", "Unit", "15", null, "5.00", "EUR", "23"))),
                manager);

        assertEquals(List.of("unidade", "Unit"),
                preview.getMovements().stream().map(m -> m.getItem().getUnit()).toList());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-195-AC-4")
    void onPrepareImport_resolveLinkedItem_whenSupplierCodeIsKnownWithOtherDescription()
            throws IOException {
        StockItem linked = importLinkedItem();
        repository.update(new StockItem(linked.getId(), OLD_TOWEL, "caixa", 5));

        StockImport preview = service.prepareImport(file("pedido.xml", productHeroXml()), manager);

        StockItem shown = preview.getMovements().get(0).getItem();
        assertEquals(OLD_TOWEL, shown.getName());
        assertEquals("caixa", shown.getUnit());
        assertEquals(2, repository.count());
        assertEquals(1, repository.linkCount());
    }

    @Test
    @Tag("H4Y-195-AC-4")
    void onConfirmImport_addStockToLinkedItem_whenPreviewResolvedLinkedItem() throws IOException {
        StockItem linked = importLinkedItem();
        StockImport preview = service.prepareImport(file("pedido.xml", productHeroXml()), manager);

        service.confirmImport(preview, manager);

        assertEquals(505, stockOf(linked));
        assertEquals(2, repository.count());
        assertEquals(10, stockOf(towel));
        assertEquals(1, repository.linkCount());
    }

    @Test
    @Tag("H4Y-195-AC-3")
    void onConfirmImport_saveStockAndSupplierLinks_whenUserConfirmsPreview() throws IOException {
        StockImport preview = service.prepareImport(file("pedido.json", cateringJson()), manager);

        StockImport saved = service.confirmImport(preview, manager);

        assertNotNull(saved.getId());
        assertEquals("964070328", saved.getSupplierPartyId());
        assertEquals(10000, repository.findByName("Croissant Brioche délifrance").orElseThrow()
                .getStockQuantity());
        assertEquals(200, repository.findByName("Pão Campagne Francês").orElseThrow()
                .getStockQuantity());
        assertEquals(3, repository.linkCount());
        assertEquals(repository.findBySupplierItem("964070328", "13576129").orElseThrow().getId(),
                repository.findBySupplierItem("964070328", "659985100").orElseThrow().getId());
        assertEquals(1, repository.findImports().size());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onConfirmImport_saveLinkAndStock_whenCatalogueItemIsMatchedByName() throws IOException {
        StockImport preview = service.prepareImport(file("pedido.xml", productHeroXml()), manager);

        StockImport saved = service.confirmImport(preview, manager);

        assertEquals(510, stockOf(towel));
        assertEquals(towel.getId(), repository.findBySupplierItem(XML_PARTY_ID, XML_ITEM_CODE)
                .orElseThrow().getId());
        assertEquals(XML_ITEM_CODE, saved.getMovements().get(0).getSupplierItemCode());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onConfirmImport_saveReviewedQuantities_whenFileChangesAfterPreview() throws IOException {
        String path = file("pedido.xml", productHeroXml());
        StockImport preview = service.prepareImport(path, manager);
        file("pedido.xml", orderXml(xmlLine(1, XML_ITEM_CODE, TOWEL, "Unit", "999", null,
                "2.51", "EUR", "23")));

        service.confirmImport(preview, manager);

        assertEquals(510, stockOf(towel));
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onConfirmImport_saveConfirmingUserAndTimeOfConfirm_whenReceptionistConfirms()
            throws IOException {
        StockImport preview = service.prepareImport(file("pedido.xml", productHeroXml()),
                receptionist);
        LocalDateTime before = LocalDateTime.now().withNano(0);

        StockImport saved = service.confirmImport(preview, receptionist);

        assertEquals(receptionist, saved.getUser());
        assertTrue(!saved.getImportedAt().isBefore(before));
        assertTrue(saved.getMovements().stream()
                .allMatch(m -> m.getUser() == receptionist && m.getType() == MovementType.ENTRY
                        && m.getDateTime().equals(saved.getImportedAt())));
    }

    @Test
    @Tag("H4Y-195-AC-7")
    void onPrepareImport_throwAndSaveNothing_whenFileIsTheLegacyDeliveryFormat()
            throws IOException {
        String path = file("pedido.xml", legacyDeliveryXml());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.prepareImport(path, manager));

        assertEquals("Formato do ficheiro não suportado. "
                + "Use o formato Order (Header, SupplierParty, Line).", error.getMessage());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onPrepareImport_throwAccessDenied_whenUserIsRestaurantStaff() throws IOException {
        String path = file("pedido.xml", productHeroXml());

        assertThrows(AccessDeniedException.class, () -> service.prepareImport(path,
                new RestaurantStaff(3L, "João Lima", "joao", "hash")));
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onConfirmImport_throwAccessDeniedAndSaveNothing_whenRestaurantStaffConfirms()
            throws IOException {
        StockImport preview = service.prepareImport(file("pedido.xml", productHeroXml()), manager);

        assertThrows(AccessDeniedException.class, () -> service.confirmImport(preview,
                new RestaurantStaff(3L, "João Lima", "joao", "hash")));
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onConfirmImport_throw_whenNoFileWasLoaded() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.confirmImport(null, manager));

        assertEquals("Carregue um ficheiro antes de confirmar.", error.getMessage());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onConfirmImport_throwAndSaveOnce_whenPreviewIsConfirmedTwice() throws IOException {
        StockImport saved = service.confirmImport(
                service.prepareImport(file("pedido.xml", productHeroXml()), manager), manager);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.confirmImport(saved, manager));

        assertEquals("Esta importação já foi guardada.", error.getMessage());
        assertEquals(510, stockOf(towel));
        assertEquals(1, repository.findImports().size());
    }

    @Test
    @Tag("H4Y-195-AC-9")
    void onConfirmImport_throwAndSaveNothing_whenPreviewQuantityIsNotValid() {
        LocalDateTime now = LocalDateTime.now();
        StockImport bad = new StockImport(null, "ProductHero", XML_PARTY_ID, now,
                StockFileFormat.XML, manager, List.of(new StockMovement(
                        new StockItem(null, TOWEL, "Unit", 0), MovementType.ENTRY, 0, null, now,
                        manager, XML_ITEM_CODE)));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.confirmImport(bad, manager));

        assertEquals("A quantidade do item 1 tem de ser maior que zero.", error.getMessage());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onConfirmImport_throwAndSaveNothing_whenPreviewHasNoItems() {
        StockImport empty = new StockImport(null, "ProductHero", XML_PARTY_ID, LocalDateTime.now(),
                StockFileFormat.XML, manager, List.of());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.confirmImport(empty, manager));

        assertEquals("O ficheiro não tem itens.", error.getMessage());
        assertNothingSaved();
    }
}
