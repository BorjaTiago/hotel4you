package pt.isep.hotel4you.gui;

import java.util.List;

/**
 * Gives a screen message the colour of its kind. An error message is red ({@code message}).
 * A success message is green ({@code message-success}).
 */
final class MessageStyle {

    private MessageStyle() {
    }

    /**
     * Adds the style class {@code message-success} to a message, or removes it.
     *
     * @param styleClasses the style classes of the message label
     * @param success true when the message tells that the action worked
     */
    static void markSuccess(List<String> styleClasses, boolean success) {
        styleClasses.remove("message-success");
        if (success) {
            styleClasses.add("message-success");
        }
    }
}
