package pt.isep.hotel4you.service;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.Strictness;
import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonToken;
import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import pt.isep.hotel4you.domain.StockFileFormat;

/**
 * Reads a supplier JSON file (statement update 2026-11-06). The fields have the same names and
 * rules as the elements of the XML file until Q-59 is answered. Gson reads the file in strict
 * mode (see {@code docs/libraries.md}).
 *
 * <pre>{@code
 * {
 *   "supplier": "Têxteis do Norte",
 *   "items": [
 *     {"name": "Toalha", "unit": "unidade", "quantity": 40}
 *   ]
 * }
 * }</pre>
 *
 * <p>Other fields are ignored. Like the text of an XML element, a quantity may also be a text
 * with a whole number, for example "40".
 */
public class JsonStockFileReader implements StockFileReader {

    private static final String INVALID = "O ficheiro JSON não é válido.";
    private static final String NOT_FORMAT = "O ficheiro JSON não segue o formato: ";
    private static final TypeAdapter<JsonElement> ELEMENTS = new Gson().getAdapter(JsonElement.class);

    @Override
    public StockFileFormat format() {
        return StockFileFormat.JSON;
    }

    @Override
    public List<StockFileLine> read(String content) {
        JsonElement root = parse(content);
        if (!root.isJsonObject()) {
            throw notFormat("o ficheiro tem de ser um objeto.");
        }
        JsonObject delivery = root.getAsJsonObject();
        String supplier = text(delivery.get("supplier"), "\"supplier\"");
        JsonElement items = delivery.get("items");
        if (items == null || items.isJsonNull()) {
            throw notFormat("falta \"items\".");
        }
        if (!items.isJsonArray()) {
            throw notFormat("\"items\" tem de ser uma lista.");
        }
        JsonArray list = items.getAsJsonArray();
        if (list.isEmpty()) {
            throw new IllegalArgumentException("O ficheiro não tem itens.");
        }
        List<StockFileLine> lines = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            lines.add(toLine(supplier, list.get(i), i + 1));
        }
        return lines;
    }

    private static StockFileLine toLine(String supplier, JsonElement element, int number) {
        if (!element.isJsonObject()) {
            throw notFormat("o item " + number + " tem de ser um objeto.");
        }
        JsonObject item = element.getAsJsonObject();
        String name = itemText(item, "name", number);
        String unit = itemText(item, "unit", number);
        String quantity = itemText(item, "quantity", number);
        try {
            return new StockFileLine(supplier, name, unit, Integer.parseInt(quantity));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "A quantidade do item " + number + " tem de ser um número inteiro.", e);
        }
    }

    /** Reads the whole text as one JSON value. Text after the value makes the file invalid. */
    private static JsonElement parse(String content) {
        if (content == null) {
            throw new IllegalArgumentException(INVALID);
        }
        try (JsonReader reader = new JsonReader(new StringReader(content))) {
            reader.setStrictness(Strictness.STRICT);
            JsonElement root = ELEMENTS.read(reader);
            if (reader.peek() != JsonToken.END_DOCUMENT) {
                throw new IllegalArgumentException(INVALID);
            }
            return root;
        } catch (IOException | JsonParseException | IllegalStateException e) {
            throw new IllegalArgumentException(INVALID, e);
        }
    }

    /** Gives the trimmed text of a field; a missing or null field throws. */
    private static String text(JsonElement value, String field) {
        if (value == null || value.isJsonNull()) {
            throw notFormat("falta " + field + ".");
        }
        if (!value.isJsonPrimitive()) {
            throw notFormat(field + " tem de ser texto.");
        }
        return value.getAsString().trim();
    }

    private static String itemText(JsonObject item, String field, int number) {
        JsonElement value = item.get(field);
        if (value == null || value.isJsonNull()) {
            throw notFormat("o item " + number + " não tem \"" + field + "\".");
        }
        if (!value.isJsonPrimitive()) {
            throw notFormat("\"" + field + "\" do item " + number + " tem de ser texto.");
        }
        return value.getAsString().trim();
    }

    private static IllegalArgumentException notFormat(String detail) {
        return new IllegalArgumentException(NOT_FORMAT + detail);
    }
}
