package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static pt.isep.hotel4you.utils.OrderTestFixtures.resourcePath;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.data.InMemoryItemRepository;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.StockUnit;
import pt.isep.hotel4you.domain.User;

/** Tests saving unit price, VAT with location and order data on stock import (H4Y-197). */
class StockImportPriceVatOrderServiceTest {

    private static final User MANAGER = new Manager(1L, "Ana Silva", "ana", "hash");

    private InMemoryItemRepository items;
    private StockService service;

    @BeforeEach
    void setUp() {
        items = new InMemoryItemRepository();
        service = new StockService(items);
    }

    @Test
    @Tag("H4Y-197-AC-1")
    void onImportStock_saveBoxUnitPriceAndVat_whenXmlHasBoxLine() {
        StockImport saved = service.importStock(resourcePath("product-hero.xml"), MANAGER);

        StockMovement movement = saved.getMovements().get(0);
        assertEquals(500, movement.getQuantity());
        assertEquals(new BigDecimal("0.2510"), movement.getUnitPrice());
        assertEquals(0, new BigDecimal("23").compareTo(movement.getTaxPercent()));
        assertEquals("PT", movement.getTaxLocation());

        StockItem item = items.findByName("Toalha de banho 400g cinza").orElseThrow();
        assertEquals(new BigDecimal("0.2510"), item.getUnitPrice());
        assertEquals(0, new BigDecimal("23").compareTo(item.getTaxPercent()));
        assertEquals("PT", item.getTaxLocation());
    }

    @Test
    @Tag("H4Y-197-AC-2")
    void onImportStock_saveTaxLocationAndUnitPrice_whenJsonHasForeignVat() {
        StockImport saved = service.importStock(resourcePath("catering.json"), MANAGER);

        assertEquals("X012X", saved.getOrderNumber());
        assertEquals(LocalDate.of(2026, 11, 6), saved.getOrderDate());
        StockMovement movement = saved.getMovements().get(0);
        assertEquals(new BigDecimal("0.2500"), movement.getUnitPrice());
        assertEquals(0, new BigDecimal("20").compareTo(movement.getTaxPercent()));
        assertEquals("FR", movement.getTaxLocation());

        StockItem item = items.findByName("Croissant Brioche délifrance").orElseThrow();
        assertEquals(new BigDecimal("0.2500"), item.getUnitPrice());
        assertEquals(0, new BigDecimal("20").compareTo(item.getTaxPercent()));
        assertEquals("FR", item.getTaxLocation());
    }

    @Test
    @Tag("H4Y-197-AC-3")
    void onImportStock_updateItemPriceAndKeepOldMovementPrice_whenItemIsImportedAgain() {
        service.importStock(resourcePath("order-first.json"), MANAGER);
        service.importStock(resourcePath("order-second.json"), MANAGER);

        StockItem item = items.findByName("Toalha").orElseThrow();
        assertEquals(150, item.getStockQuantity());
        assertEquals(new BigDecimal("0.2510"), item.getUnitPrice());
        assertEquals(0, new BigDecimal("23").compareTo(item.getTaxPercent()));
        assertEquals("PT", item.getTaxLocation());

        List<StockMovement> all = items.movements();
        assertEquals(2, all.size());
        assertEquals(new BigDecimal("0.2400"), all.get(0).getUnitPrice());
        assertEquals(0, new BigDecimal("20").compareTo(all.get(0).getTaxPercent()));
        assertEquals("FR", all.get(0).getTaxLocation());
        assertEquals(new BigDecimal("0.2510"), all.get(1).getUnitPrice());
        assertEquals(0, new BigDecimal("23").compareTo(all.get(1).getTaxPercent()));
        assertEquals("PT", all.get(1).getTaxLocation());
    }

    @Test
    @Tag("H4Y-197-AC-4")
    void onImportStock_saveOrderNumberAndDateAndKeepLoadTimeOnMovement_whenXmlHasOrderDate() {
        StockImport saved = service.importStock(resourcePath("order-with-date.xml"), MANAGER);

        assertEquals("OC56974", saved.getOrderNumber());
        assertEquals(LocalDate.of(2026, 10, 5), saved.getOrderDate());
        StockMovement movement = saved.getMovements().get(0);
        assertEquals(saved.getImportedAt(), movement.getDateTime());
        assertNotEquals(LocalDate.of(2026, 10, 5), movement.getDateTime().toLocalDate());
    }

