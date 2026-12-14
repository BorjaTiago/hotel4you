package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.User;

/** Tests that the in-memory item repository links supplier codes to items like the database. */
class InMemoryItemRepositoryTest {

    private static final User USER = new Manager(1L, "Rui Costa", "rui", "hash");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 12, 14, 10, 0);

    private final InMemoryItemRepository repository = new InMemoryItemRepository();

    private static StockMovement entry(String name, String code, int quantity) {
        return new StockMovement(new StockItem(null, name, "unidade", 0), MovementType.ENTRY,
                quantity, null, NOW, USER, code);
    }

    private static StockImport load(String partyId, StockMovement... entries) {
        return new StockImport(null, "Supplier", partyId, NOW, StockFileFormat.XML, USER,
                List.of(entries));
    }

    @Test
    @Tag("H4Y-195-AC-3")
    void onSaveImport_createOneItemAndTwoLinks_whenSameNameHasTwoCodes() {
        StockImport saved = repository.saveImport(
                load("P1", entry("Toalha", "A-1", 10), entry("Toalha", "A-2", 5)));

        assertEquals(1, repository.count());
        assertEquals(2, repository.linkCount());
        assertEquals(15, repository.findByName("Toalha").orElseThrow().getStockQuantity());
        assertEquals(repository.findBySupplierItem("P1", "A-1").orElseThrow().getId(),
                repository.findBySupplierItem("P1", "A-2").orElseThrow().getId());
        assertEquals("P1", saved.getSupplierPartyId());
        assertEquals("A-2", saved.getMovements().get(1).getSupplierItemCode());
    }

    @Test
    @Tag("H4Y-195-AC-4")
    void onSaveImport_useLinkedItem_whenNameDiffers() {
        repository.saveImport(load("P1", entry("Toalha", "A-1", 10)));

        repository.saveImport(load("P1", entry("Toalha de banho", "A-1", 5)));

        assertEquals(1, repository.count());
        assertEquals(1, repository.linkCount());
        assertEquals(15, repository.findBySupplierItem("P1", "A-1").orElseThrow()
                .getStockQuantity());
    }

    @Test
    @Tag("H4Y-195-AC-5")
    void onSaveImport_shareItemWithTwoLinks_whenOtherSupplierUsesNameInOtherCase() {
        repository.saveImport(load("P1", entry("Toalha", "A-1", 10)));

        repository.saveImport(load("P2", entry("TOALHA", "Z-9", 4)));

        assertEquals(1, repository.count());
        assertEquals(2, repository.linkCount());
        assertEquals(14, repository.findBySupplierItem("P2", "Z-9").orElseThrow()
                .getStockQuantity());
    }

    @Test
    @Tag("H4Y-195-AC-3")
    void onSaveImport_useLowestIdByName_whenSeveralItemsMatch() {
        StockItem first = repository.save(new StockItem(null, "Sabonete", "unidade", 0));
        repository.save(new StockItem(null, "SABONETE", "unidade", 0));

        repository.saveImport(load("P1", entry("sabonete", "S-1", 3)));

        assertEquals(first.getId(), repository.findBySupplierItem("P1", "S-1").orElseThrow()
                .getId());
    }

    @Test
    @Tag("H4Y-195-AC-6")
    void onSaveImport_saveNoLink_whenPartyOrCodeIsBlank() {
        repository.saveImport(load("", entry("Toalha", "A-1", 10)));
        repository.saveImport(load("P1", entry("Lençol", " ", 10)));
        repository.saveImport(load(null, entry("Sabão", null, 10)));

        assertEquals(3, repository.count());
        assertEquals(0, repository.linkCount());
    }

    @Test
    @Tag("H4Y-195-AC-6")
    void onSaveImport_saveNoItemAndNoLink_whenImportFails() {
        repository.failNextImport();

        assertThrows(IllegalStateException.class,
                () -> repository.saveImport(load("P1", entry("Toalha", "A-1", 10))));

        assertEquals(0, repository.count());
        assertEquals(0, repository.linkCount());
        assertTrue(repository.findBySupplierItem("P1", "A-1").isEmpty());
    }
}
