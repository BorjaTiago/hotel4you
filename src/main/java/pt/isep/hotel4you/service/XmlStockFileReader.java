package pt.isep.hotel4you.service;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.dataformat.xml.XmlFactory;
import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import pt.isep.hotel4you.domain.StockFileFormat;

/**
 * Reads a supplier XML file in the Order format. Jackson fills an {@link OrderDocument}, the
 * same model that the JSON reader uses. A file with a DOCTYPE is refused, so the file cannot
 * load other files.
 *
 * <p>Other elements are ignored. The format is described in {@code docs/stock-file-format.md};
 * examples are in {@code src/test/resources/stock-orders/}.
 */
public class XmlStockFileReader implements StockFileReader {

    private static final String INVALID = "O ficheiro XML não é válido.";
    private static final String UNSUPPORTED = "Formato do ficheiro não suportado. "
            + "Use o formato Order (Header, SupplierParty, Line).";
    private static final String ROOT = "Order";

    private static final String TEXT_NAME = "Value";
    private static final XMLInputFactory INPUT_FACTORY = secureInputFactory();
    private static final XmlMapper MAPPER = XmlMapper.builder(new XmlFactory(INPUT_FACTORY, null))
            .nameForTextElement(TEXT_NAME)
            .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .build();

    @Override
    public StockFileFormat format() {
        return StockFileFormat.XML;
    }

    @Override
    public List<StockFileLine> read(String content) {
        if (content == null) {
            throw new IllegalArgumentException(INVALID);
        }
        try {
            XMLStreamReader reader = INPUT_FACTORY.createXMLStreamReader(new StringReader(content));
            try {
                requireOrderRoot(reader);
                OrderDocument document = MAPPER.readValue(reader, OrderDocument.class);
                requireEndOfDocument(reader);
                return document.toStockFileLines();
            } finally {
                reader.close();
            }
        } catch (IOException | XMLStreamException e) {
            throw new IllegalArgumentException(INVALID, e);
        }
    }

    private static void requireEndOfDocument(XMLStreamReader reader) throws XMLStreamException {
        while (reader.hasNext()) {
            int event = reader.next();
            if (event != XMLStreamConstants.END_DOCUMENT
                    && event != XMLStreamConstants.COMMENT
                    && event != XMLStreamConstants.PROCESSING_INSTRUCTION
                    && event != XMLStreamConstants.SPACE
                    && (event != XMLStreamConstants.CHARACTERS || !reader.isWhiteSpace())) {
                throw new XMLStreamException("Unexpected content after root element");
            }
        }
    }

    private static void requireOrderRoot(XMLStreamReader reader) throws XMLStreamException {
        while (reader.getEventType() != XMLStreamConstants.START_ELEMENT) {
            if (reader.getEventType() == XMLStreamConstants.DTD || !reader.hasNext()) {
                throw new XMLStreamException("DOCTYPE or missing root element");
            }
            reader.next();
        }
        if (!ROOT.equals(reader.getLocalName())) {
            throw new IllegalArgumentException(UNSUPPORTED);
        }
    }

    private static XMLInputFactory secureInputFactory() {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        return factory;
    }
}
