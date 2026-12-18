package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.CardAccessRecord;
import pt.isep.hotel4you.domain.CardEntry;
import pt.isep.hotel4you.domain.CardPlace;
import pt.isep.hotel4you.domain.CardType;
import pt.isep.hotel4you.domain.MagneticCard;

/** Tests the table of passes of the client screen "Entradas" (H4Y-201). */
class MyCardControllerTest {

    private static final LocalDateTime FIRST = LocalDateTime.of(2026, 11, 24, 10, 0);
    private static final LocalDateTime SECOND = LocalDateTime.of(2026, 11, 24, 13, 30);

    @Test
    @Tag("H4Y-201-AC-2")
    void onAddEntry_putNewPassFirst_whenEntryIsAllowed() {
        MagneticCard card = new MagneticCard(1L, "12345", CardType.CLIENT, 1L, null, true, null);
        List<CardEntry> entries = new ArrayList<>(List.of(
                new CardEntry("12345", CardType.CLIENT, "Quarto 202", FIRST)));

        MyCardController.addEntry(entries, card, new CardPlace("Restaurante", null, null, true),
                new CardAccessRecord(5L, 1L, null, 3L, SECOND));

        assertEquals(List.of(
                new CardEntry("12345", CardType.CLIENT, "Restaurante", SECOND),
                new CardEntry("12345", CardType.CLIENT, "Quarto 202", FIRST)), entries);
    }
}
