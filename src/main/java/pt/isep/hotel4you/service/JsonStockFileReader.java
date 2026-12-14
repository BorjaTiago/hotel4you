package pt.isep.hotel4you.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.util.List;
import pt.isep.hotel4you.domain.StockFileFormat;

/**
 * Reads a supplier JSON file in the Order format. Jackson fills an {@link OrderDocument}, the
 * same model that the XML reader uses, so the fields have the same names and rules as the
 * elements of the XML file. Text after the JSON value makes the file invalid (see
 * {@code docs/libraries.md}).
 *
 * <pre>{@code
 * {"Order": {
 *   "Header": {"SupplierParty": {"PartyIdentifier": "964070328",
 *     "NameAddress": {"Name": "ProductHero"}}},
 *   "Line": [{
 *     "Product": {"ProductIdentifier": [{"Code": "63279196"}],
 *       "ProductDescription": "Croissant"},
 *     "Quantity": {"Value": {"UOM": "Unit", "Value": 10000}},
 *     "PricePerUnit": {"CurrencyValue": {"CurrencyType": "EUR", "Value": 0.25}},
 *     "MonetaryAdjustment": {"AdjustmentType": "Tax", "TaxAdjustment": {"TaxPercent": 20}}
 *   }]
 * }}
 * }</pre>
 *
 * <p>Other fields are ignored. A number may also be a text, for example "40".
 */
public class JsonStockFileReader implements StockFileReader {

    private static final String INVALID = "O ficheiro JSON não é válido.";
    private static final String UNSUPPORTED = "Formato do ficheiro não suportado. "
            + "Use o formato Order (Header, SupplierParty, Line).";
    private static final String ROOT = "Order";

    private static final ObjectMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .enable(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    @Override
    public StockFileFormat format() {
        return StockFileFormat.JSON;
    }

    @Override
    public List<StockFileLine> read(String content) {
        JsonNode order = order(parse(content));
        try {
            return MAPPER.treeToValue(order, OrderDocument.class).toStockFileLines();
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(INVALID, e);
        }
    }

    private static JsonNode order(JsonNode root) {
        JsonNode order = root.get(ROOT);
        if (order == null || !order.isObject()) {
            throw new IllegalArgumentException(UNSUPPORTED);
        }
        return order;
    }

    private static JsonNode parse(String content) {
        if (content == null) {
            throw new IllegalArgumentException(INVALID);
        }
        try {
            JsonNode root = MAPPER.readTree(content);
            if (root == null || root.isMissingNode()) {
                throw new IllegalArgumentException(INVALID);
            }
            return root;
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException(INVALID, e);
        }
    }
}
