package pt.isep.hotel4you.service;

/**
 * One supplier in the filter of the import history (H4Y-203).
 *
 * @param key the supplier key of its imports (see {@code StockImport.getSupplierKey()}), or null
 *     for the option that shows all imports
 * @param name the name to show: the name of the newest import of the supplier, with the party
 *     identifier after it when another supplier has the same name
 */
public record ImportSupplier(String key, String name) {

    /**
     * Returns the name, so a choice box shows the supplier by its name.
     *
     * @return the name
     */
    @Override
    public String toString() {
        return name;
    }
}
