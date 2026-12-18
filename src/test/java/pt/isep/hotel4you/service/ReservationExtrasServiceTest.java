package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.data.InMemoryExtraPriceRepository;
import pt.isep.hotel4you.data.InMemoryReservationExtrasRepository;
import pt.isep.hotel4you.data.InMemoryReservationRepository;
import pt.isep.hotel4you.data.InMemoryRoomRepository;
import pt.isep.hotel4you.data.InMemoryRoomTypeRepository;
import pt.isep.hotel4you.domain.ExtraService;
import pt.isep.hotel4you.domain.ExtraType;
import pt.isep.hotel4you.domain.Receptionist;
import pt.isep.hotel4you.domain.Reservation;
import pt.isep.hotel4you.domain.ReservationExtra;
import pt.isep.hotel4you.domain.ReservationStatus;
import pt.isep.hotel4you.domain.Room;
import pt.isep.hotel4you.domain.RoomType;

class ReservationExtrasServiceTest {
    private static final long BOOKING = 1L;
    private static final long SEA = 1L;
    private static final long MOUNTAIN = 2L;
    private static final long DRINKS = 3L;
    private static final long LAUNDRY = 4L;
    private static final long SPA = 5L;

    private final InMemoryReservationRepository reservations = new InMemoryReservationRepository();
    private final InMemoryRoomRepository rooms = new InMemoryRoomRepository();
    private final InMemoryRoomTypeRepository roomTypes = new InMemoryRoomTypeRepository();
    private final InMemoryExtraPriceRepository catalogue = new InMemoryExtraPriceRepository();
    private final InMemoryReservationExtrasRepository extras = new InMemoryReservationExtrasRepository(reservations);
    private final ReservationExtrasService service = new ReservationExtrasService(reservations, catalogue, extras);
    private final ReservationPriceService prices = new ReservationPriceService(reservations, rooms, roomTypes, extras);
    private final Receptionist actor = new Receptionist(4L, "Ana", "ana", "hash");

    @BeforeEach
    void setUp() {
        LocalDate arrival = LocalDate.of(2026, 12, 1);
        rooms.addFloor(2);
        rooms.addRoomType("duplo");
        Room room = rooms.save(new Room(null, 201, 2, "duplo"), 10);
        roomTypes.add(new RoomType(1L, "duplo", 2, new BigDecimal("80.00")));
        reservations.add(new Reservation(BOOKING, room.getId(), arrival, arrival.plusDays(3),
                ReservationStatus.RESERVED));
        catalogue.add(new ExtraService(SEA, "Vista mar", ExtraType.ROOM_EXTRA, new BigDecimal("15.00")));
        catalogue.add(new ExtraService(MOUNTAIN, "Vista montanha", ExtraType.ROOM_EXTRA, new BigDecimal("12.00")));
        catalogue.add(new ExtraService(DRINKS, "Bebidas", ExtraType.ROOM_EXTRA, new BigDecimal("7.00")));
        catalogue.add(new ExtraService(LAUNDRY, "Lavandaria", ExtraType.ROOM_EXTRA, new BigDecimal("5.00")));
        catalogue.add(new ExtraService(SPA, "Spa", ExtraType.PAID_SERVICE, new BigDecimal("40.00")));
    }

    @Test
    @Tag("H4Y-107-AC-1")
    void onAddExtra_saveSeaViewAndKeepPrice_whenCataloguePriceChanges() {
        service.addExtra(BOOKING, SEA, actor);
        catalogue.updatePrice(SEA, new BigDecimal("20.00"));
        service.addExtra(BOOKING, SEA, actor);

        assertEquals(List.of(new ReservationExtra(SEA, "Vista mar", new BigDecimal("15.00"))),
                service.listExtras(BOOKING, actor));
        assertEquals(new BigDecimal("95.00"), prices.quote(BOOKING, actor).pricePerNight());
    }

    @Test
    @Tag("H4Y-107-AC-2")
    @Tag("H4Y-200-AC-2")
    void onAddExtra_keepBothCharges_whenDrinksAndLaundryAreAdded() {
        service.addExtra(BOOKING, DRINKS, actor);
        service.addExtra(BOOKING, LAUNDRY, actor);

        assertEquals(List.of(new BigDecimal("7.00"), new BigDecimal("5.00")),
                service.listExtras(BOOKING, actor).stream().map(ReservationExtra::unitPrice).toList());
        assertEquals(new BigDecimal("92.00"), prices.quote(BOOKING, actor).pricePerNight());
        assertEquals(new BigDecimal("276.00"), prices.quote(BOOKING, actor).total());
    }

