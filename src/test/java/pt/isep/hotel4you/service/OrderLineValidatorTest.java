package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pt.isep.hotel4you.domain.StockUnit;

/** Tests the checks that apply to one Order line, whatever the file format. */
class OrderLineValidatorTest {

    private static StockFileLine validate(String partyId, String itemCode, String itemName,
            String uom, String quantity, String boxCount, String price, String currency,
            String tax) {
        return OrderLineValidator.validate(2,
                new OrderLineValidator.OrderHeader("ProductHero", partyId, null, null),
                new OrderLineValidator.RawProduct(itemCode, itemName),
                new OrderLineValidator.RawQuantity(uom, quantity, boxCount),
                new OrderLineValidator.RawPricing(price, currency, tax, null));
    }

    private static void assertRefused(String message, String partyId, String itemCode,
            String itemName, String uom, String quantity, String boxCount, String price,
            String currency, String tax) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> validate(
                partyId, itemCode, itemName, uom, quantity, boxCount, price, currency, tax));
        assertEquals(message, e.getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onValidate_returnLine_whenUnitLineIsValid() {
        StockFileLine line = validate("11PT920", "PZ-1989", "Toalha", "Unit", "100", null,
                "2.51", "EUR", "23");

        assertEquals("ProductHero", line.supplierName());
        assertEquals("11PT920", line.supplierPartyId());
        assertEquals("PZ-1989", line.supplierItemCode());
        assertEquals("Toalha", line.itemName());
        assertEquals(StockUnit.UNIT, line.unit());
        assertEquals(100, line.quantity());
        assertEquals(0, new BigDecimal("2.51").compareTo(line.unitPrice()));
        assertEquals(0, new BigDecimal("23").compareTo(line.taxPercent()));
    }

    @Test
    @Tag("H4Y-195-AC-11")
    @Tag("H4Y-197-AC-1")
    void onValidate_returnUnitCountAndUnitPrice_whenBoxHasInformationalCount() {
        StockFileLine line = validate("1", "C", "N", "Box", "50", "500", "2.51", "EUR", "23");

        assertEquals(StockUnit.UNIT, line.unit());
        assertEquals(500, line.quantity());
        assertEquals(new BigDecimal("0.2510"), line.unitPrice());
    }

    @Test
    @Tag("H4Y-196-AC-1")
    @Tag("H4Y-197-AC-1")
    void onValidate_returnKilogramLine_whenUomIsKilogram() {
        StockFileLine line = validate("1", "C", "Farinha", "Kilogram", "25", null, "1.20",
                "EUR", "6");

        assertEquals(StockUnit.KILOGRAM, line.unit());
        assertEquals(25, line.quantity());
        assertEquals(new BigDecimal("1.2000"), line.unitPrice());
        assertEquals(0, new BigDecimal("6").compareTo(line.taxPercent()));
    }

    @Test
    @Tag("H4Y-197-AC-2")
    void onValidate_preserveFractionalVat_whenTaxPercentHasUpToFourDecimals() {
        StockFileLine line = validate("1", "C", "Azeite", "Unit", "10", null, "4.5",
                "EUR", "12.345");

        assertEquals(0, new BigDecimal("12.345").compareTo(line.taxPercent()));
    }

    @ParameterizedTest
    @Tag("H4Y-197-AC-2")
    @CsvSource({
        "-1, A taxa de imposto da linha 2 tem de estar entre 0 e 100.",
        "100.01, A taxa de imposto da linha 2 tem de estar entre 0 e 100.",
        "12.34567, A taxa de imposto da linha 2 pode ter no máximo 4 casas decimais."})
    void onValidate_throw_whenTaxPercentIsOutOfRangeOrTooPrecise(String tax, String message) {
        assertRefused(message, "1", "C", "N", "Unit", "10", null, "2.51", "EUR", tax);
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-8")
    @CsvSource(nullValues = "NULL", value = {
        "NULL, C, N, 10, 2.51, 23, PartyIdentifier",
        "1, NULL, N, 10, 2.51, 23, ProductIdentifier",
        "1, C, '  ', 10, 2.51, 23, ProductDescription",
        "1, C, N, NULL, 2.51, 23, Quantity",
        "1, C, N, 10, NULL, 23, PricePerUnit",
        "1, C, N, 10, 2.51, '', TaxPercent"})
    void onValidate_throw_whenMandatoryFieldIsMissing(String partyId, String itemCode,
            String itemName, String quantity, String price, String tax, String field) {
        assertRefused("Campo em falta na linha 2: " + field + ".", partyId, itemCode, itemName,
                "Unit", quantity, null, price, "EUR", tax);
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-9")
    @CsvSource({"0", "-5"})
    void onValidate_throw_whenQuantityIsNotPositive(String quantity) {
        assertRefused("A quantidade da linha 2 tem de ser maior que zero.", "1", "C", "N",
                "Unit", quantity, null, "2.51", "EUR", "23");
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-10")
    @CsvSource(nullValues = "NULL", value = {
        "Unit, dez, NULL, 2.51, 23, A quantidade da linha 2 não é um número válido.",
        "Unit, 1.5, NULL, 2.51, 23, A quantidade da linha 2 não é um número válido.",
        "Unit, 99999999999, NULL, 2.51, 23, A quantidade da linha 2 não é um número válido.",
        "Unit, 10, NULL, abc, 23, O preço da linha 2 não é um número válido.",
        "Unit, 10, NULL, 2.51, vinte, A taxa de imposto da linha 2 não é um número válido.",
        "Box, 10, muitos, 2.51, 23, A contagem em Unit da linha 2 não é um número válido.",
        "Box, 10, 0, 2.51, 23, A contagem em Unit da linha 2 não é um número válido."})
    void onValidate_throw_whenNumberIsMalformed(String uom, String quantity, String boxCount,
            String price, String tax, String message) {
        assertRefused(message, "1", "C", "N", uom, quantity, boxCount, price, "EUR", tax);
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-11")
    @CsvSource(nullValues = "NULL", value = {"NULL", "'  '"})
    void onValidate_throw_whenBoxHasNoInformationalCount(String boxCount) {
        assertRefused("A linha 2 tem unidade Box sem contagem em Unit.", "1", "C", "N", "Box",
                "50", boxCount, "2.51", "EUR", "23");
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-11")
    @Tag("H4Y-196-AC-1")
    @CsvSource(nullValues = "NULL", value = {"Litro", "Gram", "''", "NULL"})
    void onValidate_throw_whenUnitIsNotUnitBoxOrKilogram(String uom) {
        assertRefused("A unidade da linha 2 tem de ser Unit, Box ou Kilogram.", "1", "C", "N",
                uom, "10", null, "2.51", "EUR", "23");
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-12")
    @CsvSource(nullValues = "NULL", value = {"USD", "GBP", "''", "NULL"})
    void onValidate_throw_whenCurrencyIsNotEur(String currency) {
        assertRefused("A moeda da linha 2 tem de ser EUR.", "1", "C", "N", "Unit", "10", null,
                "2.51", currency, "23");
    }
}
