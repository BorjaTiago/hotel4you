package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockUnit;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.User;
import pt.isep.hotel4you.service.ImportSupplier;

/** Tests the texts of the screen with the import reports (H4Y-129). */
class StockImportReportControllerTest {

    private static final User MANAGER = new Manager(1L, "Rui Costa", "rui", "hash");
    private static final LocalDateTime LOADED_AT = LocalDateTime.of(2026, 11, 27, 9, 5);

    private static StockImport delivery(String... items) {
        List<StockMovement> entries = java.util.Arrays.stream(items)
                .map(name -> new StockMovement(new StockItem(1L, name, StockUnit.UNIT, 5),
                        MovementType.ENTRY, 5, null, LOADED_AT, MANAGER))
                .toList();
        return new StockImport(3L, "Têxteis do Norte", LOADED_AT, StockFileFormat.XML, MANAGER,
                entries);
    }

    @Test
    @Tag("H4Y-129-AC-4")
    void onDateTimeText_showDayAndTime_whenImportHasTime() {
        assertEquals("27/11/2026 09:05", StockImportReportController.dateTimeText(LOADED_AT));
    }

    @Test
    @Tag("H4Y-129-AC-1")
    @Tag("H4Y-129-AC-2")
    void onSummaryText_showImportedCountAndNoRejected_whenImportIsChosen() {
        assertEquals("Têxteis do Norte, 27/11/2026 09:05, ficheiro XML, carregado por Rui Costa. "
                        + "Itens importados: 3. Não há itens rejeitados.",
                StockImportReportController.summaryText(delivery("Toalha", "Lençol", "Almofada")));
    }

    @Test
    @Tag("H4Y-129-AC-4")
    void onSummaryText_askToChoose_whenNoImportIsChosen() {
        assertEquals("Escolha uma importação na lista.", StockImportReportController.summaryText(null));
    }

    private static final ImportSupplier CATERING = new ImportSupplier("964070328", "Catering");
    private static final ImportSupplier HERO = new ImportSupplier("11PT920", "ProductHero");

    @Test
    @Tag("H4Y-203-AC-2")
    void onSupplierOptions_putAllFirst_whenSuppliersHaveImports() {
        List<ImportSupplier> options =
                StockImportReportController.supplierOptions(List.of(CATERING, HERO));

        assertEquals(List.of(StockImportReportController.ALL, CATERING, HERO), options);
        assertEquals("Todos", StockImportReportController.ALL.toString());
        assertNull(StockImportReportController.ALL.key());
    }

    @Test
    @Tag("H4Y-203-AC-6")
    void onSupplierOptions_showOnlyAll_whenNoImportExists() {
        assertEquals(List.of(StockImportReportController.ALL),
                StockImportReportController.supplierOptions(List.of()));
    }

    @Test
    @Tag("H4Y-203-AC-2")
    void onToString_showSupplierName_whenSupplierIsInList() {
        assertEquals("Catering", CATERING.toString());
    }

    @Test
    @Tag("H4Y-203-AC-5")
    void onKeepChoice_keepSupplier_whenListIsRefreshed() {
        List<ImportSupplier> refreshed = StockImportReportController.supplierOptions(
                List.of(new ImportSupplier("964070328", "Catering"), HERO));

        assertEquals(CATERING, StockImportReportController.keepChoice(refreshed, CATERING));
    }

    @Test
    @Tag("H4Y-203-AC-3")
    void onKeepChoice_chooseAll_whenNothingIsChosen() {
        List<ImportSupplier> options = StockImportReportController.supplierOptions(List.of(HERO));

        assertEquals(StockImportReportController.ALL,
                StockImportReportController.keepChoice(options, null));
    }

    private static StockImport supplierImport(String name, String partyId) {
        return new StockImport(4L, name, partyId, LOADED_AT, StockFileFormat.XML, MANAGER,
                List.of());
    }

    @Test
    @Tag("H4Y-203-AC-3")
    void onSupplierText_showPartyId_whenOtherSupplierHasSameName() {
        StockImport hero = supplierImport("ProductHero", "11PT920");
        StockImport otherHero = supplierImport("producthero", "22PT555");

        assertEquals("ProductHero (11PT920)",
                StockImportReportController.supplierText(hero, List.of(hero, otherHero)));
        assertEquals("producthero (22PT555)",
                StockImportReportController.supplierText(otherHero, List.of(hero, otherHero)));
    }

    @Test
    @Tag("H4Y-203-AC-3")
    void onSupplierText_showNameOnly_whenSameSupplierImportsTwice() {
        StockImport first = supplierImport("ProductHero", "11PT920");
        StockImport second = supplierImport("ProductHero", "11PT920");

        assertEquals("ProductHero",
                StockImportReportController.supplierText(first, List.of(first, second)));
    }

    @Test
    @Tag("H4Y-203-AC-3")
    void onSupplierText_showNameOnly_whenNameIsUnique() {
        StockImport hero = supplierImport("ProductHero", "11PT920");
        StockImport catering = supplierImport("Catering", "964070328");

        assertEquals("ProductHero",
                StockImportReportController.supplierText(hero, List.of(hero, catering)));
    }

    @Test
    @Tag("H4Y-203-AC-3")
    void onSupplierText_showNameOnly_whenOldImportWithoutPartyIdHasSameName() {
        StockImport old = supplierImport("ProductHero", null);
        StockImport hero = supplierImport("ProductHero", "11PT920");

        assertEquals("ProductHero",
                StockImportReportController.supplierText(old, List.of(old, hero)));
        assertEquals("ProductHero (11PT920)",
                StockImportReportController.supplierText(hero, List.of(old, hero)));
    }

    @Test
    @Tag("H4Y-203-AC-5")
    void onKeepChoice_chooseAll_whenChosenSupplierIsGone() {
        List<ImportSupplier> options = StockImportReportController.supplierOptions(List.of(HERO));

        assertEquals(StockImportReportController.ALL,
                StockImportReportController.keepChoice(options, CATERING));
    }

    @Test
    @Tag("H4Y-197-AC-4")
    void onSummaryText_includeOrderNumberAndDate_whenImportHasOrderData() {
        StockImport report = new StockImport(9L, "ProductHero", "11PT920", LOADED_AT,
                StockFileFormat.XML, MANAGER, List.of())
                .withOrder("OC56974", java.time.LocalDate.of(2026, 10, 5));

        assertEquals("ProductHero, 27/11/2026 09:05, ficheiro XML, encomenda OC56974 (05/10/2026), "
                        + "carregado por Rui Costa. Itens importados: 0. Não há itens rejeitados.",
                StockImportReportController.summaryText(report));
    }

    @Test
    @Tag("H4Y-197-AC-4")
    void onOrderText_formatOrderNumberAndDate_whenPresent() {
        StockImport withOrder = new StockImport(9L, "ProductHero", "11PT920", LOADED_AT,
                StockFileFormat.XML, MANAGER, List.of())
                .withOrder("OC56974", java.time.LocalDate.of(2026, 10, 5));
        StockImport withoutOrder = supplierImport("ProductHero", "11PT920");

        assertEquals("OC56974 (05/10/2026)", StockImportReportController.orderText(withOrder));
        assertEquals("-", StockImportReportController.orderText(withoutOrder));
    }
}
