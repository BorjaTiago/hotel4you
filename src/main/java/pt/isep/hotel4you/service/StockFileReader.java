package pt.isep.hotel4you.service;

import java.util.List;
import pt.isep.hotel4you.domain.StockFileFormat;

/**
 * Reads the item lines of a supplier stock file of one format, the Order format (RF-28).
 * The format is described in {@code docs/stock-file-format.md}; examples are in
 * {@code src/test/resources/stock-orders/}.
 */
public interface StockFileReader {

    /**
     * Returns the file format that this reader reads.
     *
     * @return the file format
     */
    StockFileFormat format();

    /**
     * Reads the item lines of a supplier file. The reader changes no data.
     *
     * @param content the text of the file
     * @return one line per item, in the order of the file; never empty
     * @throws IllegalArgumentException if the text is not valid in this format, is not an
     *         Order file, has no line, or has a line that {@link OrderLineValidator} refuses
     */
    List<StockFileLine> read(String content);
}
