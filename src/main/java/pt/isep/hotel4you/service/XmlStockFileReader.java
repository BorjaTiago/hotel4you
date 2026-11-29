package pt.isep.hotel4you.service;

import java.io.IOException;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.xml.sax.ErrorHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.SAXParseException;
import pt.isep.hotel4you.domain.StockFileFormat;

/**
 * Reads a supplier XML file of the team format (Q-10). The JDK parser reads it, so there is no
 * new library. A file with a DOCTYPE is refused, so the file cannot load other files.
 *
 * <pre>{@code
 * <delivery>
 *   <supplier>Têxteis do Norte</supplier>
 *   <items>
 *     <item><name>Toalha</name><unit>unidade</unit><quantity>40</quantity></item>
 *   </items>
 * </delivery>
 * }</pre>
 *
 * <p>Other elements are ignored.
 */
public class XmlStockFileReader implements StockFileReader {

    private static final String INVALID = "O ficheiro XML não é válido.";
    private static final String NOT_FORMAT = "O ficheiro XML não segue o formato: ";

    /** Stops at the first parse problem and writes nothing to the console. */
    private static final ErrorHandler STOP_ON_ERROR = new ErrorHandler() {
        @Override
        public void warning(SAXParseException exception) {
            // A warning does not make the file invalid.
        }

        @Override
        public void error(SAXParseException exception) throws SAXException {
            throw exception;
        }

        @Override
        public void fatalError(SAXParseException exception) throws SAXException {
            throw exception;
        }
    };

    @Override
    public StockFileFormat format() {
        return StockFileFormat.XML;
    }

    @Override
    public List<StockFileLine> read(String content) {
        Element root = parse(content).getDocumentElement();
        if (!"delivery".equals(root.getTagName())) {
            throw notFormat("falta <delivery>.");
        }
        String supplier = text(onlyChild(root, "supplier"));
        List<Element> items = children(onlyChild(root, "items"), "item");
        if (items.isEmpty()) {
            throw new IllegalArgumentException("O ficheiro não tem itens.");
        }
        List<StockFileLine> lines = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            lines.add(toLine(supplier, items.get(i), i + 1));
        }
        return lines;
    }

    private static StockFileLine toLine(String supplier, Element item, int number) {
        String name = text(itemField(item, "name", number));
        String unit = text(itemField(item, "unit", number));
        String quantity = text(itemField(item, "quantity", number));
        try {
            return new StockFileLine(supplier, name, unit, Integer.parseInt(quantity));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    "A quantidade do item " + number + " tem de ser um número inteiro.", e);
        }
    }

    private static Document parse(String content) {
        if (content == null) {
            throw new IllegalArgumentException(INVALID);
        }
        try {
            DocumentBuilder builder = secureFactory().newDocumentBuilder();
            builder.setErrorHandler(STOP_ON_ERROR);
            return builder.parse(new InputSource(new StringReader(content)));
        } catch (SAXException | IOException e) {
            throw new IllegalArgumentException(INVALID, e);
        } catch (ParserConfigurationException e) {
            throw new IllegalStateException("O leitor de XML não está disponível.", e);
        }
    }

    private static DocumentBuilderFactory secureFactory() throws ParserConfigurationException {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        return factory;
    }

    /** Gives the one child element with this name, or throws if it is missing or appears twice. */
    private static Element onlyChild(Element parent, String name) {
        List<Element> found = children(parent, name);
        if (found.isEmpty()) {
            throw notFormat("falta <" + name + ">.");
        }
        if (found.size() > 1) {
            throw notFormat("só pode ter um <" + name + ">.");
        }
        return found.get(0);
    }

    private static Element itemField(Element item, String name, int number) {
        List<Element> found = children(item, name);
        if (found.isEmpty()) {
            throw notFormat("o item " + number + " não tem <" + name + ">.");
        }
        if (found.size() > 1) {
            throw notFormat("o item " + number + " só pode ter um <" + name + ">.");
        }
        return found.get(0);
    }

    /** Gives the direct child elements with this name, in the order of the file. */
    private static List<Element> children(Element parent, String name) {
        List<Element> found = new ArrayList<>();
        for (Node node = parent.getFirstChild(); node != null; node = node.getNextSibling()) {
            if (node instanceof Element element && name.equals(element.getTagName())) {
                found.add(element);
            }
        }
        return found;
    }

    private static String text(Element element) {
        return element.getTextContent().trim();
    }

    private static IllegalArgumentException notFormat(String detail) {
        return new IllegalArgumentException(NOT_FORMAT + detail);
    }
}
