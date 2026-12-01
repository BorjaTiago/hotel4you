package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.ReservationStatus;
import pt.isep.hotel4you.domain.ReservationSummary;
import pt.isep.hotel4you.domain.RoomServiceRequest;
import pt.isep.hotel4you.domain.RoomServiceType;

/** Tests the confirmation text of the room service screen (H4Y-110). */
class RoomServiceControllerTest {

    @Test
    @Tag("H4Y-110-AC-1")
    void onConfirmationText_showRoomTypeAndTime_whenRequestIsSaved() {
        RoomServiceRequest request = new RoomServiceRequest(11L, 9L, 202, RoomServiceType.LAUNDRY,
                new BigDecimal("4.50"), LocalDateTime.of(2026, 11, 24, 21, 5));

        assertEquals("Pedido registado: Lavandaria para o quarto 202, em 24/11/2026 às 21:05.",
                RoomServiceController.confirmationText(request));
    }

    private static ReservationSummary reservation(long id, int room, ReservationStatus status) {
        return new ReservationSummary(id, "Maria Sousa", "12345678", room,
                LocalDate.of(2026, 11, 30), LocalDate.of(2026, 12, 2), status, "");
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onCheckedInRooms_listOnlyOccupiedRoomsInOrder_whenReservationsAreActive() {
        List<ReservationSummary> reservations = List.of(
                reservation(1L, 305, ReservationStatus.CHECKED_IN),
                reservation(2L, 202, ReservationStatus.CHECKED_IN),
                reservation(3L, 101, ReservationStatus.RESERVED),
                reservation(4L, 202, ReservationStatus.CHECKED_IN));

        assertEquals(List.of("202", "305"), RoomServiceController.checkedInRooms(reservations));
    }

    @Test
    @Tag("H4Y-187-AC-1")
    void onCheckedInRooms_returnEmptyList_whenNoRoomHasCheckIn() {
        assertEquals(List.of(), RoomServiceController.checkedInRooms(
                List.of(reservation(1L, 101, ReservationStatus.RESERVED))));
    }
}
