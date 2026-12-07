package pt.isep.hotel4you.gui;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import pt.isep.hotel4you.domain.IssuedCard;
import pt.isep.hotel4you.service.CardBlockedException;
import pt.isep.hotel4you.service.CardInactiveException;
import pt.isep.hotel4you.service.HotelFacade;
import pt.isep.hotel4you.service.LoginFailedException;

/**
 * Controller of the screen "Entrar com cartão" (H4Y-109 AC-4). The client logs in with the card
 * number and the access code, and the screen "O meu cartão" opens. The manager uses the master card.
 */
public class CardLoginController {

    private final HotelFacade facade;

    @FXML
    private TextField numberField;

    @FXML
    private PasswordField codeField;

    @FXML
    private Label messageLabel;

    /**
     * Creates the controller.
     *
     * @param facade the facade for the card login
     */
    public CardLoginController(HotelFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void onLoginClicked() {
        try {
            HotelApp.currentCard = facade.loginWithCard(numberField.getText(), codeField.getText());
            messageLabel.getScene().setRoot(new ScreenLoader(facade).load("my-card.fxml"));
        } catch (IllegalArgumentException | LoginFailedException | CardBlockedException
                | CardInactiveException | IllegalStateException e) {
            messageLabel.setText(e.getMessage());
            codeField.clear();
        }
    }

    @FXML
    private void onPasteClicked() {
        try {
            String[] data = pasteText(Clipboard.getSystemClipboard().getString());
            numberField.setText(data[0]);
            codeField.setText(data[1]);
            messageLabel.setText("");
        } catch (IllegalArgumentException e) {
            messageLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void onBackClicked() {
        messageLabel.getScene().setRoot(new ScreenLoader(facade).load("login.fxml"));
    }

    /**
     * Gives the text that the button "Copiar" puts on the clipboard (H4Y-194).
     *
     * @param issued the new card and its access code
     * @return the card number, a tab and the code
     */
    static String copyText(IssuedCard issued) {
        return issued.card().getNumber() + "\t" + issued.accessCode();
    }

    /**
     * Reads the text that {@link #copyText} made (H4Y-194).
     *
     * @param text the clipboard text, may be null
     * @return the card number and the code
     * @throws IllegalArgumentException if the text is not a card number and a code
     */
    static String[] pasteText(String text) {
        String[] parts = text == null ? new String[0] : text.trim().split("\t");
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            throw new IllegalArgumentException("Os dados copiados não são de um cartão.");
        }
        return new String[] {parts[0].trim(), parts[1].trim()};
    }

    /**
     * Adds the button "Copiar" to the dialog of a new card. The dialog stays open after the copy.
     *
     * @param dialog the dialog that shows the new card
     * @param issued the new card and its access code
     */
    static void addCopyButton(Alert dialog, IssuedCard issued) {
        ButtonType copy = new ButtonType("Copiar");
        dialog.getButtonTypes().add(copy);
        dialog.getDialogPane().lookupButton(copy).addEventFilter(ActionEvent.ACTION, event -> {
            ClipboardContent content = new ClipboardContent();
            content.putString(copyText(issued));
            Clipboard.getSystemClipboard().setContent(content);
            event.consume();
        });
    }
}
