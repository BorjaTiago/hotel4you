package pt.isep.hotel4you.service;

import java.util.List;
import pt.isep.hotel4you.domain.StockFileFormat;

/** Reads the item lines of a supplier stock file of one format (RF-28, Q-59). */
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
     * @throws IllegalArgumentException if the text is not valid in this format, does not
     *         follow the format of the team, has no item, or has a quantity that is not a
     *         whole number
     */
    List<StockFileLine> read(String content);
}
