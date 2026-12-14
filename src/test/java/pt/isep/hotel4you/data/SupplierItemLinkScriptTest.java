package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks the text of the SQL script v25 that creates the supplier item links. */
class SupplierItemLinkScriptTest {

    private static final Path SCRIPT = Path.of("database", "v25-create-supplier-item-links.sql");

    private static String script() throws IOException {
        return Files.readString(SCRIPT).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    @Test
    @Tag("H4Y-195-AC-3")
    void onRun_createLinkTable_whenScriptRuns() throws IOException {
        String sql = script();

        assertTrue(sql.contains("create table supplier_item_links"));
        assertTrue(sql.contains("id int identity not null"));
        assertTrue(sql.contains("item_id smallint not null"));
        assertTrue(sql.contains("supplier_party_id varchar(50) not null"));
        assertTrue(sql.contains("supplier_item_code varchar(50) not null"));
        assertTrue(sql.contains("pk_supplier_item_links primary key (id)"));
        assertTrue(sql.contains("fk_supplier_item_links_item foreign key (item_id) references items (id)"));
    }

    @Test
    @Tag("H4Y-195-AC-4")
    void onRun_rejectDuplicateAndBlank_whenScriptRuns() throws IOException {
        String sql = script();

        assertTrue(sql.contains(
                "uq_supplier_item_links_code unique (supplier_party_id, supplier_item_code)"));
        assertTrue(sql.contains(
                "ck_supplier_item_links_party check (len(ltrim(rtrim(supplier_party_id))) > 0)"));
        assertTrue(sql.contains(
                "ck_supplier_item_links_code check (len(ltrim(rtrim(supplier_item_code))) > 0)"));
    }

    @Test
    @Tag("H4Y-195-AC-5")
    void onRun_skipExistingAndStop_whenScriptRunsTwiceOrItemTableIsMissing() throws IOException {
        String sql = script();

        assertTrue(sql.contains("if object_id('items', 'u') is null throw"));
        assertTrue(sql.contains("if object_id('supplier_item_links', 'u') is null"));
        assertTrue(sql.contains("ix_supplier_item_links_item on supplier_item_links (item_id)"));
        assertTrue(sql.contains("if not exists (select 1 from sys.indexes"));
    }
}
