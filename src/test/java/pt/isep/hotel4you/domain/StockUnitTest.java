package pt.isep.hotel4you.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the stock unit enum and the conversion of legacy free-text unit values. */
class StockUnitTest {

    @Test
    @Tag("H4Y-196-AC-2")
    void onLabel_returnPortugueseText_whenUnitGiven() {
        assertEquals("unidade", StockUnit.UNIT.label());
        assertEquals("quilograma", StockUnit.KILOGRAM.label());
    }

    @ParameterizedTest
    @Tag("H4Y-196-AC-2")
    @CsvSource(nullValues = "NULL", value = {
        "UNIT, UNIT",
        "KILOGRAM, KILOGRAM",
        "unidade, UNIT",
        "frasco, UNIT",
        "kg, KILOGRAM",
        "KG, KILOGRAM",
        "'  kg  ', KILOGRAM",
        "litro, UNIT",
        "'', UNIT",
        "NULL, UNIT"})
    void onFromStorage_convertLegacyAndCurrentValues_whenTextGiven(String raw, StockUnit expected) {
        assertEquals(expected, StockUnit.fromStorage(raw));
    }
}
