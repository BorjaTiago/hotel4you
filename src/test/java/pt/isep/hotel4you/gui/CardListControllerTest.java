package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.CardState;
import pt.isep.hotel4you.domain.CardSummary;
import pt.isep.hotel4you.domain.CardType;

/** Tests the texts and the type filter of the screen with all cards (H4Y-202) and the access code (H4Y-218). */
class CardListControllerTest {

    private static final CardSummary CLIENT_CARD =
            new CardSummary("12345", null, CardType.CLIENT, 7L, "Maria Sousa", 202, CardState.ACTIVE);
    private static final CardSummary MASTER_CARD =
            new CardSummary("90001", null, CardType.MASTER, null, "Rui Costa", null, CardState.BLOCKED);

    @Test
    @Tag("H4Y-202-AC-1")
    void onTypeText_showClientOrMaster_whenCardIsListed() {
        assertEquals("Cliente", CardListController.typeText(CardType.CLIENT));
        assertEquals("Mestre", CardListController.typeText(CardType.MASTER));
    }

    @Test
    @Tag("H4Y-202-AC-1")
    void onReservationAndRoomText_showNumbers_whenCardHasReservation() {
        assertEquals("7", CardListController.reservationText(CLIENT_CARD));
        assertEquals("202", CardListController.roomText(CLIENT_CARD));
    }

    @Test
    @Tag("H4Y-202-AC-3")
    void onReservationAndRoomText_showEmpty_whenCardIsMaster() {
        assertEquals("", CardListController.reservationText(MASTER_CARD));
        assertEquals("", CardListController.roomText(MASTER_CARD));
    }

    @Test
    @Tag("H4Y-202-AC-4")
    void onEmptyText_showNoCards_whenNoTypeIsChosen() {
        assertEquals("Não existem cartões.", CardListController.emptyText(null));
    }

    @Test
    @Tag("H4Y-202-AC-6")
    void onEmptyText_showChosenType_whenTypeHasNoCards() {
        assertEquals("Não existem cartões de cliente.", CardListController.emptyText(CardType.CLIENT));
        assertEquals("Não existem cartões mestre.", CardListController.emptyText(CardType.MASTER));
    }

    @Test
    @Tag("H4Y-202-AC-4")
    void onResultMessage_showNothing_whenListIsEmpty() {
        assertEquals("", CardListController.resultMessage(List.of()));
    }

    @Test
    @Tag("H4Y-202-AC-1")
    void onResultMessage_showCount_whenCardsExist() {
        assertEquals("1 cartão.", CardListController.resultMessage(List.of(CLIENT_CARD)));
        assertEquals("2 cartões.", CardListController.resultMessage(List.of(CLIENT_CARD, MASTER_CARD)));
    }

    @Test
    @Tag("H4Y-202-AC-6")
    void onFilter_showOnlyChosenType_whenTypeIsChosen() {
        List<CardSummary> all = List.of(CLIENT_CARD, MASTER_CARD);

        assertEquals(List.of(CLIENT_CARD), CardListController.filter(all, CardType.CLIENT));
        assertEquals(List.of(MASTER_CARD), CardListController.filter(all, CardType.MASTER));
        assertEquals(all, CardListController.filter(all, null));
    }

    @Test
    @Tag("H4Y-218-AC-1")
    void onCodeText_showAccessCode_whenCardHasReadableCode() {
        CardSummary card = new CardSummary("12345", "ABC234", CardType.CLIENT, 7L, "Maria Sousa", 202,
                CardState.ACTIVE);

        assertEquals("ABC234", CardListController.codeText(card));
    }

    @Test
    @Tag("H4Y-218-AC-3")
    void onCodeText_showDash_whenOldCardHasOnlyHash() {
        assertEquals("—", CardListController.codeText(CLIENT_CARD));
        assertEquals("—", CardListController.codeText(MASTER_CARD));
    }
}
