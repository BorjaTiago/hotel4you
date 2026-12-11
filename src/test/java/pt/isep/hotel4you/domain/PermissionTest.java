package pt.isep.hotel4you.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Tests which roles may use each function. */
class PermissionTest {

    private static final String HASH =
            "$2a$12$abcdefghijklmnopqrstuuAbCdEfGhIjKlMnOpQrStUvWxYz01234";

    private static final User MANAGER = new Manager(1L, "Rui Costa", "rui", HASH);
    private static final User RECEPTIONIST = new Receptionist(2L, "Ana Silva", "ana", HASH);
    private static final User RESTAURANT_STAFF =
            new RestaurantStaff(3L, "Joao Lima", "joao", HASH);

    @ParameterizedTest
    @EnumSource(Role.class)
    @Tag("H4Y-93-AC-5")
    void onAllows_onlyManager_whenManagingExtraPrices(Role role) {
        User actor = new User(1L, "Utilizador", "user", "hash", role) { };
        assertEquals(role == Role.MANAGER,
                Permission.MANAGE_EXTRA_PRICES.allows(actor));
    }

    @Test
    @Tag("H4Y-23-AC-2")
    void onAllows_returnFalse_whenReceptionistManagesStaff() {
        assertFalse(Permission.MANAGE_STAFF.allows(RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-28-AC-1")
    void onAllows_returnFalse_whenReceptionistManagesFloors() {
        assertFalse(Permission.MANAGE_FLOORS.allows(RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-25-AC-1")
    void onAllows_returnFalse_whenReceptionistManagesRooms() {
        assertFalse(Permission.MANAGE_ROOMS.allows(RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-26-AC-4")
    void onAllows_returnFalse_whenReceptionistManagesPrices() {
        assertFalse(Permission.MANAGE_PRICES.allows(RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-52-AC-8")
    void onAllows_returnTrue_whenReceptionistManagesClients() {
        assertTrue(Permission.MANAGE_CLIENTS.allows(RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-50-AC-1")
    void onAllows_returnTrue_whenReceptionistListsRooms() {
        assertTrue(Permission.LIST_ROOMS.allows(RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-51-AC-4")
    void onAllows_returnFalse_whenReceptionistManagesStock() {
        assertFalse(Permission.MANAGE_STOCK.allows(RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-51-AC-4")
    void onAllows_returnFalse_whenRestaurantStaffManagesStock() {
        assertFalse(Permission.MANAGE_STOCK.allows(RESTAURANT_STAFF));
    }

    @Test
    @Tag("H4Y-51-AC-4")
    void onAllows_returnFalse_whenNullManagesStock() {
        assertFalse(Permission.MANAGE_STOCK.allows(null));
    }

    @Test
    @Tag("H4Y-51-AC-1")
    void onAllows_returnTrue_whenManagerManagesStock() {
        assertTrue(Permission.MANAGE_STOCK.allows(MANAGER));
    }

    @Test
    @Tag("H4Y-52-AC-8")
    void onAllows_returnTrue_whenManagerManagesClients() {
        assertTrue(Permission.MANAGE_CLIENTS.allows(MANAGER));
    }

    @Test
    @Tag("H4Y-52-AC-8")
    void onAllows_returnFalse_whenRestaurantStaffManagesClients() {
        assertFalse(Permission.MANAGE_CLIENTS.allows(RESTAURANT_STAFF));
    }

    @Test
    @Tag("H4Y-52-AC-8")
    void onAllows_returnFalse_whenNullManagesClients() {
        assertFalse(Permission.MANAGE_CLIENTS.allows(null));
    }

    @Test
    @Tag("H4Y-56-AC-1")
    void onAllows_returnTrue_whenReceptionistManagesReservations() {
        assertTrue(Permission.MANAGE_RESERVATIONS.allows(RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-57-AC-4")
    void onAllows_returnFalse_whenReceptionistDeletesReservations() {
        assertFalse(Permission.DELETE_RESERVATIONS.allows(RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-57-AC-4")
    void onAllows_returnTrue_whenManagerDeletesReservations() {
        assertTrue(Permission.DELETE_RESERVATIONS.allows(MANAGER));
    }

    @Test
    @Tag("H4Y-110-AC-4")
    void onAllows_returnTrue_whenReceptionistRegistersRoomService() {
        assertTrue(Permission.REGISTER_ROOM_SERVICE.allows(RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-110-AC-4")
    void onAllows_returnFalse_whenRestaurantStaffRegistersRoomService() {
        assertFalse(Permission.REGISTER_ROOM_SERVICE.allows(RESTAURANT_STAFF));
    }

    @Test
    @Tag("H4Y-111-AC-1")
    void onAllows_returnTrue_whenReceptionistRegistersFeedback() {
        assertTrue(Permission.REGISTER_FEEDBACK.allows(RECEPTIONIST));
    }

    @Test
    @Tag("H4Y-111-AC-4")
    void onAllows_returnFalse_whenRestaurantStaffRegistersFeedback() {
        assertFalse(Permission.REGISTER_FEEDBACK.allows(RESTAURANT_STAFF));
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @Tag("H4Y-125-AC-1")
    void onAllows_onlyReceptionistAndManager_whenImportingStock(Role role) {
        boolean expected = role == Role.RECEPTIONIST || role == Role.MANAGER;

        User actor = new User(1L, "Utilizador", "user", "hash", role) { };

        assertEquals(expected, Permission.IMPORT_STOCK.allows(actor));
    }

    @ParameterizedTest
    @EnumSource(Role.class)
    @Tag("H4Y-131-AC-3")
    void onAllows_onlyManager_whenViewingFeedback(Role role) {
        User actor = new User(1L, "Utilizador", "user", "hash", role) { };
        assertEquals(role == Role.MANAGER, Permission.VIEW_FEEDBACK.allows(actor));
    }

    @ParameterizedTest
    @EnumSource(Permission.class)
    @Tag("H4Y-23-AC-1")
    void onAllows_returnTrue_whenActorIsManager(Permission permission) {
        assertTrue(permission.allows(MANAGER));
    }

    @ParameterizedTest
    @EnumSource(Permission.class)
    @Tag("H4Y-23-AC-1")
    void onAllows_returnFalse_whenActorIsRestaurantStaff(Permission permission) {
        assertFalse(permission.allows(RESTAURANT_STAFF));
    }

    @ParameterizedTest
    @EnumSource(Permission.class)
    @Tag("H4Y-23-AC-3")
    void onAllows_returnFalse_whenActorIsNull(Permission permission) {
        assertFalse(permission.allows(null));
    }
}