    @Test
    @Tag("H4Y-107-AC-3")
    void onRemoveExtra_dropCharge_whenExtraIsRemoved() {
        service.addExtra(BOOKING, SEA, actor);
        assertEquals(new BigDecimal("95.00"), prices.quote(BOOKING, actor).pricePerNight());
        service.removeExtra(BOOKING, SEA, false, actor);

        assertTrue(service.listExtras(BOOKING, actor).isEmpty());
        assertEquals(new BigDecimal("80.00"), prices.quote(BOOKING, actor).pricePerNight());
    }

    @Test
    @Tag("H4Y-107-AC-4")
    void onAddExtra_refuseWithoutChangingView_whenNewViewHasNoPrice() {
        service.addExtra(BOOKING, SEA, actor);
        catalogue.updatePrice(MOUNTAIN, null);

        var error = assertThrows(IllegalArgumentException.class, () -> service.addExtra(BOOKING, MOUNTAIN, actor));
        assertEquals("Defina o preço de Vista montanha antes de o adicionar à reserva.", error.getMessage());
        assertEquals(List.of(SEA), service.listExtras(BOOKING, actor).stream().map(ReservationExtra::extraPriceId).toList());
    }

    @Test
    @Tag("H4Y-107-AC-5")
    @Tag("H4Y-200-AC-4")
    void onEditExtras_refuseChangesAndKeepPrice_whenReservationIsCancelled() {
        service.addExtra(BOOKING, SEA, actor);
        reservations.cancel(BOOKING);

        assertEditsBlocked();
    }

    @Test
    @Tag("H4Y-200-AC-5")
    void onEditExtras_refuseChangesAndKeepPrice_whenGuestHasCheckedOut() {
        service.addExtra(BOOKING, SEA, actor);
        reservations.checkIn(BOOKING);
        reservations.checkOut(BOOKING);

        assertEditsBlocked();
    }

    private void assertEditsBlocked() {
        String message = "Só pode alterar extras de reservas ativas.";
        assertEquals(message, assertThrows(IllegalStateException.class,
                () -> service.addExtra(BOOKING, DRINKS, actor)).getMessage());
        assertEquals(message, assertThrows(IllegalStateException.class,
                () -> service.removeExtra(BOOKING, SEA, false, actor)).getMessage());
        assertEquals(List.of(SEA), service.listExtras(BOOKING, actor).stream()
                .map(ReservationExtra::extraPriceId).toList());
        assertEquals(new BigDecimal("285.00"), prices.quote(BOOKING, actor).total());
    }

    @Test
    @Tag("H4Y-107-AC-6")
    void onAddExtra_replacePreviousView_whenMountainViewIsChosen() {
        service.addExtra(BOOKING, SEA, actor);
        service.addExtra(BOOKING, DRINKS, actor);
        service.addExtra(BOOKING, MOUNTAIN, actor);

        assertEquals(List.of(MOUNTAIN, DRINKS), service.listExtras(BOOKING, actor).stream()
                .map(ReservationExtra::extraPriceId).toList());
        assertEquals(new BigDecimal("99.00"), prices.quote(BOOKING, actor).pricePerNight());
    }

    @Test
    @Tag("H4Y-107-AC-1")
    void onQuote_returnNoNightlyPrice_whenBasePriceIsMissing() {
        roomTypes.updateBasePrice(1L, null);
        service.addExtra(BOOKING, SEA, actor);

        var quote = prices.quote(BOOKING, actor);
        assertEquals(new BigDecimal("15.00"), quote.extrasPerNight());
        assertNull(quote.pricePerNight());
    }

    @Test
    @Tag("H4Y-107-AC-7")
    @Tag("H4Y-200-AC-1")
    @Tag("H4Y-200-AC-9")
    @Tag("H4Y-200-AC-10")
    void onEditExtras_keepNightlyChargesAndAddOnce_whenReservationIsCheckedIn() {
        service.addExtra(BOOKING, SEA, actor);
        reservations.checkIn(BOOKING);

        service.addExtra(BOOKING, DRINKS, actor);
        assertEquals(new BigDecimal("292.00"), prices.quote(BOOKING, actor).total());
        assertEquals(new BigDecimal("95.00"), prices.quote(BOOKING, actor).pricePerNight());
        service.removeExtra(BOOKING, DRINKS, true, actor);
        assertEquals(new BigDecimal("285.00"), prices.quote(BOOKING, actor).total());
        service.removeExtra(BOOKING, SEA, false, actor);
        assertEquals(new BigDecimal("240.00"), prices.quote(BOOKING, actor).total());
    }

    @Test
    @Tag("H4Y-200-AC-3")
    void onAddExtra_keepTotal_whenCheckedInAndPriceIsMissing() {
        reservations.checkIn(BOOKING);
        catalogue.updatePrice(DRINKS, null);

        var error = assertThrows(IllegalArgumentException.class, () -> service.addExtra(BOOKING, DRINKS, actor));
        assertTrue(error.getMessage().contains("Defina o preço"));
        assertTrue(service.listExtras(BOOKING, actor).isEmpty());
        assertEquals(new BigDecimal("240.00"), prices.quote(BOOKING, actor).total());
    }

