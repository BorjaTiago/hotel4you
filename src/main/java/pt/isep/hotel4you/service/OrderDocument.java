package pt.isep.hotel4you.service;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import com.fasterxml.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.IntStream;

/**
 * The Order of a supplier file, as one model for both the XML and the JSON format. Jackson
 * fills it from either format; the nested records are the schema, and a name here is the
 * name of the element in XML and of the field in JSON. The text of an XML element is read as
 * the name {@code Value}. Examples are in {@code docs/stock-file-format.md}.
 *
 * @param header the header with the supplier, order number and order date
 * @param lines the lines of the order; a single line is read as a list of one
 */
record OrderDocument(
        @JsonProperty("Header") Header header,
        @JsonProperty("Line")
        @JacksonXmlElementWrapper(useWrapping = false)
        @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
        List<Line> lines) {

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
        Optional<Header> optHeader = Optional.ofNullable(header);
        Optional<SupplierParty> party = optHeader.map(Header::supplierParty);
        OrderLineValidator.OrderHeader orderHeader = new OrderLineValidator.OrderHeader(
                party.map(SupplierParty::nameAddress).map(NameAddress::name).orElse(null),
                party.map(SupplierParty::partyIdentifier).orElse(null),
                optHeader.map(Header::orderNumber).orElse(null),
                optHeader.map(Header::orderDate).map(OrderDocument::parseOrderDate).orElse(null));
        return IntStream.rangeClosed(1, lines.size())
                .mapToObj(number -> validate(orderHeader, lines.get(number - 1), number))
                .toList();
    }

    private static StockFileLine validate(OrderLineValidator.OrderHeader orderHeader, Line line,
            int number) {
        Optional<Line> optLine = Optional.ofNullable(line);
        Optional<Product> product = optLine.map(Line::product);
        Optional<MeasureValue> quantity = optLine.map(Line::quantity).map(Quantity::value);
        Optional<CurrencyValue> price = optLine.map(Line::pricePerUnit)
                .map(PricePerUnit::currencyValue);
        Optional<TaxAdjustment> tax = optLine.map(OrderDocument::taxAdjustment);
        return OrderLineValidator.validate(number, orderHeader,
                new OrderLineValidator.RawProduct(
                        product.map(Product::effectiveCode).orElse(null),
                        product.map(Product::description).orElse(null)),
                new OrderLineValidator.RawQuantity(
                        quantity.map(MeasureValue::uom).orElse(null),
                        quantity.map(MeasureValue::value).orElse(null),
                        optLine.map(OrderDocument::unitCount).orElse(null)),
                new OrderLineValidator.RawPricing(
                        price.map(CurrencyValue::value).orElse(null),
                        price.map(CurrencyValue::currencyType).orElse(null),
                        tax.map(TaxAdjustment::taxPercent).orElse(null),
                        tax.map(TaxAdjustment::taxLocation).orElse(null)));
    }

    private static LocalDate parseOrderDate(JsonNode node) {
        if (node == null || node.isNull() || node.isMissingNode()) {
            return null;
        }
        if (node.isTextual()) {
            return parseIsoDate(node.asText());
        }
        JsonNode target = node.has("Date") ? node.get("Date") : node;
        if (target.isTextual()) {
            return parseIsoDate(target.asText());
        }
        if (target.has("Value") && target.get("Value").isTextual()) {
            return parseIsoDate(target.get("Value").asText());
        }
        if (target.has("Year") && target.has("Month") && target.has("Day")) {
            try {
                int year = Integer.parseInt(target.get("Year").asText().trim());
                int month = Integer.parseInt(target.get("Month").asText().trim());
                int day = Integer.parseInt(target.get("Day").asText().trim());
                return LocalDate.of(year, month, day);
            } catch (NumberFormatException | DateTimeException e) {
                throw new IllegalArgumentException("A data da encomenda não é válida.", e);
            }
        }
        return null;
    }

    private static LocalDate parseIsoDate(String text) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(trimmed);
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("A data da encomenda não é válida.", e);
        }
    }

    private static String unitCount(Line line) {
        return nullToEmpty(line.informationalQuantities()).stream()
                .filter(Objects::nonNull)
                .map(Quantity::value)
                .filter(value -> value != null && "Unit".equals(value.uom()))
                .map(MeasureValue::value)
                .findFirst()
                .orElse(null);
    }

    private static TaxAdjustment taxAdjustment(Line line) {
        return nullToEmpty(line.monetaryAdjustments()).stream()
                .filter(adjustment -> adjustment != null && "Tax".equals(adjustment.adjustmentType()))
                .findFirst()
                .map(MonetaryAdjustment::taxAdjustment)
                .orElse(null);
    }

    private static <T> List<T> nullToEmpty(List<T> list) {
        return Objects.requireNonNullElse(list, List.of());
    }

    record Header(
            @JsonProperty("OrderNumber") String orderNumber,
            @JsonProperty("OrderDate") JsonNode orderDate,
            @JsonProperty("SupplierParty") SupplierParty supplierParty) {
    }

    record SupplierParty(
            @JsonProperty("PartyIdentifier") String partyIdentifier,
            @JsonProperty("NameAddress") NameAddress nameAddress) {
    }

    record NameAddress(@JsonProperty("Name") String name) {
    }

    record Line(
            @JsonProperty("Product") Product product,
            @JsonProperty("Quantity") Quantity quantity,
            @JsonProperty("InformationalQuantity")
            @JacksonXmlElementWrapper(useWrapping = false)
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<Quantity> informationalQuantities,
            @JsonProperty("PricePerUnit") PricePerUnit pricePerUnit,
            @JsonProperty("MonetaryAdjustment")
            @JacksonXmlElementWrapper(useWrapping = false)
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<MonetaryAdjustment> monetaryAdjustments) {
    }

    record Product(
            @JsonProperty("ProductIdentifier")
            @JacksonXmlElementWrapper(useWrapping = false)
            @JsonFormat(with = JsonFormat.Feature.ACCEPT_SINGLE_VALUE_AS_ARRAY)
            List<ProductIdentifier> identifiers,
            @JsonProperty("ProductDescription") String description) {

        String effectiveCode() {
            return nullToEmpty(identifiers).stream()
                    .findFirst()
                    .map(ProductIdentifier::effectiveCode)
                    .orElse(null);
        }
    }

    record ProductIdentifier(
            @JsonProperty("Value") String text,
            @JsonProperty("Code") String code) {

        String effectiveCode() {
            return code != null ? code : text;
        }
    }

    record Quantity(@JsonProperty("Value") MeasureValue value) {
    }

    record MeasureValue(
            @JacksonXmlProperty(isAttribute = true, localName = "UOM") @JsonProperty("UOM")
            String uom,
            @JsonProperty("Value") String value) {
    }

    record PricePerUnit(@JsonProperty("CurrencyValue") CurrencyValue currencyValue) {
    }

    record CurrencyValue(
            @JacksonXmlProperty(isAttribute = true, localName = "CurrencyType")
            @JsonProperty("CurrencyType") String currencyType,
            @JsonProperty("Value") String value) {
    }

    record MonetaryAdjustment(
            @JacksonXmlProperty(isAttribute = true, localName = "AdjustmentType")
            @JsonProperty("AdjustmentType") String adjustmentType,
            @JsonProperty("TaxAdjustment") TaxAdjustment taxAdjustment) {
    }

    record TaxAdjustment(
            @JsonProperty("TaxPercent") String taxPercent,
            @JsonProperty("TaxLocation") String taxLocation) {
    }
}
