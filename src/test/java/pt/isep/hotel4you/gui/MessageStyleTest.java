package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Tests the colour class of a screen message (H4Y-187). */
class MessageStyleTest {

    @Test
    @Tag("H4Y-187-AC-2")
    void onMarkSuccess_addSuccessClass_whenMessageIsSuccess() {
        List<String> styleClasses = new ArrayList<>(List.of("label", "message"));

        MessageStyle.markSuccess(styleClasses, true);

        assertEquals(List.of("label", "message", "message-success"), styleClasses);
    }

    @Test
    @Tag("H4Y-187-AC-2")
    void onMarkSuccess_keepOneSuccessClass_whenSuccessComesTwice() {
        List<String> styleClasses = new ArrayList<>(List.of("label", "message"));

        MessageStyle.markSuccess(styleClasses, true);
        MessageStyle.markSuccess(styleClasses, true);

        assertEquals(List.of("label", "message", "message-success"), styleClasses);
    }

    @Test
    @Tag("H4Y-187-AC-2")
    void onMarkSuccess_removeSuccessClass_whenMessageIsError() {
        List<String> styleClasses = new ArrayList<>(List.of("label", "message", "message-success"));

        MessageStyle.markSuccess(styleClasses, false);

        assertEquals(List.of("label", "message"), styleClasses);
    }
}
