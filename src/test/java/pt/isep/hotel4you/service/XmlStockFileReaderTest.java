package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static pt.isep.hotel4you.utils.OrderTestFixtures.orderXml;
import static pt.isep.hotel4you.utils.OrderTestFixtures.productHeroXml;
import static pt.isep.hotel4you.utils.OrderTestFixtures.xmlLine;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockUnit;

/** Tests that the XML reader reads the Order supplier file and refuses other files. */
class XmlStockFileReaderTest {

    private static final String INVALID = "O ficheiro XML não é válido.";

    private final XmlStockFileReader reader = new XmlStockFileReader();

    private String refuse(String content) {
        return assertThrows(IllegalArgumentException.class, () -> reader.read(content))
                .getMessage();
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onFormat_returnXml_whenReaderIsXml() {
        assertEquals(StockFileFormat.XML, reader.format());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onRead_returnLine_whenFileIsTheProductHeroSample() {
        List<StockFileLine> lines = reader.read(productHeroXml());

        assertEquals(1, lines.size());
        StockFileLine line = lines.get(0);
        assertEquals("ProductHero", line.supplierName());
        assertEquals("11PT920", line.supplierPartyId());
        assertEquals("PZ-1989", line.supplierItemCode());
        assertEquals("Toalha de banho 400g cinza", line.itemName());
        assertEquals(StockUnit.UNIT, line.unit());
        assertEquals(500, line.quantity());
        assertEquals(0, new BigDecimal("0.2510").compareTo(line.unitPrice()));
        assertEquals(4, line.unitPrice().scale());
        assertEquals(0, new BigDecimal("23").compareTo(line.taxPercent()));
        assertEquals("PT", line.taxLocation());
        assertEquals("OC56974", line.orderNumber());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onRead_returnOneLinePerLine_whenFileHasManyLines() {
        List<StockFileLine> lines = reader.read(orderXml(xmlLine(1), xmlLine(2)));

        assertEquals(2, lines.size());
        assertEquals(10, lines.get(1).quantity());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onRead_returnUnitCount_whenLineIsInBoxWithInformationalCount() {
        StockFileLine line = reader.read(
                orderXml(xmlLine(1, "Box", "50", "500", "2.51", "EUR", "23"))).get(0);

        assertEquals(StockUnit.UNIT, line.unit());
        assertEquals(500, line.quantity());
    }

    @Test
    @Tag("H4Y-196-AC-1")
    void onRead_returnKilogramUnit_whenLineIsInKilogram() {
        StockFileLine line = reader.read(
                orderXml(xmlLine(1, "Kilogram", "25", null, "1.80", "EUR", "6"))).get(0);

        assertEquals(StockUnit.KILOGRAM, line.unit());
        assertEquals(25, line.quantity());
    }

    @Test
    @Tag("H4Y-195-AC-7")
    void onRead_throw_whenRootIsNotOrder() {
        assertEquals("Formato do ficheiro não suportado. "
                + "Use o formato Order (Header, SupplierParty, Line).",
                refuse("<Invoice><Header/></Invoice>"));
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenOrderHasNoLine() {
        assertEquals("O ficheiro não tem itens.", refuse(orderXml()));
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenPricePerUnitElementIsMissing() {
        String content = orderXml(xmlLine(1), xmlLine(2, "Unit", "10", null, null, "EUR", "23"));

        assertEquals("Campo em falta na linha 2: PricePerUnit.", refuse(content));
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-1")
    @ValueSource(strings = {"", "   ", "isto não é XML", "<Order><Header>", "{\"Order\": {}}"})
    void onRead_throw_whenContentIsNotXml(String content) {
        assertEquals(INVALID, refuse(content));
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-1")
    @ValueSource(strings = {"<Extra/>", "<Order><Header/></Order>", "lixo"})
    void onRead_throw_whenContentFollowsRootElement(String trailing) {
        assertEquals(INVALID, refuse(orderXml(xmlLine(1)) + trailing));
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onRead_throw_whenContentIsNull() {
        assertEquals(INVALID, refuse(null));
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onRead_throw_whenFileHasDoctype() {
        String content = """
                <?xml version="1.0"?>
                <!DOCTYPE Order [<!ENTITY name SYSTEM "file:///etc/passwd">]>
                <Order><Header><OrderNumber>&name;</OrderNumber></Header></Order>
                """;

        assertEquals(INVALID, refuse(content));
    }
}
