package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.CardType;
import pt.isep.hotel4you.domain.IssuedCard;
import pt.isep.hotel4you.domain.MagneticCard;

/** Tests the text that the button "Copiar" puts on the clipboard. */
class CardCopyTest {

    @Test
    @Tag("H4Y-194-AC-1")
    void onCopyText_giveNumberAndCode_whenCardIssued() {
        MagneticCard card = new MagneticCard(2L, "4821937650", CardType.CLIENT, null, 1L, true, null);

        assertEquals("4821937650\tK7MP2Q", CardCopy.copyText(new IssuedCard(card, "K7MP2Q")));
    }
}
