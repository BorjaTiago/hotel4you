package pt.isep.hotel4you.utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * Shared Order test data: sample files from {@code src/test/resources/stock-orders} and small
 * builders for Order XML and JSON, so no test repeats the raw file boilerplate.
 *
 * <p>The XML and JSON builders share the same argument order. In the JSON builders the
 * quantity, information, price and tax arguments are raw JSON values (for example
 * {@code "\"dez\""} for a text quantity). A {@code null} information, price, currency or tax
 * leaves that part out of the line.
 */
public final class OrderTestFixtures {

    public static final String XML_PARTY_ID = "11PT920";
    public static final String XML_SUPPLIER_NAME = "ProductHero";
    public static final String XML_ITEM_CODE = "PZ-1989";
    public static final String XML_ITEM_NAME = "Toalha de banho";

    public static final String JSON_PARTY_ID = "964070328";
    public static final String JSON_SUPPLIER_NAME = "L'industrie Alimentaire";
    public static final String JSON_ITEM_CODE = "63279196";
    public static final String JSON_ITEM_NAME = "Croissant Brioche délifrance";

    private static final String RESOURCE_DIR = "/stock-orders/";

    private OrderTestFixtures() {
    }

    // ---- sample files ----

    /** The ProductHero Order: one line of 50 Box, 500 Unit. */
    public static String productHeroXml() {
        return loadResource("product-hero.xml");
    }

    /** The Catering Order: three lines. */
    public static String cateringJson() {
        return loadResource("catering.json");
    }

    /** The old {@code delivery} XML format, which the reader refuses. */
    public static String legacyDeliveryXml() {
        return loadResource("legacy-delivery.xml");
    }

    /** The old {@code delivery} JSON format, which the reader refuses. */
    public static String legacyDeliveryJson() {
        return loadResource("legacy-delivery.json");
    }

