package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static pt.isep.hotel4you.utils.OrderTestFixtures.legacyDeliveryXml;
import static pt.isep.hotel4you.utils.OrderTestFixtures.orderXml;
import static pt.isep.hotel4you.utils.OrderTestFixtures.orderXmlWithHeader;
import static pt.isep.hotel4you.utils.OrderTestFixtures.productHeroXml;
import static pt.isep.hotel4you.utils.OrderTestFixtures.xmlHeader;
import static pt.isep.hotel4you.utils.OrderTestFixtures.xmlLine;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pt.isep.hotel4you.domain.StockFileFormat;

/** Tests that the XML reader reads the Order supplier file and refuses other files. */
class XmlStockFileReaderTest {

    private static final String INVALID = "O ficheiro XML não é válido.";
    private static final String UNSUPPORTED =
            "Formato do ficheiro não suportado. Use o formato Order (Header, SupplierParty, Line).";

    private final XmlStockFileReader reader = new XmlStockFileReader();

    private IllegalArgumentException refuse(String content) {
        return assertThrows(IllegalArgumentException.class, () -> reader.read(content));
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onFormat_returnXml_whenReaderIsXml() {
        assertEquals(StockFileFormat.XML, reader.format());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onRead_returnOneLinePerLine_whenFileIsOrder() {
        List<StockFileLine> lines = reader.read(orderXml(xmlLine(1), xmlLine(2)));

        assertEquals(2, lines.size());
        StockFileLine first = lines.get(0);
        assertEquals("ProductHero", first.supplierName());
        assertEquals("11PT920", first.supplierPartyId());
        assertEquals("PZ-1989", first.supplierItemCode());
        assertEquals("Toalha de banho", first.itemName());
        assertEquals("Unit", first.unit());
        assertEquals(10, first.quantity());
        assertEquals(0, new BigDecimal("2.51").compareTo(first.unitPrice()));
        assertEquals(0, new BigDecimal("23").compareTo(first.taxPercent()));
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onRead_returnUnitCount_whenLineIsInBoxWithInformationalCount() {
        String content = orderXml(xmlLine(1, "Box", "50", "500", "2.51", "EUR", "23"));

        StockFileLine result = reader.read(content).get(0);

        assertEquals("Unit", result.unit());
        assertEquals(500, result.quantity());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onRead_returnProductHeroLine_whenFileIsTheProductHeroSample() {
        List<StockFileLine> lines = reader.read(productHeroXml());

        assertEquals(1, lines.size());
        StockFileLine line = lines.get(0);
        assertEquals("ProductHero", line.supplierName());
        assertEquals("11PT920", line.supplierPartyId());
        assertEquals("PZ-1989", line.supplierItemCode());
        assertEquals("Toalha de banho 400g cinza", line.itemName());
        assertEquals("Unit", line.unit());
        assertEquals(500, line.quantity());
        assertEquals(0, new BigDecimal("2.51").compareTo(line.unitPrice()));
        assertEquals(0, new BigDecimal("23").compareTo(line.taxPercent()));
    }

    @Test
    @Tag("H4Y-195-AC-11")
    void onRead_throw_whenLineIsInBoxWithoutInformationalCount() {
        String content = orderXml(xmlLine(1),
                xmlLine(2, "Box", "50", null, "2.51", "EUR", "23"));

        assertEquals("A linha 2 tem unidade Box sem contagem em Unit.",
                refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-7")
    void onRead_throw_whenFileIsTheLegacyDeliveryFormat() {
        assertEquals(UNSUPPORTED, refuse(legacyDeliveryXml()).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-7")
    void onRead_throw_whenRootIsNotOrder() {
        assertEquals(UNSUPPORTED, refuse("<Invoice><Header/></Invoice>").getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenPricePerUnitIsMissing() {
        String content = orderXml(xmlLine(1),
                xmlLine(2, "Unit", "10", null, null, "EUR", "23"));

        assertEquals("Campo em falta na linha 2: PricePerUnit.", refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenTaxPercentIsMissing() {
        String content = orderXml(xmlLine(1, "Unit", "10", null, "2.51", "EUR", null));

        assertEquals("Campo em falta na linha 1: TaxPercent.", refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenPartyIdentifierIsMissing() {
        String content = orderXmlWithHeader(xmlHeader(null, "ProductHero"), xmlLine(1));

        assertEquals("Campo em falta na linha 1: PartyIdentifier.",
                refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenProductIdentifierIsMissing() {
        String content = orderXml(
                xmlLine(1, null, "Toalha de banho", "Unit", "10", null, "2.51", "EUR", "23"));

        assertEquals("Campo em falta na linha 1: ProductIdentifier.",
                refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenOrderHasNoLine() {
        assertEquals("O ficheiro não tem itens.", refuse(orderXml()).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-9")
    @ValueSource(strings = {"0", "-3"})
    void onRead_throw_whenQuantityIsNotPositive(String quantity) {
        String content = orderXml(xmlLine(1, "Unit", quantity, null, "2.51", "EUR", "23"));

        assertEquals("A quantidade da linha 1 tem de ser maior que zero.",
                refuse(content).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-10")
    @ValueSource(strings = {"dez", "1.5", "99999999999"})
    void onRead_throw_whenQuantityIsMalformed(String quantity) {
        String content = orderXml(xmlLine(1),
                xmlLine(2, "Unit", quantity, null, "2.51", "EUR", "23"));

        assertEquals("A quantidade da linha 2 não é um número válido.",
                refuse(content).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-12")
    @ValueSource(strings = {"USD", "GBP"})
    void onRead_throw_whenCurrencyIsNotEur(String currency) {
        String content = orderXml(xmlLine(1, "Unit", "10", null, "2.51", currency, "23"));

        assertEquals("A moeda da linha 1 tem de ser EUR.", refuse(content).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-1")
    @ValueSource(strings = {"", "   ", "isto não é XML", "<Order><Header>", "{\"Order\": {}}"})
    void onRead_throw_whenContentIsNotXml(String content) {
        assertEquals(INVALID, refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onRead_throw_whenContentIsNull() {
        assertEquals(INVALID, refuse(null).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onRead_throw_whenFileHasDoctype() {
        String content = """
                <?xml version="1.0"?>
                <!DOCTYPE Order [<!ENTITY name SYSTEM "file:///etc/passwd">]>
                <Order><Header><OrderNumber>&name;</OrderNumber></Header></Order>
                """;

        assertEquals(INVALID, refuse(content).getMessage());
    }
}
