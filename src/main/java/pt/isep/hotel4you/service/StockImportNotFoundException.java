package pt.isep.hotel4you.service;

/** Signals that a supplier file import does not exist. */
public class StockImportNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** Creates the exception with a fixed message. */
    public StockImportNotFoundException() {
        super("A importação não existe.");
    }
}
