package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks the text of the SQL script v22 that creates the supplier file imports. */
class StockImportScriptTest {

    private static final Path SCRIPT = Path.of("database", "v22-create-stock-imports.sql");

    private static String script() throws IOException {
        return Files.readString(SCRIPT).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    @Test
    @Tag("H4Y-125-AC-4")
    void onRun_createImportTable_whenScriptRuns() throws IOException {
        String sql = script();

        assertTrue(sql.contains("create table stock_imports"));
        assertTrue(sql.contains("loaded_at datetime2(0) not null"));
        assertTrue(sql.contains("user_id smallint not null"));
        assertTrue(sql.contains("supplier_name varchar(100) not null"));
        assertTrue(sql.contains("file_format varchar(4) not null"));
        assertTrue(sql.contains("ck_stock_imports_file_format check (file_format in ('xml', 'json'))"));
        assertTrue(sql.contains("fk_stock_imports_user foreign key (user_id) references users (id)"));
    }

    @Test
    @Tag("H4Y-125-AC-4")
    void onRun_linkMovementToImport_whenScriptRuns() throws IOException {
        String sql = script();

        assertTrue(sql.contains("alter table stock_movements add import_id int null"));
        assertTrue(sql.contains(
                "fk_stock_movements_import foreign key (import_id) references stock_imports (id)"));
    }

    @Test
    @Tag("H4Y-125-AC-4")
    void onRun_skipExisting_whenScriptRunsTwice() throws IOException {
        String sql = script();

        assertTrue(sql.contains("if object_id('stock_imports', 'u') is null"));
        assertTrue(sql.contains("if col_length('stock_movements', 'import_id') is null"));
        assertTrue(sql.contains("if object_id('fk_stock_movements_import', 'f') is null"));
    }

    @Test
    @Tag("H4Y-125-AC-3")
    void onRun_stop_whenMovementTableIsMissing() throws IOException {
        String sql = script();

        assertTrue(sql.contains("if object_id('stock_movements', 'u') is null throw"));
    }
}
