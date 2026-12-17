package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks the text of the SQL script v27 that adds the supplier party to the imports. */
class StockImportSupplierScriptTest {

    private static final Path SCRIPT = Path.of("database",
            "v27-alter-stock-imports-supplier-party.sql");

    private static String script() throws IOException {
        return Files.readString(SCRIPT).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    @Test
    @Tag("H4Y-203-AC-1")
    void onRun_addNullablePartyColumn_whenScriptRuns() throws IOException {
        String sql = script();

        assertTrue(sql.contains(
                "alter table stock_imports add supplier_party_id varchar(50) null"));
        assertFalse(sql.contains("supplier_party_id varchar(50) not null"));
    }

    @Test
    @Tag("H4Y-203-AC-1")
    void onRun_rejectBlankParty_whenScriptRuns() throws IOException {
        String sql = script();

        assertTrue(sql.contains("ck_stock_imports_supplier_party check (supplier_party_id is null"
                + " or len(ltrim(rtrim(supplier_party_id))) > 0)"));
    }

    @Test
    @Tag("H4Y-203-AC-1")
    void onRun_skipExistingAndStop_whenScriptRunsTwiceOrImportTableIsMissing()
            throws IOException {
        String sql = script();

        assertTrue(sql.contains("if object_id('stock_imports', 'u') is null throw"));
        assertTrue(sql.contains("if col_length('stock_imports', 'supplier_party_id') is null"));
        assertTrue(sql.contains("if object_id('ck_stock_imports_supplier_party', 'c') is null"));
    }
}
