package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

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

class ReservationExtrasFacadeTest {
    private static final long BOOKING = 1L;
    private static final long SEA = 1L;
    private static final long SPA = 2L;
    private static final long FOOD = 3L;
    private final Receptionist actor = new Receptionist(4L, "Ana", "ana", "hash");
    private InMemoryReservationRepository bookings;
    private InMemoryReservationExtrasRepository included;
    private HotelFacade facade;

    @BeforeEach
    void setUp() {
        bookings = new InMemoryReservationRepository();
        var rooms = new InMemoryRoomRepository();
        var roomTypes = new InMemoryRoomTypeRepository();
        var catalogue = new InMemoryExtraPriceRepository();
        included = new InMemoryReservationExtrasRepository(bookings);
        rooms.addFloor(2);
        rooms.addRoomType("duplo");
        Room room = rooms.save(new Room(null, 201, 2, "duplo"), 10);
        roomTypes.add(new RoomType(1L, "duplo", 2, new BigDecimal("80.00")));
        LocalDate date = LocalDate.of(2026, 12, 1);
        bookings.add(new Reservation(BOOKING, room.getId(), date, date.plusDays(3), ReservationStatus.RESERVED));
        catalogue.add(new ExtraService(SEA, "Vista mar", ExtraType.ROOM_EXTRA, new BigDecimal("15.00")));
        catalogue.add(new ExtraService(SPA, "Spa", ExtraType.PAID_SERVICE, new BigDecimal("40.00")));
        catalogue.add(new ExtraService(FOOD, "Comida", ExtraType.PAID_SERVICE, new BigDecimal("10.00")));
        var extras = new ReservationExtrasService(bookings, catalogue, included);
        facade = new HotelFacade(null, null, null, null, null, null, null,
                null, null, null, null, null, extras, new ReservationServicesService(extras),
                new ReservationPriceService(bookings, rooms, roomTypes, included));
    }

    @Test
    @Tag("H4Y-108-AC-1")
    void onListExtraOptions_returnOnlyMatchingCatalogueEntries_whenChoosingTheType() {
        assertEquals(List.of(SEA), facade.listReservationExtraOptions(ExtraType.ROOM_EXTRA, actor).stream()
                .map(ExtraService::getId).toList());
        assertEquals(List.of(SPA, FOOD), facade.listReservationExtraOptions(ExtraType.PAID_SERVICE, actor).stream()
                .map(ExtraService::getId).toList());
        assertThrows(IllegalArgumentException.class,
                () -> facade.addReservationExtra(BOOKING, SPA, ExtraType.ROOM_EXTRA, actor));
    }

    @Test
    @Tag("H4Y-108-AC-1")
    @Tag("H4Y-108-AC-2")
    void onQuote_sumOnlyIncludedCharges_whenServicesAreAddedAndRemoved() {
        facade.addReservationExtra(BOOKING, SEA, ExtraType.ROOM_EXTRA, actor);
        facade.addReservationExtra(BOOKING, SPA, ExtraType.PAID_SERVICE, actor);
        facade.addReservationExtra(BOOKING, FOOD, ExtraType.PAID_SERVICE, actor);

        assertEquals(List.of(SEA), includedIds(ExtraType.ROOM_EXTRA));
        assertEquals(List.of(SPA, FOOD), includedIds(ExtraType.PAID_SERVICE));
        assertEquals(new BigDecimal("145.00"), facade.quoteReservationPrice(BOOKING, actor).pricePerNight());

        facade.removeReservationExtra(BOOKING, SPA, ExtraType.PAID_SERVICE, false, actor);

        assertEquals(List.of(SEA), includedIds(ExtraType.ROOM_EXTRA));
        assertEquals(List.of(FOOD), includedIds(ExtraType.PAID_SERVICE));
        assertEquals(new BigDecimal("105.00"), facade.quoteReservationPrice(BOOKING, actor).pricePerNight());
    }

    @Test
    @Tag("H4Y-214-AC-1")
    @Tag("H4Y-214-AC-2")
    void onListExtras_showEachRequestAsOneTimeCharge_whenRoomServiceIsRequested() {
        var drinks = new ExtraService(4L, "Bebidas", ExtraType.ROOM_EXTRA, new BigDecimal("4.50"));
        var laundry = new ExtraService(5L, "Lavandaria", ExtraType.ROOM_EXTRA, new BigDecimal("6.00"));
        bookings.checkIn(BOOKING);
        for (ExtraService service : List.of(drinks, laundry, drinks)) {
            included.addRoomServiceRequest(BOOKING, service);
            bookings.addRoomServiceCharge(BOOKING, service.getPrice());
        }

        assertEquals(List.of(
                new ReservationExtra(4L, "Bebidas", new BigDecimal("4.50"), true),
                new ReservationExtra(5L, "Lavandaria", new BigDecimal("6.00"), true),
                new ReservationExtra(4L, "Bebidas", new BigDecimal("4.50"), true)),
                facade.listReservationExtras(BOOKING, ExtraType.ROOM_SERVICE, actor));
        assertEquals(List.of(), includedIds(ExtraType.ROOM_EXTRA));
        assertEquals(new BigDecimal("255.00"), facade.quoteReservationPrice(BOOKING, actor).total());
    }

    @Test
    @Tag("H4Y-214-AC-1")
    void onListExtras_throwAccessDenied_whenActorCannotManageReservations() {
        assertThrows(AccessDeniedException.class,
                () -> facade.listReservationExtras(BOOKING, ExtraType.ROOM_SERVICE, null));
    }

    @Test
    @Tag("H4Y-214-AC-1")
    void onEditExtras_throw_whenTypeIsRoomService() {
        assertThrows(IllegalArgumentException.class,
                () -> facade.addReservationExtra(BOOKING, FOOD, ExtraType.ROOM_SERVICE, actor));
        assertThrows(IllegalArgumentException.class,
                () -> facade.removeReservationExtra(BOOKING, FOOD, ExtraType.ROOM_SERVICE, true, actor));
    }

    private List<Long> includedIds(ExtraType type) {
        return facade.listReservationExtras(BOOKING, type, actor).stream()
                .map(ReservationExtra::extraPriceId).toList();
    }
}
