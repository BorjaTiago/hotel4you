package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the checks that apply to one Order line, whatever the file format. */
class OrderLineValidatorTest {

    private static OrderLineFields unitLine() {
        return new OrderLineFields(1, "ProductHero", "11PT920", "PZ-1989", "Toalha", "Unit",
                "100", null, "2.51", "EUR", "23");
    }

    private static IllegalArgumentException refuse(OrderLineFields fields) {
        return assertThrows(IllegalArgumentException.class, () -> OrderLineValidator.validate(fields));
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onValidate_returnLine_whenUnitLineIsValid() {
        StockFileLine line = OrderLineValidator.validate(unitLine());

        assertEquals("ProductHero", line.supplierName());
        assertEquals("11PT920", line.supplierPartyId());
        assertEquals("PZ-1989", line.supplierItemCode());
        assertEquals("Toalha", line.itemName());
        assertEquals("Unit", line.unit());
        assertEquals(100, line.quantity());
        assertEquals(0, new BigDecimal("2.51").compareTo(line.unitPrice()));
        assertEquals(0, new BigDecimal("23").compareTo(line.taxPercent()));
    }

    @Test
    @Tag("H4Y-195-AC-11")
    void onValidate_returnUnitCount_whenBoxHasInformationalCount() {
        OrderLineFields fields = new OrderLineFields(1, "ProductHero", "11PT920", "PZ-1989",
                "Toalha", "Box", "50", "500", "2.51", "EUR", "23");

        StockFileLine line = OrderLineValidator.validate(fields);

        assertEquals("Unit", line.unit());
        assertEquals(500, line.quantity());
    }

    @Test
    @Tag("H4Y-195-AC-11")
    void onValidate_throw_whenBoxHasNoInformationalCount() {
        OrderLineFields fields = new OrderLineFields(3, "ProductHero", "11PT920", "PZ-1989",
                "Toalha", "Box", "50", null, "2.51", "EUR", "23");

        assertEquals("A linha 3 tem unidade Box sem contagem em Unit.", refuse(fields).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-8")
    @ValueSource(strings = {"PartyIdentifier", "ProductIdentifier", "ProductDescription",
        "Quantity", "PricePerUnit", "TaxPercent"})
    void onValidate_throw_whenMandatoryFieldIsMissing(String field) {
        OrderLineFields f = unitLine();
        OrderLineFields fields = new OrderLineFields(2, f.supplierName(),
                "PartyIdentifier".equals(field) ? null : f.supplierPartyId(),
                "ProductIdentifier".equals(field) ? null : f.supplierItemCode(),
                "ProductDescription".equals(field) ? "  " : f.itemName(), f.uom(),
                "Quantity".equals(field) ? null : f.quantityText(), null,
                "PricePerUnit".equals(field) ? null : f.pricePerUnitText(), f.currencyType(),
                "TaxPercent".equals(field) ? "" : f.taxPercentText());

        assertEquals("Campo em falta na linha 2: " + field + ".", refuse(fields).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-9")
    @ValueSource(strings = {"0", "-5"})
    void onValidate_throw_whenQuantityIsNotPositive(String quantity) {
        OrderLineFields f = unitLine();
        OrderLineFields fields = new OrderLineFields(4, f.supplierName(), f.supplierPartyId(),
                f.supplierItemCode(), f.itemName(), "Unit", quantity, null, f.pricePerUnitText(),
                "EUR", f.taxPercentText());

        assertEquals("A quantidade da linha 4 tem de ser maior que zero.",
                refuse(fields).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-10")
    @ValueSource(strings = {"dez", "1.5", "99999999999"})
    void onValidate_throw_whenQuantityIsMalformed(String quantity) {
        OrderLineFields f = unitLine();
        OrderLineFields fields = new OrderLineFields(2, f.supplierName(), f.supplierPartyId(),
                f.supplierItemCode(), f.itemName(), "Unit", quantity, null, f.pricePerUnitText(),
                "EUR", f.taxPercentText());

        assertEquals("A quantidade da linha 2 não é um número válido.", refuse(fields).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-10")
    void onValidate_throw_whenPricePerUnitIsMalformed() {
        OrderLineFields f = unitLine();
        OrderLineFields fields = new OrderLineFields(2, f.supplierName(), f.supplierPartyId(),
                f.supplierItemCode(), f.itemName(), "Unit", "10", null, "abc", "EUR",
                f.taxPercentText());

        assertEquals("O preço da linha 2 não é um número válido.", refuse(fields).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-10")
    void onValidate_throw_whenTaxPercentIsMalformed() {
        OrderLineFields f = unitLine();
        OrderLineFields fields = new OrderLineFields(2, f.supplierName(), f.supplierPartyId(),
                f.supplierItemCode(), f.itemName(), "Unit", "10", null, f.pricePerUnitText(),
                "EUR", "vinte");

        assertEquals("A taxa de imposto da linha 2 não é um número válido.",
                refuse(fields).getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-10")
    void onValidate_throw_whenInformationalCountIsMalformed() {
        OrderLineFields f = unitLine();
        OrderLineFields fields = new OrderLineFields(2, f.supplierName(), f.supplierPartyId(),
                f.supplierItemCode(), f.itemName(), "Box", "10", "muitos", f.pricePerUnitText(),
                "EUR", f.taxPercentText());

        assertEquals("A contagem em Unit da linha 2 não é um número válido.",
                refuse(fields).getMessage());
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-12")
    @ValueSource(strings = {"USD", "GBP", ""})
    void onValidate_throw_whenCurrencyIsNotEur(String currency) {
        OrderLineFields f = unitLine();
        OrderLineFields fields = new OrderLineFields(5, f.supplierName(), f.supplierPartyId(),
                f.supplierItemCode(), f.itemName(), "Unit", "10", null, f.pricePerUnitText(),
                currency, f.taxPercentText());

        assertEquals("A moeda da linha 5 tem de ser EUR.", refuse(fields).getMessage());
    }
}
