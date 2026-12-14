package pt.isep.hotel4you.service;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

/**
 * The Order of a supplier file, as one model for both the XML and the JSON format. Jackson
 * fills it from either format, so the readers have no code that walks the file. The nested
 * records are the schema: a name here is the name of the element in XML and of the field in
 * JSON. The text of an XML element is read as the name {@code Value}. Elements and fields
 * that are not listed here are ignored.
 *
 * @param header the header with the supplier
 * @param lines the lines of the order; a single line is read as a list of one
 */
@JsonIgnoreProperties(ignoreUnknown = true)
record OrderDocument(
        @JsonProperty("Header") Header header,
        @JsonProperty("Line")
        @JacksonXmlElementWrapper(useWrapping = false)
        @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
        List<Line> lines) {

    private static final String UNIT = "Unit";
    private static final String TAX = "Tax";

    /**
     * Checks every line of the order and turns it into a {@link StockFileLine}.
     *
     * @return the checked lines, in the order of the file
     * @throws IllegalArgumentException if the order has no line or a line is not valid
     */
    List<StockFileLine> toStockFileLines() {
        if (lines == null || lines.isEmpty()) {
            throw new IllegalArgumentException("O ficheiro não tem itens.");
        }
        SupplierParty party = header == null ? null : header.supplierParty();
        List<StockFileLine> result = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            result.add(OrderLineValidator.validate(toFields(party, lines.get(i), i + 1)));
        }
        return result;
    }

    private static OrderLineFields toFields(SupplierParty party, Line line, int number) {
        Line safeLine = line == null ? new Line(null, null, null, null, null) : line;
        MeasureValue quantity = safeLine.quantity() == null ? null : safeLine.quantity().value();
        CurrencyValue price = safeLine.pricePerUnit() == null
                ? null : safeLine.pricePerUnit().currencyValue();
        Product product = safeLine.product();
        return new OrderLineFields(number,
                from(party, p -> p.nameAddress() == null ? null : p.nameAddress().name()),
                from(party, SupplierParty::partyIdentifier),
                from(product, Product::effectiveCode),
                from(product, Product::description),
                from(quantity, MeasureValue::uom),
                from(quantity, MeasureValue::value),
                unitCount(safeLine),
                from(price, CurrencyValue::value),
                from(price, CurrencyValue::currencyType),
                taxPercent(safeLine));
    }

    private static String unitCount(Line line) {
        for (InformationalQuantity informational : nullToEmpty(line.informationalQuantities())) {
            MeasureValue value = informational == null ? null : informational.value();
            if (value != null && UNIT.equals(value.uom())) {
                return value.value();
            }
        }
        return null;
    }

    private static String taxPercent(Line line) {
        for (MonetaryAdjustment adjustment : nullToEmpty(line.monetaryAdjustments())) {
            if (adjustment != null && TAX.equals(adjustment.adjustmentType())) {
                return from(adjustment.taxAdjustment(), TaxAdjustment::taxPercent);
            }
        }
        return null;
    }

    private static <T> String from(T source, Function<T, String> getter) {
        return source == null ? null : getter.apply(source);
    }

    private static <T> List<T> nullToEmpty(List<T> list) {
        return Objects.requireNonNullElse(list, List.of());
    }

    /**
     * The header of the order.
     *
     * @param supplierParty the supplier
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Header(@JsonProperty("SupplierParty") SupplierParty supplierParty) {
    }

    /**
     * The supplier of the order.
     *
     * @param partyIdentifier the party identifier of the supplier
     * @param nameAddress the name of the supplier
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record SupplierParty(
            @JsonProperty("PartyIdentifier") String partyIdentifier,
            @JsonProperty("NameAddress") NameAddress nameAddress) {
    }

    /**
     * The name of a party.
     *
     * @param name the name
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record NameAddress(@JsonProperty("Name") String name) {
    }

    /**
     * One line of the order.
     *
     * @param product the product
     * @param quantity the ordered quantity
     * @param informationalQuantities the other quantities, for example the count in Unit of a Box
     * @param pricePerUnit the price of one unit
     * @param monetaryAdjustments the adjustments of the price, for example the tax
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Line(
            @JsonProperty("Product") Product product,
            @JsonProperty("Quantity") Quantity quantity,
            @JsonProperty("InformationalQuantity")
            @JacksonXmlElementWrapper(useWrapping = false)
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<InformationalQuantity> informationalQuantities,
            @JsonProperty("PricePerUnit") PricePerUnit pricePerUnit,
            @JsonProperty("MonetaryAdjustment")
            @JacksonXmlElementWrapper(useWrapping = false)
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<MonetaryAdjustment> monetaryAdjustments) {
    }

    /**
     * The product of a line.
     *
     * @param identifiers the identifiers of the supplier; the first one is used
     * @param description the description of the product
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Product(
            @JsonProperty("ProductIdentifier")
            @JacksonXmlElementWrapper(useWrapping = false)
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<ProductIdentifier> identifiers,
            @JsonProperty("ProductDescription") String description) {

        String effectiveCode() {
            if (identifiers == null || identifiers.isEmpty() || identifiers.get(0) == null) {
                return null;
            }
            return identifiers.get(0).effectiveCode();
        }
    }

    /**
     * The identifier of a product. In XML it is the text of the element; in JSON it is the
     * field {@code Code}.
     *
     * @param text the text of the XML element
     * @param code the {@code Code} field of the JSON object
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record ProductIdentifier(
            @JsonProperty("Value") String text,
            @JsonProperty("Code") String code) {

        String effectiveCode() {
            return code != null ? code : text;
        }
    }

    /**
     * The quantity of a line.
     *
     * @param value the measured value
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Quantity(@JsonProperty("Value") MeasureValue value) {
    }

    /**
     * A quantity that gives more information, for example the count in Unit.
     *
     * @param value the measured value
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record InformationalQuantity(@JsonProperty("Value") MeasureValue value) {
    }

    /**
     * A number with its unit of measure. In XML the number is the text of the element.
     *
     * @param uom the unit of measure
     * @param value the number, as text
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record MeasureValue(
            @JacksonXmlProperty(isAttribute = true, localName = "UOM") @JsonProperty("UOM")
            String uom,
            @JsonProperty("Value") String value) {
    }

    /**
     * The price of one unit.
     *
     * @param currencyValue the price with its currency
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record PricePerUnit(@JsonProperty("CurrencyValue") CurrencyValue currencyValue) {
    }

    /**
     * A number with its currency. In XML the number is the text of the element.
     *
     * @param currencyType the currency
     * @param value the number, as text
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record CurrencyValue(
            @JacksonXmlProperty(isAttribute = true, localName = "CurrencyType")
            @JsonProperty("CurrencyType") String currencyType,
            @JsonProperty("Value") String value) {
    }

    /**
     * An adjustment of the price of a line.
     *
     * @param adjustmentType the kind of adjustment, for example {@code Tax}
     * @param taxAdjustment the tax, when the kind is {@code Tax}
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record MonetaryAdjustment(
            @JacksonXmlProperty(isAttribute = true, localName = "AdjustmentType")
            @JsonProperty("AdjustmentType") String adjustmentType,
            @JsonProperty("TaxAdjustment") TaxAdjustment taxAdjustment) {
    }

    /**
     * A tax of a line.
     *
     * @param taxPercent the tax percentage, as text
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record TaxAdjustment(@JsonProperty("TaxPercent") String taxPercent) {
    }
}
