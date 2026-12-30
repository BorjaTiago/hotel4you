package pt.isep.hotel4you.utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

/** Shared Order test data: the sample files and small builders for Order XML and JSON. */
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

    public static String productHeroXml() {
        return loadResource("product-hero.xml");
    }

    public static String cateringJson() {
        return loadResource("catering.json");
    }

    public static String resourcePath(String name) {
        URL url = OrderTestFixtures.class.getResource(RESOURCE_DIR + name);
        if (url == null) {
            throw new IllegalArgumentException("Test resource not found: " + name);
        }
        try {
            return Path.of(url.toURI()).toString();
        } catch (URISyntaxException e) {
            throw new IllegalStateException("Invalid test resource URI: " + name, e);
        }
    }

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

    public static String orderXml(String... lines) {
        return orderXmlFor(XML_PARTY_ID, XML_SUPPLIER_NAME, lines);
    }

    public static String orderXmlFor(String partyId, String supplierName, String... lines) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><Order><Header><OrderNumber>OC56974"
                + "</OrderNumber><SupplierParty><PartyIdentifier>" + partyId
                + "</PartyIdentifier><NameAddress><Name>" + supplierName
                + "</Name></NameAddress></SupplierParty></Header>" + String.join("", lines)
                + "</Order>";
    }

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

    public static String orderJson(String... lines) {
        return "{\"Order\": {\"Header\": {\"OrderNumber\": \"X012X\", \"SupplierParty\": "
                + "{\"PartyIdentifier\": \"" + JSON_PARTY_ID + "\", \"NameAddress\": "
                + "{\"Name\": \"" + JSON_SUPPLIER_NAME + "\"}}}, \"Line\": ["
                + String.join(", ", lines) + "]}}";
    }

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
        String code = "\"ProductIdentifier\": [{\"Agency\": \"Supplier\", \"Code\": \""
                + itemCode + "\"}], ";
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
