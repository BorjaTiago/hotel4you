package pt.isep.hotel4you.gui;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import pt.isep.hotel4you.service.CardBlockedException;
import pt.isep.hotel4you.service.CardInactiveException;
import pt.isep.hotel4you.service.HotelFacade;
import pt.isep.hotel4you.service.LoginFailedException;

/**
 * Controller of the screen "Entrar com cartão" (H4Y-109 AC-4). The client logs in with the card
 * number and the access code, and the client window with the side menu opens (H4Y-201). The manager
 * uses the master card. A refused card stays on this screen.
 */
public class CardLoginController {

    /** The client window with the side menu, opened after the card is accepted. */
    static final String CLIENT_SCREEN = "client-main.fxml";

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
            messageLabel.getScene().setRoot(new ScreenLoader(facade).load(CLIENT_SCREEN));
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
     * Reads the text that {@link CardCopy#copyText} made (H4Y-194).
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
}