    @Test
    @Tag("H4Y-200-AC-1")
    @Tag("H4Y-200-AC-9")
    void onAddExtra_keepBothPrices_whenNightlyExtraIsAddedAgainAfterCheckIn() {
        service.addExtra(BOOKING, DRINKS, actor);
        reservations.checkIn(BOOKING);
        catalogue.updatePrice(DRINKS, new BigDecimal("9.00"));

        service.addExtra(BOOKING, DRINKS, actor);

        assertEquals(List.of(
                new ReservationExtra(DRINKS, "Bebidas", new BigDecimal("7.00"), false),
                new ReservationExtra(DRINKS, "Bebidas", new BigDecimal("9.00"), true)),
                service.listExtras(BOOKING, actor));
        assertEquals(new BigDecimal("270.00"), prices.quote(BOOKING, actor).total());
        service.removeExtra(BOOKING, DRINKS, true, actor);
        assertEquals(List.of(new ReservationExtra(DRINKS, "Bebidas", new BigDecimal("7.00"))),
                service.listExtras(BOOKING, actor));
        assertEquals(new BigDecimal("261.00"), prices.quote(BOOKING, actor).total());
    }

    @Test
    @Tag("H4Y-200-AC-1")
    void onAddExtra_reportDuplicateAndKeepPrice_whenOneTimeChargeAlreadyExists() {
        reservations.checkIn(BOOKING);
        service.addExtra(BOOKING, DRINKS, actor);

        var error = assertThrows(IllegalArgumentException.class, () -> service.addExtra(BOOKING, DRINKS, actor));

        assertEquals("Bebidas já está incluído na reserva com esta forma de cobrança.", error.getMessage());
        assertEquals(List.of(new ReservationExtra(DRINKS, "Bebidas", new BigDecimal("7.00"), true)),
                service.listExtras(BOOKING, actor));
        assertEquals(new BigDecimal("247.00"), prices.quote(BOOKING, actor).total());
    }

    @Test
    @Tag("H4Y-107-AC-6")
    @Tag("H4Y-200-AC-2")
    void onAddExtra_keepNightlyCharge_whenViewIsSwitchedDuringTheStay() {
        catalogue.updatePrice(MOUNTAIN, new BigDecimal("15.00"));
        service.addExtra(BOOKING, SEA, actor);
        reservations.checkIn(BOOKING);

        service.addExtra(BOOKING, MOUNTAIN, actor);
        assertEquals(List.of(new ReservationExtra(MOUNTAIN, "Vista montanha", new BigDecimal("15.00"))),
                service.listExtras(BOOKING, actor));
        assertEquals(new BigDecimal("285.00"), prices.quote(BOOKING, actor).total());

        service.addExtra(BOOKING, SEA, actor);
        assertEquals(List.of(new ReservationExtra(SEA, "Vista mar", new BigDecimal("15.00"))),
                service.listExtras(BOOKING, actor));
        assertEquals(new BigDecimal("285.00"), prices.quote(BOOKING, actor).total());
    }

    @Test
    @Tag("H4Y-200-AC-1")
    void onAddExtra_keepOneTimeCharge_whenViewWasFirstAddedAfterCheckIn() {
        reservations.checkIn(BOOKING);
        service.addExtra(BOOKING, SEA, actor);
        service.addExtra(BOOKING, MOUNTAIN, actor);

        assertEquals(List.of(new ReservationExtra(MOUNTAIN, "Vista montanha", new BigDecimal("12.00"), true)),
                service.listExtras(BOOKING, actor));
        assertEquals(new BigDecimal("252.00"), prices.quote(BOOKING, actor).total());
    }

    @Test
    @Tag("H4Y-107-AC-1")
    void onAddExtra_refuse_whenActorDoesNotManageReservationsOrItemIsPaidService() {
        assertThrows(AccessDeniedException.class, () -> service.addExtra(BOOKING, SEA, null));
        assertThrows(IllegalArgumentException.class, () -> service.addExtra(BOOKING, SPA, actor));
        assertTrue(service.listExtras(BOOKING, actor).isEmpty());
    }

    @Test
    @Tag("H4Y-107-AC-7")
    @Tag("H4Y-200-AC-1")
    void onAddExtra_chargeOnce_whenCheckInWinsDuringSave() {
        extras.checkInBeforeNextEdit = true;

        service.addExtra(BOOKING, SEA, actor);
        assertEquals(new BigDecimal("255.00"), prices.quote(BOOKING, actor).total());
    }
}
