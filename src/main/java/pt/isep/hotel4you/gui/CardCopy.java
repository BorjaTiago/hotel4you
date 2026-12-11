package pt.isep.hotel4you.gui;

import javafx.event.ActionEvent;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import pt.isep.hotel4you.domain.IssuedCard;

/**
 * Copies the data of a new card to the clipboard (H4Y-194). The dialogs of a new card use it. After
 * the copy, the button "Copiar" shows "Copiado".
 */
final class CardCopy {

    private CardCopy() {
    }

    /**
     * Gives the text that the button "Copiar" puts on the clipboard.
     *
     * @param issued the new card and its access code
     * @return the card number, a tab and the code
     */
    static String copyText(IssuedCard issued) {
        return issued.card().getNumber() + "\t" + issued.accessCode();
    }

    /**
     * Adds the button "Copiar" to the dialog of a new card. The dialog stays open after the copy.
     * The button text changes to "Copiado".
     *
     * @param dialog the dialog that shows the new card
     * @param issued the new card and its access code
     */
    static void addCopyButton(Alert dialog, IssuedCard issued) {
        ButtonType copy = new ButtonType("Copiar");
        dialog.getButtonTypes().add(copy);
        Button button = (Button) dialog.getDialogPane().lookupButton(copy);
        button.addEventFilter(ActionEvent.ACTION, event -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(copyText(issued));
            Clipboard.getSystemClipboard().setContent(content);
            button.setText("Copiado");
            event.consume();
        });
    }
}
