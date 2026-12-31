package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static pt.isep.hotel4you.utils.OrderTestFixtures.cateringJson;
import static pt.isep.hotel4you.utils.OrderTestFixtures.jsonLine;
import static pt.isep.hotel4you.utils.OrderTestFixtures.orderJson;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockUnit;

/** Tests that the JSON reader reads the Order supplier file and refuses other files. */
class JsonStockFileReaderTest {

    private static final String INVALID = "O ficheiro JSON não é válido.";

    private final JsonStockFileReader reader = new JsonStockFileReader();

    private String refuse(String content) {
        return assertThrows(IllegalArgumentException.class, () -> reader.read(content))
                .getMessage();
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onFormat_returnJson_whenReaderIsJson() {
        assertEquals(StockFileFormat.JSON, reader.format());
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onRead_returnThreeLines_whenFileIsTheCateringSample() {
        List<StockFileLine> lines = reader.read(cateringJson());

        assertEquals(3, lines.size());
        StockFileLine first = lines.get(0);
        assertEquals("L'industrie Alimentaire", first.supplierName());
        assertEquals("964070328", first.supplierPartyId());
        assertEquals("63279196", first.supplierItemCode());
        assertEquals("Croissant Brioche délifrance", first.itemName());
        assertEquals(10000, first.quantity());
        assertEquals(0, new BigDecimal("0.2500").compareTo(first.unitPrice()));
        assertEquals(4, first.unitPrice().scale());
        assertEquals("FR", first.taxLocation());
        assertEquals("X012X", first.orderNumber());
        assertEquals(java.time.LocalDate.of(2026, 11, 6), first.orderDate());
        assertEquals("659985100", lines.get(2).supplierItemCode());
        assertEquals("Pão Campagne Francês", lines.get(2).itemName());
        assertEquals(0, new BigDecimal("20").compareTo(lines.get(2).taxPercent()));
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onRead_returnOneLinePerLine_whenFileHasManyLines() {
        List<StockFileLine> lines = reader.read(orderJson(jsonLine(1), jsonLine(2)));

        assertEquals(2, lines.size());
        assertEquals(StockUnit.UNIT, lines.get(1).unit());
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onRead_returnUnitCount_whenLineIsInBoxWithInformationalCount() {
        StockFileLine line = reader.read(
                orderJson(jsonLine(1, "Box", "50", "500", "2.51", "EUR", "23"))).get(0);

        assertEquals(StockUnit.UNIT, line.unit());
        assertEquals(500, line.quantity());
    }

    @Test
    @Tag("H4Y-196-AC-1")
    void onRead_returnKilogramUnit_whenLineIsInKilogram() {
        StockFileLine line = reader.read(
                orderJson(jsonLine(1, "Kilogram", "12", null, "1.50", "EUR", "6"))).get(0);

        assertEquals(StockUnit.KILOGRAM, line.unit());
        assertEquals(12, line.quantity());
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onRead_returnQuantity_whenQuantityIsText() {
        assertEquals(40, reader.read(
                orderJson(jsonLine(1, "Unit", "\"40\"", null, "0.25", "EUR", "20"))).get(0)
                .quantity());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-7")
    @ValueSource(strings = {"{\"Invoice\": {}}", "[]", "\"texto\"", "12", "null"})
    void onRead_throw_whenRootIsNotOrder(String content) {
        assertEquals("Formato do ficheiro não suportado. "
                + "Use o formato Order (Header, SupplierParty, Line).", refuse(content));
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenOrderHasNoLine() {
        assertEquals("O ficheiro não tem itens.", refuse(orderJson()));
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenPricePerUnitFieldIsMissing() {
        String content = orderJson(jsonLine(1),
                jsonLine(2, "Unit", "10", null, null, "EUR", "20"));

        assertEquals("Campo em falta na linha 2: PricePerUnit.", refuse(content));
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-2")
    @ValueSource(strings = {"", "   ", "isto não é JSON", "{\"Order\": {\"Header\": ",
        "<Order><Header/></Order>", "{'Order': {}}", "{\"Order\": {}} {}"})
    void onRead_throw_whenContentIsNotJson(String content) {
        assertEquals(INVALID, refuse(content));
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onRead_throw_whenContentIsNull() {
        assertEquals(INVALID, refuse(null));
    }
}
