package pt.isep.hotel4you.domain;

import java.util.Locale;

/** The format of a supplier stock file. The extension of the file name gives it (Q-59). */
public enum StockFileFormat {

    /** A file with the extension {@code .xml}. */
    XML,

    /** A file with the extension {@code .json}. */
    JSON;

    /**
     * Gives the format of a file from the extension of its name. Case is not important.
     *
     * @param fileName the file name or path, for example "entrega.xml"
     * @return the format of the file
     * @throws IllegalArgumentException if the name does not end with ".xml" or ".json"
     */
    public static StockFileFormat fromFileName(String fileName) {
        String name = fileName == null ? "" : fileName.toLowerCase(Locale.ROOT);
        if (name.endsWith(".xml")) {
            return XML;
        }
        if (name.endsWith(".json")) {
            return JSON;
        }
        throw new IllegalArgumentException("O ficheiro tem de ser XML ou JSON.");
    }
}
