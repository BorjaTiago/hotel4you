package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static pt.isep.hotel4you.utils.OrderTestFixtures.cateringJson;
import static pt.isep.hotel4you.utils.OrderTestFixtures.jsonHeader;
import static pt.isep.hotel4you.utils.OrderTestFixtures.jsonLine;
import static pt.isep.hotel4you.utils.OrderTestFixtures.legacyDeliveryJson;
import static pt.isep.hotel4you.utils.OrderTestFixtures.orderJson;
import static pt.isep.hotel4you.utils.OrderTestFixtures.orderJsonWithHeader;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pt.isep.hotel4you.domain.StockFileFormat;

/** Tests that the JSON reader reads the Order supplier file and refuses other files. */
class JsonStockFileReaderTest {

    private static final String INVALID = "O ficheiro JSON não é válido.";
    private static final String UNSUPPORTED =
            "Formato do ficheiro não suportado. Use o formato Order (Header, SupplierParty, Line).";
    private final JsonStockFileReader reader = new JsonStockFileReader();

    private IllegalArgumentException refuse(String content) {
        return assertThrows(IllegalArgumentException.class, () -> reader.read(content));
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onFormat_returnJson_whenReaderIsJson() {
        assertEquals(StockFileFormat.JSON, reader.format());
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onRead_returnOneLinePerLine_whenFileIsOrder() {
        List<StockFileLine> lines = reader.read(orderJson(jsonLine(1), jsonLine(2)));

        assertEquals(2, lines.size());
        StockFileLine first = lines.get(0);
        assertEquals("L'industrie Alimentaire", first.supplierName());
        assertEquals("964070328", first.supplierPartyId());
        assertEquals("63279196", first.supplierItemCode());
        assertEquals("Croissant Brioche délifrance", first.itemName());
        assertEquals("Unit", first.unit());
        assertEquals(10000, first.quantity());
        assertEquals(0, new BigDecimal("0.25").compareTo(first.unitPrice()));
        assertEquals(0, new BigDecimal("20").compareTo(first.taxPercent()));
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onRead_returnUnitCount_whenLineIsInBoxWithInformationalCount() {
        String content = orderJson(jsonLine(1, "Box", "50", "500", "2.51", "EUR", "23"));

        StockFileLine result = reader.read(content).get(0);

        assertEquals("Unit", result.unit());
        assertEquals(500, result.quantity());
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
        assertEquals(0, new BigDecimal("0.25").compareTo(first.unitPrice()));
        assertEquals("13576129", lines.get(1).supplierItemCode());
        assertEquals("659985100", lines.get(2).supplierItemCode());
        assertEquals("Pão Campagne Francês", lines.get(2).itemName());
        assertEquals(100, lines.get(2).quantity());
        assertEquals(0, new BigDecimal("2.12").compareTo(lines.get(2).unitPrice()));
        assertEquals(0, new BigDecimal("20").compareTo(lines.get(2).taxPercent()));
    }

    @Test
    @Tag("H4Y-195-AC-11")
    void onRead_throw_whenLineIsInBoxWithoutInformationalCount() {
        String content = orderJson(jsonLine(1),
                jsonLine(2, "Box", "50", null, "2.51", "EUR", "23"));

        assertEquals("A linha 2 tem unidade Box sem contagem em Unit.",
                refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-7")
    void onRead_throw_whenFileIsTheLegacyDeliveryFormat() {
        assertEquals(UNSUPPORTED, refuse(legacyDeliveryJson()).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-7")
    @ValueSource(strings = {"{\"Invoice\": {}}", "[]", "\"texto\"", "12", "null"})
    void onRead_throw_whenRootIsNotOrder(String content) {
        assertEquals(UNSUPPORTED, refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenPricePerUnitIsMissing() {
        String content = orderJson(jsonLine(1),
                jsonLine(2, "Unit", "10", null, null, "EUR", "20"));

        assertEquals("Campo em falta na linha 2: PricePerUnit.", refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenTaxPercentIsMissing() {
        String content = orderJson(jsonLine(1, "Unit", "10", null, "0.25", "EUR", null));

        assertEquals("Campo em falta na linha 1: TaxPercent.", refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenPartyIdentifierIsMissing() {
        String content = orderJsonWithHeader(jsonHeader(null, "A"), jsonLine(1));

        assertEquals("Campo em falta na linha 1: PartyIdentifier.",
                refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenProductIdentifierIsMissing() {
        String content = orderJson(jsonLine(1, null, "Croissant Brioche délifrance", "Unit",
                "10000", null, "0.25", "EUR", "20"));

        assertEquals("Campo em falta na linha 1: ProductIdentifier.",
                refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-8")
    void onRead_throw_whenOrderHasNoLine() {
        assertEquals("O ficheiro não tem itens.", refuse(orderJson()).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-9")
    @ValueSource(strings = {"0", "-3"})
    void onRead_throw_whenQuantityIsNotPositive(String quantity) {
        String content = orderJson(jsonLine(1, "Unit", quantity, null, "0.25", "EUR", "20"));

        assertEquals("A quantidade da linha 1 tem de ser maior que zero.",
                refuse(content).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-10")
    @ValueSource(strings = {"\"dez\"", "1.5", "99999999999", "true"})
    void onRead_throw_whenQuantityIsMalformed(String quantity) {
        String content = orderJson(jsonLine(1),
                jsonLine(2, "Unit", quantity, null, "0.25", "EUR", "20"));

        assertEquals("A quantidade da linha 2 não é um número válido.",
                refuse(content).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-12")
    @ValueSource(strings = {"USD", "GBP"})
    void onRead_throw_whenCurrencyIsNotEur(String currency) {
        String content = orderJson(jsonLine(1, "Unit", "10", null, "0.25", currency, "20"));

        assertEquals("A moeda da linha 1 tem de ser EUR.", refuse(content).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-2")
    @ValueSource(strings = {"", "   ", "isto não é JSON", "{\"Order\": {\"Header\": ",
        "<Order><Header/></Order>", "{'Order': {}}"})
    void onRead_throw_whenContentIsNotJson(String content) {
        assertEquals(INVALID, refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onRead_throw_whenContentIsNull() {
        assertEquals(INVALID, refuse(null).getMessage());
    }
}
