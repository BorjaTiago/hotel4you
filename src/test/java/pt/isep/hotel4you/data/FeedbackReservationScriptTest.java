package pt.isep.hotel4you.data;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Checks the text of the SQL script v23 that links a complaint to a reservation (H4Y-192). */
class FeedbackReservationScriptTest {

    private static final Path SCRIPT = Path.of("database", "v23-alter-feedback-reservation.sql");

    private static String script() throws IOException {
        return Files.readString(SCRIPT).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    @Test
    @Tag("H4Y-192-AC-2")
    void onRun_addOptionalReservationColumn_whenScriptRuns() throws IOException {
        assertTrue(script().contains("alter table dbo.feedback add reservation_id int null"));
    }

    @Test
    @Tag("H4Y-192-AC-6")
    void onRun_linkReservationWithoutCascade_whenScriptRuns() throws IOException {
        String sql = script();

        assertTrue(sql.contains("fk_feedback_reservation foreign key (reservation_id) "
                + "references dbo.reservations (id);"));
        assertFalse(sql.contains("on delete"));
    }

    @Test
    @Tag("H4Y-192-AC-4")
    @Tag("H4Y-192-AC-5")
    void onRun_allowReservationOnlyOnComplaintWithClient_whenScriptRuns() throws IOException {
        assertTrue(script().contains("ck_feedback_reservation check (reservation_id is null "
                + "or (type = 'complaint' and customer_id is not null))"));
    }

    @Test
    @Tag("H4Y-192-AC-2")
    void onRun_skipExisting_whenScriptRunsTwice() throws IOException {
        String sql = script();

        assertTrue(sql.contains("if object_id('dbo.feedback', 'u') is null throw"));
        assertTrue(sql.contains("if object_id('dbo.reservations', 'u') is null throw"));
        assertTrue(sql.contains("if col_length('dbo.feedback', 'reservation_id') is null"));
        assertTrue(sql.contains("if object_id('dbo.fk_feedback_reservation', 'f') is null"));
        assertTrue(sql.contains("if object_id('dbo.ck_feedback_reservation', 'c') is null"));
    }
}