    @Test
    @Tag("H4Y-197-AC-5")
    void onImportStock_sumQuantityAndKeepLastLinePrice_whenSameItemAppearsTwiceInFile() {
        StockImport saved = service.importStock(resourcePath("order-duplicate-item.json"), MANAGER);

        StockItem item = items.findByName("Toalha").orElseThrow();
        assertEquals(150, item.getStockQuantity());
        assertEquals(new BigDecimal("0.2510"), item.getUnitPrice());
        assertEquals(0, new BigDecimal("23").compareTo(item.getTaxPercent()));
        assertEquals("PT", item.getTaxLocation());

        List<StockMovement> entries = saved.getMovements();
        assertEquals(2, entries.size());
        assertEquals(new BigDecimal("0.2400"), entries.get(0).getUnitPrice());
        assertEquals(0, new BigDecimal("20").compareTo(entries.get(0).getTaxPercent()));
        assertEquals("FR", entries.get(0).getTaxLocation());
        assertEquals(new BigDecimal("0.2510"), entries.get(1).getUnitPrice());
        assertEquals(0, new BigDecimal("23").compareTo(entries.get(1).getTaxPercent()));
        assertEquals("PT", entries.get(1).getTaxLocation());
    }

    @Test
    @Tag("H4Y-197-AC-1")
    @Tag("H4Y-197-AC-4")
    void onConfirmImport_preservePriceVatAndOrderData_whenConfirmedFromPreview() {
        StockImport preview = service.prepareImport(resourcePath("order-preview.json"), MANAGER);
        assertEquals("ORD-99", preview.getOrderNumber());
        assertEquals(LocalDate.of(2026, 10, 12), preview.getOrderDate());
        assertEquals(new BigDecimal("0.4500"), preview.getMovements().get(0).getUnitPrice());
        assertEquals("PT", preview.getMovements().get(0).getTaxLocation());

        StockImport saved = service.confirmImport(preview, MANAGER);
        assertEquals("ORD-99", saved.getOrderNumber());
        assertEquals(LocalDate.of(2026, 10, 12), saved.getOrderDate());
        assertEquals(new BigDecimal("0.4500"), saved.getMovements().get(0).getUnitPrice());
        assertEquals(0, new BigDecimal("23").compareTo(saved.getMovements().get(0).getTaxPercent()));
        assertEquals("PT", saved.getMovements().get(0).getTaxLocation());
    }

    @Test
    @Tag("H4Y-197-AC-4")
    void onImportStock_keepNullOrderDateAndLocation_whenFileOmitsOptionalFields() {
        StockImport saved = service.importStock(resourcePath("order-minimal.json"), MANAGER);

        assertNull(saved.getOrderNumber());
        assertNull(saved.getOrderDate());
        assertNull(saved.getMovements().get(0).getTaxLocation());
        assertEquals(new BigDecimal("4.2000"), saved.getMovements().get(0).getUnitPrice());
    }

    @Test
    @Tag("H4Y-196-AC-1")
    @Tag("H4Y-197-AC-1")
    void onImportStock_savePricePerKgAndVat_whenFileHasKilogramLine() {
        StockImport saved = service.importStock(resourcePath("order-kilogram.json"), MANAGER);

        StockMovement movement = saved.getMovements().get(0);
        assertEquals(StockUnit.KILOGRAM, movement.getItem().getUnit());
        assertEquals(25, movement.getQuantity());
        assertEquals(new BigDecimal("1.2500"), movement.getUnitPrice());
        assertEquals(0, new BigDecimal("6").compareTo(movement.getTaxPercent()));
        assertEquals("PT", movement.getTaxLocation());

        StockItem item = items.findByName("Farinha").orElseThrow();
        assertEquals(StockUnit.KILOGRAM, item.getUnit());
        assertEquals(25, item.getStockQuantity());
        assertEquals(new BigDecimal("1.2500"), item.getUnitPrice());
        assertEquals(0, new BigDecimal("6").compareTo(item.getTaxPercent()));
        assertEquals("PT", item.getTaxLocation());
    }

    @Test
    @Tag("H4Y-197-AC-2")
    void onConfirmImport_preserveFractionalVatAcrossPreviewItemMovementAndReport_whenVatHasThreeDecimals() {
        BigDecimal expectedVat = new BigDecimal("12.345");

        StockImport preview = service.prepareImport(resourcePath("order-vat-precision.json"), MANAGER);
        assertEquals(0, expectedVat.compareTo(preview.getMovements().get(0).getTaxPercent()));

        StockImport saved = service.confirmImport(preview, MANAGER);
        assertEquals(0, expectedVat.compareTo(saved.getMovements().get(0).getTaxPercent()));

        StockItem item = items.findByName("Azeite").orElseThrow();
        assertEquals(0, expectedVat.compareTo(item.getTaxPercent()));

        StockImport reopened = service.getImport(saved.getId(), MANAGER);
        assertEquals(0, expectedVat.compareTo(reopened.getMovements().get(0).getTaxPercent()));
    }
}
