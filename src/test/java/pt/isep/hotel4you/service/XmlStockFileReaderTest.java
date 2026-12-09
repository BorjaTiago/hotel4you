package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pt.isep.hotel4you.domain.StockFileFormat;

/** Tests that the XML reader reads the supplier file of the team format and refuses other files. */
class XmlStockFileReaderTest {

    private static final String INVALID = "O ficheiro XML não é válido.";

    private final XmlStockFileReader reader = new XmlStockFileReader();

    private static String delivery(String items) {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <delivery>
                  <supplier>Têxteis do Norte</supplier>
                  <items>
                %s
                  </items>
                </delivery>
                """.formatted(items);
    }

    private static String item(String name, String unit, String quantity) {
        return "<item><name>%s</name><unit>%s</unit><quantity>%s</quantity></item>"
                .formatted(name, unit, quantity);
    }

    @Test
    @Tag("H4Y-125-AC-1")
    void onFormat_returnXml_whenReaderIsXml() {
        assertEquals(StockFileFormat.XML, reader.format());
    }

    @Test
    @Tag("H4Y-125-AC-1")
    void onRead_returnOneLinePerItem_whenFileFollowsFormat() {
        String content = delivery(item("Toalha de banho", "unidade", "40")
                + item(" Champô ", " frasco ", " 12 "));

        List<StockFileLine> lines = reader.read(content);

        assertEquals(List.of(
                new StockFileLine("Têxteis do Norte", "Toalha de banho", "unidade", 40),
                new StockFileLine("Têxteis do Norte", "Champô", "frasco", 12)), lines);
    }

    @Test
    @Tag("H4Y-125-AC-1")
    void onRead_ignoreOtherElements_whenFileHasExtraData() {
        String content = """
                <delivery>
                  <supplier>Têxteis do Norte</supplier>
                  <date>2026-11-27</date>
                  <items>
                    <item><name>Toalha</name><unit>unidade</unit><quantity>5</quantity><note>x</note></item>
                  </items>
                </delivery>
                """;

        assertEquals(List.of(new StockFileLine("Têxteis do Norte", "Toalha", "unidade", 5)),
                reader.read(content));
    }

    @ParameterizedTest
    @Tag("H4Y-125-AC-3")
    @ValueSource(strings = {"", "   ", "isto não é XML", "<delivery><supplier>A</supplier>",
        "{\"supplier\": \"A\"}"})
    void onRead_throw_whenContentIsNotXml(String content) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> reader.read(content));

        assertEquals(INVALID, error.getMessage());
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onRead_throw_whenContentIsNull() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> reader.read(null));

        assertEquals(INVALID, error.getMessage());
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onRead_throw_whenRootIsNotDelivery() {
        String content = "<order><supplier>A</supplier><items>"
                + item("Toalha", "unidade", "1") + "</items></order>";

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> reader.read(content));

        assertEquals("O ficheiro XML não segue o formato: falta <delivery>.", error.getMessage());
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onRead_throw_whenSupplierIsMissing() {
        String content = "<delivery><items>" + item("Toalha", "unidade", "1") + "</items></delivery>";

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> reader.read(content));

        assertEquals("O ficheiro XML não segue o formato: falta <supplier>.", error.getMessage());
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onRead_throw_whenSupplierAppearsTwice() {
        String content = "<delivery><supplier>A</supplier><supplier>B</supplier><items>"
                + item("Toalha", "unidade", "1") + "</items></delivery>";

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> reader.read(content));

        assertEquals("O ficheiro XML não segue o formato: só pode ter um <supplier>.",
                error.getMessage());
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onRead_throw_whenItemsIsMissing() {
        String content = "<delivery><supplier>A</supplier></delivery>";

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> reader.read(content));

        assertEquals("O ficheiro XML não segue o formato: falta <items>.", error.getMessage());
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onRead_throw_whenItemsHasNoItem() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> reader.read(delivery("")));

        assertEquals("O ficheiro não tem itens.", error.getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-125-AC-3")
    @ValueSource(strings = {"name", "unit", "quantity"})
    void onRead_throw_whenItemFieldIsMissing(String field) {
        String full = item("Toalha", "unidade", "1");
        String content = delivery(full.replaceAll("<" + field + ">[^<]*</" + field + ">", ""));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> reader.read(content));

        assertEquals("O ficheiro XML não segue o formato: o item 1 não tem <" + field + ">.",
                error.getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-125-AC-3")
    @ValueSource(strings = {"dez", "1.5", "", "99999999999"})
    void onRead_throw_whenQuantityIsNotWholeNumber(String quantity) {
        String content = delivery(item("Toalha", "unidade", "1") + item("Lençol", "unidade", quantity));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> reader.read(content));

        assertEquals("A quantidade do item 2 tem de ser um número inteiro.", error.getMessage());
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onRead_throw_whenFileHasDoctype() {
        String content = """
                <?xml version="1.0"?>
                <!DOCTYPE delivery [<!ENTITY name SYSTEM "file:///etc/passwd">]>
                <delivery><supplier>A</supplier><items>
                <item><name>&name;</name><unit>unidade</unit><quantity>1</quantity></item>
                </items></delivery>
                """;

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> reader.read(content));

        assertEquals(INVALID, error.getMessage());
    }
}
