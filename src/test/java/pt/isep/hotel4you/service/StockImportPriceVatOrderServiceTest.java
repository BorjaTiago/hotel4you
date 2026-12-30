package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pt.isep.hotel4you.data.InMemoryItemRepository;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.User;

/** Tests saving unit price, VAT with location and order data on stock import (H4Y-197). */
class StockImportPriceVatOrderServiceTest {

    private static final User MANAGER = new Manager(1L, "Ana Silva", "ana", "hash");

    private InMemoryItemRepository items;
    private StockService service;

    @TempDir
    Path folder;

    @BeforeEach
    void setUp() {
        items = new InMemoryItemRepository();
        service = new StockService(items);
    }

    private String writeFile(String name, String content) throws IOException {
        Path file = folder.resolve(name);
        Files.writeString(file, content);
        return file.toString();
    }

    @Test
    @Tag("H4Y-197-AC-1")
    void onImportStock_saveBoxUnitPriceAndVat_whenXmlHasBoxLine() throws IOException {
        String file = writeFile("product-hero.xml", """
                <?xml version="1.0" encoding="UTF-8"?>
                <Order>
                  <Header>
                    <OrderNumber>OC56974</OrderNumber>
                    <OrderDate><Date><Year>2026</Year><Month>10</Month><Day>05</Day></Date></OrderDate>
                    <SupplierParty>
                      <PartyIdentifier>11PT920</PartyIdentifier>
                      <NameAddress><Name>ProductHero</Name></NameAddress>
                    </SupplierParty>
                  </Header>
                  <Line>
                    <LineNumber>1</LineNumber>
                    <Product>
                      <ProductIdentifier Agency="Supplier">PZ-1989</ProductIdentifier>
                      <ProductDescription>Toalha de banho 400g cinza</ProductDescription>
                    </Product>
                    <Quantity QuantityType="Count"><Value UOM="Box">50</Value></Quantity>
                    <InformationalQuantity QuantityType="Count"><Value UOM="Unit">500</Value></InformationalQuantity>
                    <PricePerUnit>
                      <CurrencyValue CurrencyType="EUR">2.51</CurrencyValue>
                      <Value UOM="Unit">1</Value>
                    </PricePerUnit>
                    <MonetaryAdjustment AdjustmentType="Tax">
                      <TaxAdjustment TaxType="VAT">
                        <TaxPercent>23</TaxPercent>
                        <TaxLocation>PT</TaxLocation>
                      </TaxAdjustment>
                    </MonetaryAdjustment>
                  </Line>
                </Order>
                """);

        StockImport saved = service.importStock(file, MANAGER);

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
    void onImportStock_saveTaxLocationAndUnitPrice_whenJsonHasForeignVat() throws IOException {
        String file = writeFile("catering.json", """
                {
                  "Order": {
                    "Header": {
                      "OrderNumber": "X012X",
                      "OrderDate": "2026-11-06",
                      "SupplierParty": {
                        "PartyIdentifier": "964070328",
                        "NameAddress": {"Name": "L'industrie Alimentaire"}
                      }
                    },
                    "Line": [
                      {
                        "LineNumber": 1,
                        "Product": {
                          "ProductIdentifier": [{"Agency": "Supplier", "Code": "63279196"}],
                          "ProductDescription": "Croissant Brioche"
                        },
                        "Quantity": {"Value": {"UOM": "Unit", "Value": 10000}},
                        "PricePerUnit": {
                          "CurrencyValue": {"CurrencyType": "EUR", "Value": 0.25},
                          "Value": {"UOM": "Unit", "Value": 1}
                        },
                        "MonetaryAdjustment": {
                          "AdjustmentType": "Tax",
                          "TaxAdjustment": {"TaxType": "VAT", "TaxPercent": 20, "TaxLocation": "FR"}
                        }
                      }
                    ]
                  }
                }
                """);

        StockImport saved = service.importStock(file, MANAGER);

        assertEquals("X012X", saved.getOrderNumber());
        assertEquals(LocalDate.of(2026, 11, 6), saved.getOrderDate());
        StockMovement movement = saved.getMovements().get(0);
        assertEquals(new BigDecimal("0.2500"), movement.getUnitPrice());
        assertEquals(0, new BigDecimal("20").compareTo(movement.getTaxPercent()));
        assertEquals("FR", movement.getTaxLocation());

        StockItem item = items.findByName("Croissant Brioche").orElseThrow();
        assertEquals(new BigDecimal("0.2500"), item.getUnitPrice());
        assertEquals(0, new BigDecimal("20").compareTo(item.getTaxPercent()));
        assertEquals("FR", item.getTaxLocation());
    }

    @Test
    @Tag("H4Y-197-AC-3")
    void onImportStock_updateItemPriceAndKeepOldMovementPrice_whenItemIsImportedAgain()
            throws IOException {
        String firstFile = writeFile("first.json", jsonOrder("ORD-1", "2026-10-01",
                jsonLine(1, "PZ-1", "Toalha", 100, "0.24", "20", "FR")));
        String secondFile = writeFile("second.json", jsonOrder("ORD-2", "2026-10-05",
                jsonLine(1, "PZ-1", "Toalha", 50, "0.251", "23", "PT")));

        service.importStock(firstFile, MANAGER);
        service.importStock(secondFile, MANAGER);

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
    void onImportStock_saveOrderNumberAndDateAndKeepLoadTimeOnMovement_whenXmlHasOrderDate()
            throws IOException {
        String file = writeFile("order-date.xml", """
                <?xml version="1.0" encoding="UTF-8"?>
                <Order>
                  <Header>
                    <OrderNumber>OC56974</OrderNumber>
                    <OrderDate>
                      <Year>2026</Year>
                      <Month>10</Month>
                      <Day>5</Day>
                    </OrderDate>
                    <SupplierParty>
                      <PartyIdentifier>11PT920</PartyIdentifier>
                      <NameAddress><Name>ProductHero</Name></NameAddress>
                    </SupplierParty>
                  </Header>
                  <Line>
                    <LineNumber>1</LineNumber>
                    <Product>
                      <ProductIdentifier Agency="Supplier">PZ-1989</ProductIdentifier>
                      <ProductDescription>Toalha</ProductDescription>
                    </Product>
                    <Quantity QuantityType="Count"><Value UOM="Unit">10</Value></Quantity>
                    <PricePerUnit>
                      <CurrencyValue CurrencyType="EUR">1.5</CurrencyValue>
                      <Value UOM="Unit">1</Value>
                    </PricePerUnit>
                    <MonetaryAdjustment AdjustmentType="Tax">
                      <TaxAdjustment TaxType="VAT">
                        <TaxPercent>23</TaxPercent>
                        <TaxLocation>PT</TaxLocation>
                      </TaxAdjustment>
                    </MonetaryAdjustment>
                  </Line>
                </Order>
                """);

        StockImport saved = service.importStock(file, MANAGER);

        assertEquals("OC56974", saved.getOrderNumber());
        assertEquals(LocalDate.of(2026, 10, 5), saved.getOrderDate());
        StockMovement movement = saved.getMovements().get(0);
        assertEquals(saved.getImportedAt(), movement.getDateTime());
        assertNotEquals(LocalDate.of(2026, 10, 5), movement.getDateTime().toLocalDate());
    }

    @Test
    @Tag("H4Y-197-AC-5")
    void onImportStock_sumQuantityAndKeepLastLinePrice_whenSameItemAppearsTwiceInFile()
            throws IOException {
        String file = writeFile("duplicate.json", jsonOrder("ORD-DUP", "2026-10-08",
                jsonLine(1, "PZ-1", "Toalha", 100, "0.24", "20", "FR") + ","
                + jsonLine(2, "PZ-1", "Toalha", 50, "0.251", "23", "PT")));

        StockImport saved = service.importStock(file, MANAGER);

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
    void onConfirmImport_preservePriceVatAndOrderData_whenConfirmedFromPreview() throws IOException {
        String file = writeFile("preview.json", jsonOrder("ORD-99", "2026-10-12",
                jsonLine(1, "PZ-9", "Sabonete", 20, "0.45", "23", "PT")));

        StockImport preview = service.prepareImport(file, MANAGER);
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
    void onImportStock_keepNullOrderDateAndLocation_whenFileOmitsOptionalFields() throws IOException {
        String file = writeFile("minimal.json", """
                {
                  "Order": {
                    "Header": {
                      "SupplierParty": {
                        "PartyIdentifier": "11PT920",
                        "NameAddress": {"Name": "ProductHero"}
                      }
                    },
                    "Line": [
                      {
                        "LineNumber": 1,
                        "Product": {
                          "ProductIdentifier": [{"Agency": "Supplier", "Code": "C-1"}],
                          "ProductDescription": "Lençol"
                        },
                        "Quantity": {"Value": {"UOM": "Unit", "Value": 10}},
                        "PricePerUnit": {
                          "CurrencyValue": {"CurrencyType": "EUR", "Value": 4.2},
                          "Value": {"UOM": "Unit", "Value": 1}
                        },
                        "MonetaryAdjustment": {
                          "AdjustmentType": "Tax",
                          "TaxAdjustment": {"TaxType": "VAT", "TaxPercent": 23}
                        }
                      }
                    ]
                  }
                }
                """);

        StockImport saved = service.importStock(file, MANAGER);

        assertNull(saved.getOrderNumber());
        assertNull(saved.getOrderDate());
        assertNull(saved.getMovements().get(0).getTaxLocation());
        assertEquals(new BigDecimal("4.2000"), saved.getMovements().get(0).getUnitPrice());
    }

    private static String jsonOrder(String orderNumber, String orderDate, String lines) {
        return """
                {
                  "Order": {
                    "Header": {
                      "OrderNumber": "%s",
                      "OrderDate": "%s",
                      "SupplierParty": {
                        "PartyIdentifier": "11PT920",
                        "NameAddress": {"Name": "ProductHero"}
                      }
                    },
                    "Line": [%s]
                  }
                }
                """.formatted(orderNumber, orderDate, lines);
    }

    private static String jsonLine(int number, String code, String name, int quantity,
            String price, String tax, String location) {
        return """
                {
                  "LineNumber": %d,
                  "Product": {
                    "ProductIdentifier": [{"Agency": "Supplier", "Code": "%s"}],
                    "ProductDescription": "%s"
                  },
                  "Quantity": {"Value": {"UOM": "Unit", "Value": %d}},
                  "PricePerUnit": {
                    "CurrencyValue": {"CurrencyType": "EUR", "Value": %s},
                    "Value": {"UOM": "Unit", "Value": 1}
                  },
                  "MonetaryAdjustment": {
                    "AdjustmentType": "Tax",
                    "TaxAdjustment": {"TaxType": "VAT", "TaxPercent": %s, "TaxLocation": "%s"}
                  }
                }
                """.formatted(number, code, name, quantity, price, tax, location);
    }
}
