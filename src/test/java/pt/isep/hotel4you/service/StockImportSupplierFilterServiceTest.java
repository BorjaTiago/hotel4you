package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.data.InMemoryItemRepository;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.RestaurantStaff;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockUnit;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.User;

/** Tests that the stock service filters the import history by supplier (H4Y-203). */
class StockImportSupplierFilterServiceTest {

    private final User manager = new Manager(1L, "Rui Costa", "rui", "hash");

    private InMemoryItemRepository repository;
    private StockService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryItemRepository();
        service = new StockService(repository);
    }

    private StockImport saveImport(String name, String partyId, int day) {
        LocalDateTime loadedAt = LocalDateTime.of(2026, 12, day, 10, 0);
        StockMovement entry = new StockMovement(new StockItem(null, "Toalha", StockUnit.UNIT, 0),
                MovementType.ENTRY, 5, null, loadedAt, manager);
        return repository.saveImport(new StockImport(null, name, partyId, loadedAt,
                StockFileFormat.XML, manager, List.of(entry)));
    }

    private static List<Long> ids(List<StockImport> imports) {
        return imports.stream().map(StockImport::getId).toList();
    }

    @Test
    @Tag("H4Y-203-AC-1")
    void onListImports_returnOnlySupplierImports_whenSupplierIsChosen() {
        StockImport catering = saveImport("Catering", "964070328", 10);
        saveImport("ProductHero", "11PT920", 11);
        StockImport cateringAgain = saveImport("Catering", "964070328", 12);

        List<StockImport> imports = service.listImports(manager, "964070328");

        assertEquals(List.of(cateringAgain.getId(), catering.getId()), ids(imports));
    }

    @Test
    @Tag("H4Y-203-AC-1")
    void onListImports_keepSuppliersApart_whenTwoSuppliersHaveSameName() {
        StockImport first = saveImport("Catering", "964070328", 10);
        saveImport("Catering", "111111111", 11);

        List<StockImport> imports = service.listImports(manager, "964070328");

        assertEquals(List.of(first.getId()), ids(imports));
    }

    @Test
    @Tag("H4Y-203-AC-3")
    void onListImports_returnAllImports_whenNoSupplierIsChosen() {
        StockImport catering = saveImport("Catering", "964070328", 10);
        StockImport hero = saveImport("ProductHero", "11PT920", 11);

        List<StockImport> imports = service.listImports(manager, null);

        assertEquals(List.of(hero.getId(), catering.getId()), ids(imports));
    }

    @Test
    @Tag("H4Y-203-AC-1")
    void onListImports_useSupplierName_whenOldImportHasNoPartyId() {
        StockImport old = saveImport("Têxteis do Norte", null, 10);
        saveImport("ProductHero", "11PT920", 11);

        List<StockImport> imports = service.listImports(manager, "Têxteis do Norte");

        assertEquals(List.of(old.getId()), ids(imports));
    }

    @Test
    @Tag("H4Y-203-AC-2")
    void onListImportSuppliers_returnOneSupplierEachSortedByName_whenImportsExist() {
        saveImport("ProductHero", "11PT920", 10);
        saveImport("Catering", "964070328", 11);
        saveImport("ProductHero", "11PT920", 12);

        List<ImportSupplier> suppliers = service.listImportSuppliers(manager);

        assertEquals(List.of(new ImportSupplier("964070328", "Catering"),
                new ImportSupplier("11PT920", "ProductHero")), suppliers);
    }

    @Test
    @Tag("H4Y-203-AC-2")
    void onListImportSuppliers_showNewestName_whenSupplierChangedName() {
        saveImport("Product Hero Lda", "11PT920", 10);
        saveImport("ProductHero", "11PT920", 12);

        List<ImportSupplier> suppliers = service.listImportSuppliers(manager);

        assertEquals(List.of(new ImportSupplier("11PT920", "ProductHero")), suppliers);
    }

    @Test
    @Tag("H4Y-203-AC-4")
    void onGetImport_returnReport_whenImportIsChosenFromFilteredList() {
        saveImport("ProductHero", "11PT920", 10);
        saveImport("Catering", "964070328", 11);

        StockImport chosen = service.listImports(manager, "964070328").get(0);
        StockImport report = service.getImport(chosen.getId(), manager);

        assertEquals("Catering", report.getSupplierName());
        assertEquals(List.of("Toalha"),
                report.getMovements().stream().map(m -> m.getItem().getName()).toList());
    }

    @Test
    @Tag("H4Y-203-AC-2")
    void onListImportSuppliers_addPartyIdToName_whenTwoSuppliersHaveSameName() {
        saveImport("Catering", "964070328", 10);
        saveImport("catering", "111111111", 11);
        saveImport("ProductHero", "11PT920", 12);

        List<ImportSupplier> suppliers = service.listImportSuppliers(manager);

        assertEquals(List.of(new ImportSupplier("111111111", "catering (111111111)"),
                new ImportSupplier("964070328", "Catering (964070328)"),
                new ImportSupplier("11PT920", "ProductHero")), suppliers);
    }

    @Test
    @Tag("H4Y-203-AC-2")
    void onListImportSuppliers_keepNameOnly_whenOldImportWithoutPartyIdHasSameName() {
        saveImport("ProductHero", null, 10);
        saveImport("ProductHero", "11PT920", 11);

        List<ImportSupplier> suppliers = service.listImportSuppliers(manager);

        assertEquals(List.of(new ImportSupplier("11PT920", "ProductHero (11PT920)"),
                new ImportSupplier("ProductHero", "ProductHero")), suppliers);
    }

    @Test
    @Tag("H4Y-203-AC-6")
    void onListImportSuppliers_returnEmpty_whenNoImportExists() {
        assertTrue(service.listImportSuppliers(manager).isEmpty());
    }

    @Test
    @Tag("H4Y-203-AC-5")
    void onListImports_includeNewImport_whenSupplierImportsAgain() {
        StockImport first = saveImport("Catering", "964070328", 10);
        assertEquals(List.of(first.getId()), ids(service.listImports(manager, "964070328")));

        StockImport second = saveImport("Catering", "964070328", 12);

        assertEquals(List.of(second.getId(), first.getId()),
                ids(service.listImports(manager, "964070328")));
    }

    @Test
    @Tag("H4Y-203-AC-1")
    void onListImportSuppliers_throwAccessDenied_whenUserCannotImport() {
        User staff = new RestaurantStaff(3L, "João Lima", "joao", "hash");

        assertThrows(AccessDeniedException.class, () -> service.listImportSuppliers(staff));
        assertThrows(AccessDeniedException.class, () -> service.listImports(staff, "11PT920"));
    }

    @Test
    @Tag("H4Y-203-AC-1")
    void onGetSupplierKey_returnPartyId_whenImportHasPartyId() {
        StockImport stockImport = new StockImport(null, "Catering", "964070328",
                LocalDateTime.of(2026, 12, 10, 10, 0), StockFileFormat.JSON, manager, List.of());

        assertEquals("964070328", stockImport.getSupplierKey());
    }

    @Test
    @Tag("H4Y-203-AC-1")
    void onGetSupplierKey_returnName_whenPartyIdIsBlank() {
        StockImport stockImport = new StockImport(null, "Catering", " ",
                LocalDateTime.of(2026, 12, 10, 10, 0), StockFileFormat.JSON, manager, List.of());

        assertEquals("Catering", stockImport.getSupplierKey());
    }
}
