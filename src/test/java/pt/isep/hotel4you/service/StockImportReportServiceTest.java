package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.data.InMemoryItemRepository;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.Receptionist;
import pt.isep.hotel4you.domain.RestaurantStaff;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockUnit;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.User;

/** Tests that the stock service gives the report of one supplier file import (H4Y-129). */
class StockImportReportServiceTest {

    private final User manager = new Manager(1L, "Rui Costa", "rui", "hash");

    private InMemoryItemRepository repository;
    private StockService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryItemRepository();
        service = new StockService(repository);
    }

    private StockImport saveDelivery(String supplier, String... items) {
        LocalDateTime now = LocalDateTime.of(2026, 11, 27, 10, 0);
        List<StockMovement> entries = java.util.Arrays.stream(items)
                .map(name -> new StockMovement(new StockItem(null, name, StockUnit.UNIT, 0),
                        MovementType.ENTRY, 5, null, now, manager))
                .toList();
        return repository.saveImport(
                new StockImport(null, supplier, now, StockFileFormat.XML, manager, entries));
    }

    @Test
    @Tag("H4Y-129-AC-1")
    @Tag("H4Y-129-AC-2")
    void onGetImport_returnAllImportedItems_whenImportExists() {
        saveDelivery("Outro fornecedor", "Sabonete");
        StockImport saved = saveDelivery("Têxteis do Norte", "Toalha", "Lençol", "Almofada");

        StockImport report = service.getImport(saved.getId(), manager);

        assertEquals(saved.getId(), report.getId());
        assertEquals("Têxteis do Norte", report.getSupplierName());
        assertEquals(List.of("Toalha", "Lençol", "Almofada"),
                report.getMovements().stream().map(m -> m.getItem().getName()).toList());
    }

    @Test
    @Tag("H4Y-129-AC-2")
    void onGetImport_returnImport_whenReceptionistAsks() {
        StockImport saved = saveDelivery("Têxteis do Norte", "Toalha");

        assertEquals(saved.getId(), service.getImport(saved.getId(),
                new Receptionist(2L, "Ana Silva", "ana", "hash")).getId());
    }

    @Test
    @Tag("H4Y-129-AC-3")
    void onGetImport_throwNotFound_whenNoImportHasId() {
        saveDelivery("Têxteis do Norte", "Toalha");

        StockImportNotFoundException error = assertThrows(StockImportNotFoundException.class,
                () -> service.getImport(404L, manager));

        assertEquals("A importação não existe.", error.getMessage());
    }

    @Test
    @Tag("H4Y-127-AC-4")
    void onGetImport_throwAccessDenied_whenUserIsRestaurantStaff() {
        StockImport saved = saveDelivery("Têxteis do Norte", "Toalha");

        AccessDeniedException error = assertThrows(AccessDeniedException.class,
                () -> service.getImport(saved.getId(),
                        new RestaurantStaff(3L, "João Lima", "joao", "hash")));

        assertEquals("Só a receção e o gestor podem importar ficheiros de stock.",
                error.getMessage());
    }

    @Test
    @Tag("H4Y-127-AC-4")
    void onGetImport_throwAccessDenied_whenNoUserIsLoggedIn() {
        assertThrows(AccessDeniedException.class, () -> service.getImport(1L, null));
    }
}
