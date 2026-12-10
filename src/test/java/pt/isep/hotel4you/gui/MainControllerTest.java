package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

/** Tests the mark of the current screen in the main menu (H4Y-187). */
class MainControllerTest {

    @Test
    @Tag("H4Y-187-AC-1")
    void onMarkSelected_addSelectedClass_whenButtonIsCurrent() {
        List<String> styleClasses = new ArrayList<>(List.of("button", "navigation-button"));

        MainController.markSelected(styleClasses, true);

        assertEquals(List.of("button", "navigation-button", "selected"), styleClasses);
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onMarkSelected_keepOneSelectedClass_whenButtonIsCurrentTwice() {
        List<String> styleClasses = new ArrayList<>(List.of("button", "navigation-button"));

        MainController.markSelected(styleClasses, true);
        MainController.markSelected(styleClasses, true);

        assertEquals(List.of("button", "navigation-button", "selected"), styleClasses);
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onMarkSelected_removeSelectedClass_whenOtherButtonIsCurrent() {
        List<String> styleClasses = new ArrayList<>(List.of("button", "navigation-button", "selected"));

        MainController.markSelected(styleClasses, false);

        assertEquals(List.of("button", "navigation-button"), styleClasses);
    }
}
