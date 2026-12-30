package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.Room;
import pt.isep.hotel4you.domain.RoomItem;
import pt.isep.hotel4you.domain.RoomSummary;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockUnit;

/** Tests the small helpers of the Quartos screen that run without a JavaFX toolkit. */
class RoomControllerTest {

    @Test
    @Tag("H4Y-91-AC-1")
    void onToRoom_keepIdNumberFloorAndType_whenRowIsChosen() {
        RoomSummary row = new RoomSummary(7L, 201, 2, "Segundo piso", "suite",
                new BigDecimal("120.00"));

        Room room = RoomController.toRoom(row);

        assertEquals(7L, room.getId());
        assertEquals(201, room.getNumber());
        assertEquals(2, room.getFloorNumber());
        assertEquals("suite", room.getRoomTypeName());
    }

    @Test
    @Tag("H4Y-190-AC-8")
    void onItemText_showNameAndStock_whenItemIsInCatalogue() {
        assertEquals("toalhas (18)", RoomController.itemText(new StockItem(4L, "toalhas", StockUnit.UNIT, 18)));
    }

    @Test
    @Tag("H4Y-190-AC-8")
    void onItemText_showZero_whenItemHasNoStock() {
        assertEquals("sofá (0)", RoomController.itemText(new StockItem(5L, "sofá", StockUnit.UNIT, 0)));
    }

    @Test
    @Tag("H4Y-190-AC-8")
    void onItemText_returnEmpty_whenNoItemIsChosen() {
        assertEquals("", RoomController.itemText(null));
    }

    @Test
    @Tag("H4Y-190-AC-9")
    void onChoiceFor_returnCatalogueItem_whenRowItemIsInList() {
        StockItem sofa = new StockItem(5L, "sofá", StockUnit.UNIT, 3);
        StockItem towels = new StockItem(4L, "toalhas", StockUnit.UNIT, 18);
        RoomItem row = new RoomItem(new StockItem(4L, "toalhas", StockUnit.UNIT, 20), 2);

        assertSame(towels, RoomController.choiceFor(List.of(sofa, towels), row));
    }

    @Test
    @Tag("H4Y-190-AC-9")
    void onChoiceFor_returnNull_whenRowItemIsNotInList() {
        RoomItem row = new RoomItem(new StockItem(9L, "piano", StockUnit.UNIT, 1), 1);

        assertNull(RoomController.choiceFor(List.of(new StockItem(4L, "toalhas", StockUnit.UNIT, 18)), row));
    }

    @Test
    @Tag("H4Y-190-AC-9")
    void onChoiceFor_returnNull_whenNoRowIsChosen() {
        assertNull(RoomController.choiceFor(List.of(new StockItem(4L, "toalhas", StockUnit.UNIT, 18)), null));
    }

    @Test
    @Tag("H4Y-190-AC-8")
    void onRefreshErrorText_keepSavedMessage_whenListReadFails() {
        assertEquals("Item do quarto guardado. A lista não foi atualizada: Base de dados indisponível.",
                RoomController.refreshErrorText("Item do quarto guardado.", "Base de dados indisponível."));
    }
}
