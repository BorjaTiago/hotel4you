package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pt.isep.hotel4you.domain.StockFileFormat;

/**
 * Tests that the JSON reader reads the supplier file with the same fields as the XML file
 * (Q-59) and refuses other files.
 */
class JsonStockFileReaderTest {

    private static final String INVALID = "O ficheiro JSON não é válido.";
    private static final String NOT_FORMAT = "O ficheiro JSON não segue o formato: ";

    private final JsonStockFileReader reader = new JsonStockFileReader();

    private static String delivery(String items) {
        return """
                {
                  "supplier": "Têxteis do Norte",
                  "items": [%s]
                }
                """.formatted(items);
    }

    private static String item(String name, String unit, String quantity) {
        return "{\"name\": %s, \"unit\": %s, \"quantity\": %s}".formatted(name, unit, quantity);
    }

    private static IllegalArgumentException refuse(String content) {
        return assertThrows(IllegalArgumentException.class, () -> new JsonStockFileReader().read(content));
    }

    @Test
    @Tag("H4Y-126-AC-1")
    void onFormat_returnJson_whenReaderIsJson() {
        assertEquals(StockFileFormat.JSON, reader.format());
    }

    @Test
    @Tag("H4Y-126-AC-1")
    void onRead_returnOneLinePerItem_whenFileFollowsFormat() {
        String content = delivery(item("\"Toalha de banho\"", "\"unidade\"", "40") + ", "
                + item("\" Champô \"", "\" frasco \"", "\" 12 \""));

        List<StockFileLine> lines = reader.read(content);

        assertEquals(List.of(
                new StockFileLine("Têxteis do Norte", "Toalha de banho", "unidade", 40),
                new StockFileLine("Têxteis do Norte", "Champô", "frasco", 12)), lines);
    }

    @Test
    @Tag("H4Y-126-AC-1")
    void onRead_ignoreOtherFields_whenFileHasExtraData() {
        String content = """
                {"supplier": "Têxteis do Norte", "date": "2026-11-27",
                 "items": [{"name": "Toalha", "unit": "unidade", "quantity": 5, "note": "x"}]}
                """;

        assertEquals(List.of(new StockFileLine("Têxteis do Norte", "Toalha", "unidade", 5)),
                reader.read(content));
    }

    @ParameterizedTest
    @Tag("H4Y-126-AC-3")
    @ValueSource(strings = {"", "   ", "isto não é JSON", "{\"supplier\": \"A\", \"items\": [",
        "<delivery><supplier>A</supplier></delivery>", "{'supplier': 'A', 'items': []}",
        "{\"supplier\": \"A\", \"items\": []} extra"})
    void onRead_throw_whenContentIsNotJson(String content) {
        assertEquals(INVALID, refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-126-AC-3")
    void onRead_throw_whenContentIsNull() {
        assertEquals(INVALID, refuse(null).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-126-AC-3")
    @ValueSource(strings = {"[]", "\"texto\"", "12", "null"})
    void onRead_throw_whenRootIsNotObject(String content) {
        assertEquals(NOT_FORMAT + "o ficheiro tem de ser um objeto.", refuse(content).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-126-AC-3")
    @ValueSource(strings = {"{\"items\": [{\"name\": \"T\", \"unit\": \"u\", \"quantity\": 1}]}",
        "{\"supplier\": null, \"items\": [{\"name\": \"T\", \"unit\": \"u\", \"quantity\": 1}]}"})
    void onRead_throw_whenSupplierIsMissing(String content) {
        assertEquals(NOT_FORMAT + "falta \"supplier\".", refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-126-AC-3")
    void onRead_throw_whenSupplierIsNotText() {
        String content = "{\"supplier\": {\"name\": \"A\"}, \"items\": []}";

        assertEquals(NOT_FORMAT + "\"supplier\" tem de ser texto.", refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-126-AC-3")
    void onRead_throw_whenItemsIsMissing() {
        assertEquals(NOT_FORMAT + "falta \"items\".",
                refuse("{\"supplier\": \"A\"}").getMessage());
    }

    @Test
    @Tag("H4Y-126-AC-3")
    void onRead_throw_whenItemsIsNotList() {
        assertEquals(NOT_FORMAT + "\"items\" tem de ser uma lista.",
                refuse("{\"supplier\": \"A\", \"items\": {}}").getMessage());
    }

    @Test
    @Tag("H4Y-126-AC-3")
    void onRead_throw_whenItemsIsEmpty() {
        assertEquals("O ficheiro não tem itens.", refuse(delivery("")).getMessage());
    }

    @Test
    @Tag("H4Y-126-AC-3")
    void onRead_throw_whenItemIsNotObject() {
        String content = delivery(item("\"Toalha\"", "\"unidade\"", "1") + ", \"Lençol\"");

        assertEquals(NOT_FORMAT + "o item 2 tem de ser um objeto.", refuse(content).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-126-AC-3")
    @ValueSource(strings = {"name", "unit", "quantity"})
    void onRead_throw_whenItemFieldIsMissing(String field) {
        String full = "{\"name\": \"Toalha\", \"unit\": \"unidade\", \"quantity\": 1}";
        String content = delivery(full.replaceAll(",? ?\"" + field + "\": [^,}]+", "")
                .replace("{, ", "{"));

        assertEquals(NOT_FORMAT + "o item 1 não tem \"" + field + "\".",
                refuse(content).getMessage());
    }

    @Test
    @Tag("H4Y-126-AC-3")
    void onRead_throw_whenItemFieldIsNotText() {
        String content = delivery(item("[\"Toalha\"]", "\"unidade\"", "1"));

        assertEquals(NOT_FORMAT + "\"name\" do item 1 tem de ser texto.",
                refuse(content).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-126-AC-3")
    @ValueSource(strings = {"\"dez\"", "1.5", "\"\"", "99999999999", "true"})
    void onRead_throw_whenQuantityIsNotWholeNumber(String quantity) {
        String content = delivery(item("\"Toalha\"", "\"unidade\"", "1") + ", "
                + item("\"Lençol\"", "\"unidade\"", quantity));

        assertEquals("A quantidade do item 2 tem de ser um número inteiro.",
                refuse(content).getMessage());
    }
}
