package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks the text of the SQL script v28 that adds the readable access code to the cards (H4Y-218). */
class AccessCardCodeScriptTest {

    private static final Path SCRIPT = Path.of("database", "v28-alter-access-cards-readable-code.sql");

    private static String script() throws IOException {
        return Files.readString(SCRIPT).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    @Test
    @Tag("H4Y-218-AC-1")
    void onRun_addNullableCodeColumn_whenScriptRuns() throws IOException {
        String sql = script();

        assertTrue(sql.contains("alter table dbo.access_cards add access_code varchar(6) null"));
        assertFalse(sql.contains("access_code varchar(6) not null"));
    }

    @Test
    @Tag("H4Y-218-AC-3")
    void onRun_keepHashAndOldCards_whenScriptRuns() throws IOException {
        String sql = script();

        assertFalse(sql.contains("drop column"));
        assertFalse(sql.contains("update dbo.access_cards"));
    }

    @Test
    @Tag("H4Y-218-AC-1")
    void onRun_rejectCodeWithWrongLength_whenScriptRuns() throws IOException {
        assertTrue(script().contains(
                "ck_access_cards_access_code check (access_code is null or len(access_code) = 6)"));
    }

    @Test
    @Tag("H4Y-218-AC-1")
    void onRun_skipExistingAndStop_whenScriptRunsTwiceOrCardTableIsMissing() throws IOException {
        String sql = script();

        assertTrue(sql.contains("if object_id('dbo.access_cards', 'u') is null throw"));
        assertTrue(sql.contains("if col_length('dbo.access_cards', 'access_code') is null"));
        assertTrue(sql.contains("if object_id('ck_access_cards_access_code', 'c') is null"));
    }
}