    /** Reads a UTF-8 file of {@code src/test/resources/stock-orders} by its file name. */
    public static String loadResource(String name) {
        try (InputStream in = OrderTestFixtures.class.getResourceAsStream(RESOURCE_DIR + name)) {
            if (in == null) {
                throw new IllegalArgumentException("Test resource not found: " + name);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    // ---- XML ----

    /** An Order with the ProductHero supplier and the given lines. */
    public static String orderXml(String... lines) {
        return orderXmlFor(XML_PARTY_ID, XML_SUPPLIER_NAME, lines);
    }

    /** An Order with the given supplier and lines. */
    public static String orderXmlFor(String supplierPartyId, String supplierName,
            String... lines) {
        return orderXmlWithHeader(xmlHeader(supplierPartyId, supplierName), lines);
    }

    /** An Order with a header written by the caller, to build files with missing fields. */
    public static String orderXmlWithHeader(String header, String... lines) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Order>" + header
                + String.join("", lines) + "</Order>";
    }

    public static String xmlHeader(String supplierPartyId, String supplierName) {
        String party = supplierPartyId == null ? ""
                : "<PartyIdentifier>" + supplierPartyId + "</PartyIdentifier>";
        return "<Header><OrderNumber>OC56974</OrderNumber><SupplierParty>" + party
                + "<NameAddress><Name>" + supplierName + "</Name></NameAddress>"
                + "</SupplierParty></Header>";
    }

    /** A valid line: 10 Unit at 2.51 EUR and 23 percent tax. */
    public static String xmlLine(int number) {
        return xmlLine(number, "Unit", "10", null, "2.51", "EUR", "23");
    }

    public static String xmlLine(int number, String uom, String qty, String info, String price,
            String currency, String tax) {
        return xmlLine(number, XML_ITEM_CODE, XML_ITEM_NAME, uom, qty, info, price, currency, tax);
    }

    public static String xmlLine(int number, String itemCode, String itemName, String uom,
            String qty, String info, String price, String currency, String tax) {
        String code = itemCode == null ? "" : "<ProductIdentifier Agency=\"Supplier\">"
                + itemCode + "</ProductIdentifier>";
        String informational = info == null ? ""
                : "<InformationalQuantity QuantityType=\"Count\"><Value UOM=\"Unit\">" + info
                        + "</Value></InformationalQuantity>";
        String priceXml = price == null ? "" : "<PricePerUnit><CurrencyValue CurrencyType=\""
                + currency + "\">" + price + "</CurrencyValue><Value UOM=\"" + uom
                + "\">1</Value></PricePerUnit>";
        String taxXml = tax == null ? "" : "<MonetaryAdjustment AdjustmentType=\"Tax\">"
                + "<TaxAdjustment TaxType=\"VAT\"><TaxPercent>" + tax + "</TaxPercent>"
                + "</TaxAdjustment></MonetaryAdjustment>";
        return "<Line><LineNumber>" + number + "</LineNumber><Product>" + code
                + "<ProductDescription>" + itemName + "</ProductDescription></Product>"
                + "<Quantity QuantityType=\"Count\"><Value UOM=\"" + uom + "\">" + qty
                + "</Value></Quantity>" + informational + priceXml + taxXml + "</Line>";
    }

    // ---- JSON ----

    /** An Order with the Catering supplier and the given lines. */
    public static String orderJson(String... lines) {
        return orderJsonFor(JSON_PARTY_ID, JSON_SUPPLIER_NAME, lines);
    }

    /** An Order with the given supplier and lines. */
    public static String orderJsonFor(String supplierPartyId, String supplierName,
            String... lines) {
        return orderJsonWithHeader(jsonHeader(supplierPartyId, supplierName), lines);
    }

    /** An Order with a header written by the caller, to build files with missing fields. */
    public static String orderJsonWithHeader(String header, String... lines) {
        return "{\"Order\": {" + header + ", \"Line\": [" + String.join(", ", lines) + "]}}";
    }

    /** The header member of an Order, such as {@code "Header": {...}}. */
    public static String jsonHeader(String supplierPartyId, String supplierName) {
        String party = supplierPartyId == null ? ""
                : "\"PartyIdentifier\": \"" + supplierPartyId + "\", ";
        return "\"Header\": {\"OrderNumber\": \"X012X\", \"OrderDate\": \"2026-11-06\", "
                + "\"SupplierParty\": {" + party + "\"NameAddress\": {\"Name\": \""
                + supplierName + "\"}}}";
    }

    /** A valid line: 10000 Unit at 0.25 EUR and 20 percent tax. */
    public static String jsonLine(int number) {
        return jsonLine(number, "Unit", "10000", null, "0.25", "EUR", "20");
    }

    public static String jsonLine(int number, String uom, String qty, String info, String price,
            String currency, String tax) {
        return jsonLine(number, JSON_ITEM_CODE, JSON_ITEM_NAME, uom, qty, info, price, currency,
                tax);
    }

    public static String jsonLine(int number, String itemCode, String itemName, String uom,
            String qty, String info, String price, String currency, String tax) {
        String code = itemCode == null ? "" : "\"ProductIdentifier\": [{\"Agency\": "
                + "\"Supplier\", \"Code\": \"" + itemCode + "\"}], ";
        String informational = info == null ? "" : ", \"InformationalQuantity\": [{\"Value\": "
                + "{\"UOM\": \"Unit\", \"Value\": " + info + "}}]";
        String priceJson = price == null ? "" : ", \"PricePerUnit\": {\"CurrencyValue\": "
                + "{\"CurrencyType\": \"" + currency + "\", \"Value\": " + price + "}, "
                + "\"Value\": {\"UOM\": \"" + uom + "\", \"Value\": 1}}";
        String taxJson = tax == null ? "" : ", \"MonetaryAdjustment\": {\"AdjustmentType\": "
                + "\"Tax\", \"TaxAdjustment\": {\"TaxType\": \"VAT\", \"TaxPercent\": " + tax + "}}";
        return "{\"LineNumber\": " + number + ", \"Product\": {" + code
                + "\"ProductDescription\": \"" + itemName + "\"}, "
                + "\"Quantity\": {\"Value\": {\"UOM\": \"" + uom + "\", \"Value\": " + qty + "}}"
                + informational + priceJson + taxJson + "}";
    }
}
