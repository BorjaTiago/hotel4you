package pt.isep.hotel4you.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests that the file name gives the format of the supplier file. */
class StockFileFormatTest {

    @ParameterizedTest
    @Tag("H4Y-125-AC-1")
    @ValueSource(strings = {"entrega.xml", "ENTREGA.XML", "/tmp/fornecedor/entrega.Xml"})
    void onFromFileName_returnXml_whenExtensionIsXml(String fileName) {
        assertEquals(StockFileFormat.XML, StockFileFormat.fromFileName(fileName));
    }

    @ParameterizedTest
    @Tag("H4Y-126-AC-1")
    @ValueSource(strings = {"entrega.json", "ENTREGA.JSON"})
    void onFromFileName_returnJson_whenExtensionIsJson(String fileName) {
        assertEquals(StockFileFormat.JSON, StockFileFormat.fromFileName(fileName));
    }

    @ParameterizedTest
    @Tag("H4Y-125-AC-3")
    @Tag("H4Y-126-AC-4")
    @NullAndEmptySource
    @ValueSource(strings = {"entrega.txt", "entrega", "entrega.xml.bak", "xml"})
    void onFromFileName_throw_whenExtensionIsNotXmlOrJson(String fileName) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> StockFileFormat.fromFileName(fileName));

        assertEquals("O ficheiro tem de ser XML ou JSON.", error.getMessage());
    }
}
