package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.CardType;
import pt.isep.hotel4you.domain.IssuedCard;
import pt.isep.hotel4you.domain.MagneticCard;

/** Tests the copy and paste text of the card data. */
class CardLoginControllerTest {

    @Test
    @Tag("H4Y-194-AC-1")
    void onCopyText_giveNumberAndCode_whenCardIssued() {
        MagneticCard card = new MagneticCard(2L, "4821937650", CardType.CLIENT, null, 1L, true, null);

        assertEquals("4821937650\tK7MP2Q", CardLoginController.copyText(new IssuedCard(card, "K7MP2Q")));
    }

    @Test
    @Tag("H4Y-194-AC-2")
    void onPasteText_giveNumberAndCode_whenTextIsCopiedData() {
        assertArrayEquals(new String[] {"4821937650", "K7MP2Q"},
                CardLoginController.pasteText("4821937650\tK7MP2Q"));
    }

    @Test
    @Tag("H4Y-194-AC-2")
    void onPasteText_ignoreSpaces_whenTextHasSpacesAround() {
        assertArrayEquals(new String[] {"4821937650", "K7MP2Q"},
                CardLoginController.pasteText("  4821937650\tK7MP2Q\n"));
    }

    @Test
    @Tag("H4Y-194-AC-3")
    void onPasteText_throw_whenTextIsNotCopiedData() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> CardLoginController.pasteText("olá mundo"));
        assertEquals("Os dados copiados não são de um cartão.", error.getMessage());
    }

    @Test
    @Tag("H4Y-194-AC-3")
    void onPasteText_throw_whenClipboardIsEmpty() {
        assertThrows(IllegalArgumentException.class, () -> CardLoginController.pasteText(null));
    }
}
