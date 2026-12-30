package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks the SQL migration v28 that converts legacy item units to UNIT or KILOGRAM. */
class StockItemUnitScriptTest {

    private static final Path SCRIPT = Path.of("database", "v28-alter-items-stock-unit.sql");

    private static String script() throws IOException {
        return Files.readString(SCRIPT).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    @Test
    @Tag("H4Y-196-AC-2")
    void onRun_convertLegacyUnitsToUnitAndKilogram_whenScriptRuns() throws IOException {
        String sql = script();

        assertTrue(sql.contains("update items set unit = case"));
        assertTrue(sql.contains("'kg'"));
        assertTrue(sql.contains("'kilogram'"));
        assertTrue(sql.contains("'unit'"));
    }

    @Test
    @Tag("H4Y-196-AC-2")
    void onRun_enforceStockUnitCheckConstraint_whenScriptRuns() throws IOException {
        String sql = script();

        assertTrue(sql.contains("ck_items_unit check (unit in ('unit', 'kilogram'))"));
    }

    @Test
    @Tag("H4Y-196-AC-2")
    void onRun_skipExistingAndStop_whenScriptRunsTwiceOrItemsTableIsMissing() throws IOException {
        String sql = script();

        assertTrue(sql.contains("if object_id('items', 'u') is null throw"));
        assertTrue(sql.contains("if object_id('ck_items_unit', 'c') is null"));
    }
}
