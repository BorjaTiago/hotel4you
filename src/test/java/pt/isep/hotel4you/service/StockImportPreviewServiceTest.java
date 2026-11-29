package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pt.isep.hotel4you.data.InMemoryItemRepository;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.Receptionist;
import pt.isep.hotel4you.domain.RestaurantStaff;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.User;

/**
 * Tests the preview of a supplier file before the save (UC-15 steps 4 and 5, teacher feedback
 * of 2026-10-30): prepareImport checks the file and saves nothing, confirmImport saves the
 * reviewed items.
 */
class StockImportPreviewServiceTest {

    private final User manager = new Manager(1L, "Rui Costa", "rui", "hash");
    private final User receptionist = new Receptionist(2L, "Ana Silva", "ana", "hash");

    @TempDir
    Path folder;

    private InMemoryItemRepository repository;
    private StockService service;
    private StockItem towel;

    @BeforeEach
    void setUp() {
        repository = new InMemoryItemRepository();
        service = new StockService(repository);
        towel = repository.save(new StockItem(null, "Toalha", "unidade", 10));
    }

    private Path delivery(int towels) throws IOException {
        Path path = folder.resolve("entrega.xml");
        Files.writeString(path, """
                <delivery><supplier>Têxteis do Norte</supplier><items>
                  <item><name>Toalha</name><unit>unidade</unit><quantity>%d</quantity></item>
                  <item><name>Lençol</name><unit>unidade</unit><quantity>15</quantity></item>
                </items></delivery>
                """.formatted(towels), StandardCharsets.UTF_8);
        return path;
    }

    private int stockOf(StockItem item) {
        return repository.findById(item.getId()).orElseThrow().getStockQuantity();
    }

    private void assertNothingSaved() {
        assertEquals(10, stockOf(towel));
        assertTrue(repository.findByName("Lençol").isEmpty());
        assertTrue(repository.findImports().isEmpty());
        assertTrue(repository.movements().isEmpty());
    }

    @Test
    @Tag("H4Y-127-AC-8")
    @Tag("H4Y-128-AC-6")
    void onPrepareImport_returnUnsavedPreviewAndSaveNothing_whenFileIsValid() throws IOException {
        StockImport preview = service.prepareImport(delivery(40).toString(), receptionist);

        assertNull(preview.getId());
        assertEquals("Têxteis do Norte", preview.getSupplierName());
        assertEquals(StockFileFormat.XML, preview.getFileFormat());
        assertEquals(List.of("Toalha", "Lençol"),
                preview.getMovements().stream().map(m -> m.getItem().getName()).toList());
        assertEquals(List.of(40, 15),
                preview.getMovements().stream().map(StockMovement::getQuantity).toList());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-127-AC-8")
    @Tag("H4Y-128-AC-6")
    void onPrepareImport_showCatalogueUnit_whenItemIsInCatalogue() throws IOException {
        Path path = folder.resolve("entrega.xml");
        Files.writeString(path, """
                <delivery><supplier>Têxteis do Norte</supplier><items>
                  <item><name>toalha</name><unit>caixa</unit><quantity>4</quantity></item>
                  <item><name>Lençol</name><unit>caixa</unit><quantity>15</quantity></item>
                </items></delivery>
                """, StandardCharsets.UTF_8);

        StockImport preview = service.prepareImport(path.toString(), manager);

        assertEquals(List.of("unidade", "caixa"),
                preview.getMovements().stream().map(m -> m.getItem().getUnit()).toList());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-127-AC-1")
    @Tag("H4Y-127-AC-2")
    void onConfirmImport_saveReviewedItems_whenUserConfirmsPreview() throws IOException {
        StockImport preview = service.prepareImport(delivery(40).toString(), manager);

        StockImport saved = service.confirmImport(preview, manager);

        assertNotNull(saved.getId());
        assertEquals(50, stockOf(towel));
        assertEquals(15, repository.findByName("Lençol").orElseThrow().getStockQuantity());
        assertEquals(1, repository.findImports().size());
    }

    @Test
    @Tag("H4Y-127-AC-8")
    @Tag("H4Y-128-AC-6")
    void onConfirmImport_saveReviewedQuantities_whenFileChangesAfterPreview() throws IOException {
        Path file = delivery(40);
        StockImport preview = service.prepareImport(file.toString(), manager);
        delivery(999);

        service.confirmImport(preview, manager);

        assertEquals(50, stockOf(towel));
    }

    @Test
    @Tag("H4Y-128-AC-1")
    void onConfirmImport_saveConfirmingUserAndTimeOfConfirm_whenReceptionistConfirms()
            throws IOException {
        StockImport preview = service.prepareImport(delivery(40).toString(), receptionist);
        LocalDateTime before = LocalDateTime.now().withNano(0);

        StockImport saved = service.confirmImport(preview, receptionist);

        assertEquals(receptionist, saved.getUser());
        assertTrue(!saved.getImportedAt().isBefore(before));
        assertTrue(saved.getMovements().stream()
                .allMatch(m -> m.getUser() == receptionist && m.getType() == MovementType.ENTRY
                        && m.getDateTime().equals(saved.getImportedAt())));
    }

    @Test
    @Tag("H4Y-127-AC-4")
    void onPrepareImport_throwAccessDenied_whenUserIsRestaurantStaff() throws IOException {
        String file = delivery(40).toString();

        assertThrows(AccessDeniedException.class, () -> service.prepareImport(file,
                new RestaurantStaff(3L, "João Lima", "joao", "hash")));
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-127-AC-4")
    void onConfirmImport_throwAccessDeniedAndSaveNothing_whenRestaurantStaffConfirms()
            throws IOException {
        StockImport preview = service.prepareImport(delivery(40).toString(), manager);

        assertThrows(AccessDeniedException.class, () -> service.confirmImport(preview,
                new RestaurantStaff(3L, "João Lima", "joao", "hash")));
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-127-AC-3")
    void onConfirmImport_throw_whenNoFileWasLoaded() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.confirmImport(null, manager));

        assertEquals("Carregue um ficheiro antes de confirmar.", error.getMessage());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-127-AC-3")
    void onConfirmImport_throwAndSaveOnce_whenPreviewIsConfirmedTwice() throws IOException {
        StockImport saved = service.confirmImport(
                service.prepareImport(delivery(40).toString(), manager), manager);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.confirmImport(saved, manager));

        assertEquals("Esta importação já foi guardada.", error.getMessage());
        assertEquals(50, stockOf(towel));
        assertEquals(1, repository.findImports().size());
    }

    @Test
    @Tag("H4Y-127-AC-3")
    void onConfirmImport_throwAndSaveNothing_whenPreviewDataIsNotValid() {
        LocalDateTime now = LocalDateTime.now();
        StockImport bad = new StockImport(null, "Têxteis do Norte", now, StockFileFormat.XML,
                manager, List.of(new StockMovement(new StockItem(null, "Toalha", "unidade", 0),
                        MovementType.ENTRY, 0, null, now, manager)));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.confirmImport(bad, manager));

        assertEquals("A quantidade do item 1 tem de ser maior que zero.", error.getMessage());
        assertNothingSaved();
    }

    @Test
    @Tag("H4Y-127-AC-3")
    void onConfirmImport_throwAndSaveNothing_whenPreviewHasNoItems() {
        StockImport empty = new StockImport(null, "Têxteis do Norte", LocalDateTime.now(),
                StockFileFormat.XML, manager, List.of());

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.confirmImport(empty, manager));

        assertEquals("O ficheiro não tem itens.", error.getMessage());
        assertNothingSaved();
    }
}
