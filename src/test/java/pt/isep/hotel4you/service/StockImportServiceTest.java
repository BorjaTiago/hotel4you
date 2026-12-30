package pt.isep.hotel4you.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static pt.isep.hotel4you.utils.OrderTestFixtures.JSON_PARTY_ID;
import static pt.isep.hotel4you.utils.OrderTestFixtures.XML_ITEM_CODE;
import static pt.isep.hotel4you.utils.OrderTestFixtures.XML_PARTY_ID;
import static pt.isep.hotel4you.utils.OrderTestFixtures.cateringJson;
import static pt.isep.hotel4you.utils.OrderTestFixtures.jsonLine;
import static pt.isep.hotel4you.utils.OrderTestFixtures.orderJson;
import static pt.isep.hotel4you.utils.OrderTestFixtures.orderXml;
import static pt.isep.hotel4you.utils.OrderTestFixtures.orderXmlFor;
import static pt.isep.hotel4you.utils.OrderTestFixtures.productHeroXml;
import static pt.isep.hotel4you.utils.OrderTestFixtures.xmlLine;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import pt.isep.hotel4you.data.InMemoryItemRepository;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.Receptionist;
import pt.isep.hotel4you.domain.RestaurantStaff;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.StockUnit;
import pt.isep.hotel4you.domain.User;

/** Tests that hotel staff can import a supplier Order file into the stock and read the imports. */
class StockImportServiceTest {

    private static final String DENIED = "Só a receção e o gestor podem importar ficheiros de stock.";
    private static final String UNSUPPORTED = "Formato do ficheiro não suportado. "
            + "Use o formato Order (Header, SupplierParty, Line).";
    private static final String TOWEL = "Toalha de banho 400g cinza";
    private static final String CROISSANT = "Croissant Brioche délifrance";
    private static final String BREAD = "Pão Campagne Francês";
    private static final String OTHER_PARTY = "99PT999";

    @TempDir
    Path folder;

    private InMemoryItemRepository repository;
    private StockService service;

    @BeforeEach
    void setUp() {
        repository = new InMemoryItemRepository();
        service = new StockService(repository);
    }

    private static User manager() {
        return new Manager(1L, "Rui Costa", "rui", "hash");
    }

    private static User receptionist() {
        return new Receptionist(2L, "Ana Silva", "ana", "hash");
    }

    private String file(String name, String content) throws IOException {
        Path path = folder.resolve(name);
        Files.writeString(path, content, StandardCharsets.UTF_8);
        return path.toString();
    }

    private StockImport importXml(String content) throws IOException {
        return service.importStock(file("pedido.xml", content), manager());
    }

    private StockImport importJson(String content) throws IOException {
        return service.importStock(file("pedido.json", content), manager());
    }

    private StockItem seed(String name, int stock) {
        return repository.save(new StockItem(null, name, StockUnit.UNIT, stock));
    }

    private int stockOf(StockItem item) {
        return repository.findById(item.getId()).orElseThrow().getStockQuantity();
    }

    private int stockOf(String name) {
        return repository.findByName(name).orElseThrow().getStockQuantity();
    }

    private void assertNothingChanged(int items) {
        assertEquals(items, repository.count());
        assertTrue(repository.movements().isEmpty());
        assertTrue(repository.findImports().isEmpty());
        assertEquals(0, repository.linkCount());
    }

    // ---- AC-1 to AC-6: the Order is imported ----

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_addUnitCountToStock_whenProductHeroLineIsInBox() throws IOException {
        StockItem towel = seed(TOWEL, 10);

        StockImport result = importXml(productHeroXml());

        assertEquals(510, stockOf(towel));
        assertEquals(1, repository.count());
        assertEquals(1, result.getMovements().size());
        assertEquals(500, result.getMovements().get(0).getQuantity());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_saveSupplierAndLink_whenProductHeroFileIsImported() throws IOException {
        StockItem towel = seed(TOWEL, 10);

        StockImport result = importXml(productHeroXml());

        assertNotNull(result.getId());
        assertEquals("ProductHero", result.getSupplierName());
        assertEquals(XML_PARTY_ID, result.getSupplierPartyId());
        assertEquals(StockFileFormat.XML, result.getFileFormat());
        assertEquals(XML_ITEM_CODE, result.getMovements().get(0).getSupplierItemCode());
        assertEquals(towel.getId(), repository.findBySupplierItem(XML_PARTY_ID, XML_ITEM_CODE)
                .orElseThrow().getId());
        assertEquals(1, repository.linkCount());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_createItemWithUnit_whenProductHeroItemIsNotInCatalogue() throws IOException {
        importXml(productHeroXml());

        StockItem created = repository.findByName(TOWEL).orElseThrow();
        assertEquals(StockUnit.UNIT, created.getUnit());
        assertEquals(500, created.getStockQuantity());
        assertEquals(created.getId(), repository.findBySupplierItem(XML_PARTY_ID, XML_ITEM_CODE)
                .orElseThrow().getId());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_addEntryMovementWithUserAndTime_whenFileIsValid() throws IOException {
        LocalDateTime before = LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
        User user = manager();

        StockImport result = service.importStock(file("pedido.xml", productHeroXml()), user);

        StockMovement movement = result.getMovements().get(0);
        assertEquals(MovementType.ENTRY, movement.getType());
        assertNull(movement.getExitReason());
        assertSame(user, movement.getUser());
        assertEquals(result.getImportedAt(), movement.getDateTime());
        assertTrue(!result.getImportedAt().isBefore(before));
        assertEquals(0, result.getImportedAt().getNano());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_addEntry_whenReceptionistLoadsFile() throws IOException {
        StockItem towel = seed(TOWEL, 10);

        service.importStock(file("pedido.xml", productHeroXml()), receptionist());

        assertEquals(510, stockOf(towel));
    }

    @Test
    @Tag("H4Y-195-AC-2")
    void onImportStock_addQuantityToStock_whenCateringLineHasTwentyPercentVat() throws IOException {
        StockItem croissant = seed(CROISSANT, 5);

        StockImport result = importJson(cateringJson());

        assertEquals(10005, stockOf(croissant));
        assertEquals(StockFileFormat.JSON, result.getFileFormat());
        assertEquals("L'industrie Alimentaire", result.getSupplierName());
        assertEquals(JSON_PARTY_ID, result.getSupplierPartyId());
        assertEquals(3, result.getMovements().size());
        assertEquals(10000, result.getMovements().get(0).getQuantity());
        assertEquals(croissant.getId(), repository.findBySupplierItem(JSON_PARTY_ID, "63279196")
                .orElseThrow().getId());
    }

    @Test
    @Tag("H4Y-195-AC-3")
    void onImportStock_createOneItemAndBothLinks_whenTwoCodesShareOneDescription()
            throws IOException {
        importJson(cateringJson());

        assertEquals(2, repository.count());
        StockItem bread = repository.findByName(BREAD).orElseThrow();
        assertEquals(200, bread.getStockQuantity());
        assertEquals(bread.getId(), repository.findBySupplierItem(JSON_PARTY_ID, "13576129")
                .orElseThrow().getId());
        assertEquals(bread.getId(), repository.findBySupplierItem(JSON_PARTY_ID, "659985100")
                .orElseThrow().getId());
        assertEquals(3, repository.linkCount());
    }

    @Test
    @Tag("H4Y-195-AC-4")
    void onImportStock_useLinkedItem_whenSupplierCodeIsKnownWithOtherDescription()
            throws IOException {
        importXml(orderXml(xmlLine(1, XML_ITEM_CODE, "Toalha de banho", "Unit", "10", null,
                "2.51", "EUR", "23")));
        StockItem linked = repository.findByName("Toalha de banho").orElseThrow();

        StockImport result = importXml(productHeroXml());

        assertEquals(1, repository.count());
        assertEquals(510, stockOf(linked));
        assertEquals(1, repository.linkCount());
        assertEquals(linked.getId(), result.getMovements().get(0).getItem().getId());
        assertTrue(repository.findByName(TOWEL).isEmpty());
    }

    @Test
    @Tag("H4Y-195-AC-5")
    void onImportStock_shareItemAndLinkSecondSupplier_whenDescriptionMatchesOtherCase()
            throws IOException {
        importJson(orderJson(jsonLine(1, "13576129", BREAD, "Unit", "100", null, "2.12", "EUR",
                "20")));
        StockItem bread = repository.findByName(BREAD).orElseThrow();
        String other = orderXmlFor(OTHER_PARTY, "Padaria Sul", xmlLine(1, "B-77",
                "pão campagne francês", "Unit", "40", null, "2.00", "EUR", "23"));

        importXml(other);

        assertEquals(1, repository.count());
        assertEquals(140, stockOf(bread));
        assertEquals(bread.getId(), repository.findBySupplierItem(JSON_PARTY_ID, "13576129")
                .orElseThrow().getId());
        assertEquals(bread.getId(), repository.findBySupplierItem(OTHER_PARTY, "B-77")
                .orElseThrow().getId());
        assertEquals(2, repository.linkCount());
    }

    @Test
    @Tag("H4Y-195-AC-6")
    void onImportStock_sumQuantitiesAndKeepTwoMovements_whenItemAppearsTwiceInFile()
            throws IOException {
        StockImport result = importXml(orderXml(
                xmlLine(1, "Unit", "100", null, "2.51", "EUR", "23"),
                xmlLine(2, "Unit", "50", null, "2.51", "EUR", "23")));

        assertEquals(1, repository.count());
        assertEquals(150, stockOf("Toalha de banho"));
        assertEquals(2, result.getMovements().size());
        assertEquals(2, repository.movements().size());
        assertEquals(List.of(100, 50),
                result.getMovements().stream().map(StockMovement::getQuantity).toList());
        assertEquals(1, repository.linkCount());
    }

    // ---- AC-7 to AC-12: the whole file is refused ----

    private void assertRefused(String name, String content, String message) throws IOException {
        StockItem towel = seed("Toalha", 10);
        String path = file(name, content);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals(message, error.getMessage());
        assertEquals(10, stockOf(towel));
        assertNothingChanged(1);
    }

    static Stream<Arguments> missingPrice() {
        return Stream.of(
                Arguments.of("pedido.xml", orderXml(xmlLine(1),
                        xmlLine(2, "Unit", "10", null, null, "EUR", "23"))),
                Arguments.of("pedido.json", orderJson(jsonLine(1),
                        jsonLine(2, "Unit", "10", null, null, "EUR", "20"))));
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-8")
    @MethodSource("missingPrice")
    void onImportStock_throwAndKeepStock_whenPricePerUnitIsMissing(String name, String content)
            throws IOException {
        assertRefused(name, content, "Campo em falta na linha 2: PricePerUnit.");
    }

    static Stream<Arguments> zeroQuantity() {
        return Stream.of(
                Arguments.of("pedido.xml",
                        orderXml(xmlLine(1, "Unit", "0", null, "2.51", "EUR", "23"))),
                Arguments.of("pedido.json",
                        orderJson(jsonLine(1, "Unit", "0", null, "0.25", "EUR", "20"))));
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-9")
    @MethodSource("zeroQuantity")
    void onImportStock_throwAndKeepStock_whenQuantityIsZero(String name, String content)
            throws IOException {
        assertRefused(name, content, "A quantidade da linha 1 tem de ser maior que zero.");
    }

    static Stream<Arguments> malformedQuantity() {
        return Stream.of(
                Arguments.of("pedido.xml", orderXml(xmlLine(1),
                        xmlLine(2, "Unit", "dez", null, "2.51", "EUR", "23"))),
                Arguments.of("pedido.json", orderJson(jsonLine(1),
                        jsonLine(2, "Unit", "\"dez\"", null, "0.25", "EUR", "20"))));
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-10")
    @MethodSource("malformedQuantity")
    void onImportStock_throwAndKeepStock_whenQuantityIsMalformed(String name, String content)
            throws IOException {
        assertRefused(name, content, "A quantidade da linha 2 não é um número válido.");
    }

    static Stream<Arguments> boxWithoutCount() {
        return Stream.of(
                Arguments.of("pedido.xml",
                        orderXml(xmlLine(1, "Box", "50", null, "2.51", "EUR", "23"))),
                Arguments.of("pedido.json",
                        orderJson(jsonLine(1, "Box", "50", null, "0.25", "EUR", "20"))));
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-11")
    @MethodSource("boxWithoutCount")
    void onImportStock_throwAndKeepStock_whenBoxHasNoUnitCount(String name, String content)
            throws IOException {
        assertRefused(name, content, "A linha 1 tem unidade Box sem contagem em Unit.");
    }

    static Stream<Arguments> dollarCurrency() {
        return Stream.of(
                Arguments.of("pedido.xml",
                        orderXml(xmlLine(1, "Unit", "10", null, "2.51", "USD", "23"))),
                Arguments.of("pedido.json",
                        orderJson(jsonLine(1, "Unit", "10", null, "0.25", "USD", "20"))));
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-12")
    @MethodSource("dollarCurrency")
    void onImportStock_throwAndKeepStock_whenCurrencyIsNotEur(String name, String content)
            throws IOException {
        assertRefused(name, content, "A moeda da linha 1 tem de ser EUR.");
    }

    @Test
    @Tag("H4Y-195-AC-9")
    void onImportStock_refuseWholeFile_whenOnlyTheSecondLineIsInvalid() throws IOException {
        assertRefused("pedido.xml", orderXml(xmlLine(1),
                xmlLine(2, "Unit", "-4", null, "2.51", "EUR", "23")),
                "A quantidade da linha 2 tem de ser maior que zero.");
    }

    // ---- file, permission and save errors ----

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_throwAndKeepStock_whenFileIsNotValidXml() throws IOException {
        assertRefused("pedido.xml", "<Order><Header>", "O ficheiro XML não é válido.");
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_throwAndKeepStock_whenFileIsNotValidJson() throws IOException {
        assertRefused("pedido.json", "{\"Order\": {", "O ficheiro JSON não é válido.");
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_throwAndKeepStock_whenJsonContentHasXmlExtension() throws IOException {
        assertRefused("pedido.xml", cateringJson(), "O ficheiro XML não é válido.");
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_throwAndKeepStock_whenExtensionIsNotXmlOrJson() throws IOException {
        assertRefused("pedido.txt", productHeroXml(), "O ficheiro tem de ser XML ou JSON.");
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_throwAndKeepStock_whenFileDoesNotExist() {
        String path = folder.resolve("falta.xml").toString();

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("Não foi possível ler o ficheiro.", error.getMessage());
        assertNothingChanged(0);
    }

    @ParameterizedTest
    @Tag("H4Y-195-AC-1")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void onImportStock_throw_whenNoFileIsChosen(String path) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("Escolha um ficheiro.", error.getMessage());
        assertNothingChanged(0);
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_refuseWholeFile_whenSupplierNameIsTooLong() throws IOException {
        assertRefused("pedido.xml", orderXmlFor(XML_PARTY_ID, "f".repeat(101), xmlLine(1)),
                "Campo fornecedor: máximo de 100 caracteres.");
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_refuseWholeFile_whenItemNameIsTooLong() throws IOException {
        assertRefused("pedido.xml", orderXml(xmlLine(1),
                xmlLine(2, XML_ITEM_CODE, "n".repeat(101), "Unit", "1", null, "2.51", "EUR", "23")),
                "Campo nome do item 2: máximo de 100 caracteres.");
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_throwAndKeepStock_whenUserIsRestaurantStaff() throws IOException {
        String path = file("pedido.xml", productHeroXml());
        User staff = new RestaurantStaff(3L, "João Lima", "joao", "hash");

        AccessDeniedException error = assertThrows(AccessDeniedException.class,
                () -> service.importStock(path, staff));

        assertEquals(DENIED, error.getMessage());
        assertNothingChanged(0);
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_throwAndKeepStock_whenNoUserIsLoggedIn() throws IOException {
        String path = file("pedido.xml", productHeroXml());

        assertThrows(AccessDeniedException.class, () -> service.importStock(path, null));
        assertNothingChanged(0);
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onImportStock_throwAndKeepStock_whenSaveFails() throws IOException {
        String path = file("pedido.xml", productHeroXml());
        repository.failNextImport();

        assertThrows(IllegalStateException.class, () -> service.importStock(path, manager()));
        assertNothingChanged(0);
    }

    // ---- reports ----

    @Test
    @Tag("H4Y-195-AC-1")
    void onListImports_returnImportsNewestFirstWithItems_whenTwoFilesWereImported()
            throws IOException {
        StockImport first = importXml(productHeroXml());
        StockImport last = service.importStock(file("segunda.json", cateringJson()), receptionist());

        List<StockImport> imports = service.listImports(manager());

        assertEquals(List.of(last.getId(), first.getId()),
                imports.stream().map(StockImport::getId).toList());
        StockImport found = imports.get(1);
        assertEquals("ProductHero", found.getSupplierName());
        assertEquals(List.of(TOWEL),
                found.getMovements().stream().map(m -> m.getItem().getName()).toList());
        assertEquals(List.of(500),
                found.getMovements().stream().map(StockMovement::getQuantity).toList());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onListImports_returnEmpty_whenNothingWasImported() {
        assertTrue(service.listImports(receptionist()).isEmpty());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onListImports_throw_whenUserIsRestaurantStaff() {
        User staff = new RestaurantStaff(3L, "João Lima", "joao", "hash");

        AccessDeniedException error = assertThrows(AccessDeniedException.class,
                () -> service.listImports(staff));

        assertEquals(DENIED, error.getMessage());
    }

    @Test
    @Tag("H4Y-195-AC-1")
    void onGetMovements_throw_whenListIsChanged() throws IOException {
        StockImport result = importXml(productHeroXml());

        assertThrows(UnsupportedOperationException.class, () -> result.getMovements().clear());
    }

    // ---- stock units (H4Y-196) ----

    @Test
    @Tag("H4Y-196-AC-1")
    void onImportStock_addKilograms_whenItemExistsInKilograms() throws IOException {
        StockItem flour = repository.save(new StockItem(null, "Farinha", StockUnit.KILOGRAM, 10));
        String xml = orderXml(xmlLine(1, "F-01", "Farinha", "Kilogram", "25", null, "1.20",
                "EUR", "6"));

        StockImport saved = importXml(xml);

        assertEquals(35, stockOf(flour));
        assertEquals(StockUnit.KILOGRAM, saved.getMovements().get(0).getItem().getUnit());
    }

    @Test
    @Tag("H4Y-196-AC-1")
    void onImportStock_createItemInKilograms_whenNewItemLineUsesKilogram() throws IOException {
        String json = orderJson(jsonLine(1, "F-01", "Farinha", "Kilogram", "25", null, "1.20",
                "EUR", "6"));

        StockImport saved = importJson(json);

        assertEquals(25, stockOf("Farinha"));
        assertEquals(StockUnit.KILOGRAM, repository.findByName("Farinha").orElseThrow().getUnit());
        assertEquals(StockUnit.KILOGRAM, saved.getMovements().get(0).getItem().getUnit());
    }

    @Test
    @Tag("H4Y-196-AC-3")
    void onImportStock_refuseFileAndKeepStock_whenKnownItemHasDifferentUnit() throws IOException {
        StockItem towel = repository.save(new StockItem(null, TOWEL, StockUnit.UNIT, 10));
        String xml = orderXml(
                xmlLine(1, "F-01", "Farinha", "Kilogram", "25", null, "1.20", "EUR", "6"),
                xmlLine(2, XML_ITEM_CODE, TOWEL, "Kilogram", "5", null, "2.51", "EUR", "23"));
        String path = file("conflito-catalogo.xml", xml);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("A unidade da linha 2 não é a unidade do item " + TOWEL + ".",
                error.getMessage());
        assertEquals(10, stockOf(towel));
        assertNothingChanged(1);
    }

    @Test
    @Tag("H4Y-196-AC-3")
    void onImportStock_refuseFileAndKeepStock_whenLinkedItemHasDifferentUnit() throws IOException {
        importXml(productHeroXml());
        int stockBefore = stockOf(TOWEL);
        int movementsBefore = repository.movements().size();
        String xml = orderXml(
                xmlLine(1, "F-01", "Farinha", "Kilogram", "25", null, "1.20", "EUR", "6"),
                xmlLine(2, XML_ITEM_CODE, "Outro nome no fornecedor", "Kilogram", "5", null,
                        "2.51", "EUR", "23"));
        String path = file("conflito-vinculo.xml", xml);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("A unidade da linha 2 não é a unidade do item " + TOWEL + ".",
                error.getMessage());
        assertEquals(stockBefore, stockOf(TOWEL));
        assertEquals(movementsBefore, repository.movements().size());
    }

    @Test
    @Tag("H4Y-196-AC-3")
    void onSaveImport_refuseAndKeepStockAndMovements_whenConcurrentImportCreatesItemWithDifferentUnit()
            throws IOException {
        String kgPath = file("farinha-kg.xml", orderXml(
                xmlLine(1, "F-01", "Farinha", "Kilogram", "5", null, "1.20", "EUR", "6")));
        StockImport kgPreview = service.prepareImport(kgPath, manager());

        importXml(orderXml(
                xmlLine(1, "F-01", "Farinha", "Unit", "10", null, "1.20", "EUR", "6")));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> repository.saveImport(kgPreview));

        assertEquals("A unidade da linha 1 não é a unidade do item Farinha.", error.getMessage());
        StockItem flour = repository.findByName("Farinha").orElseThrow();
        assertEquals(StockUnit.UNIT, flour.getUnit());
        assertEquals(10, flour.getStockQuantity());
        assertEquals(1, repository.movements().size());
        assertEquals(1, repository.findImports().size());
    }

    @Test
    @Tag("H4Y-196-AC-4")
    void onImportStock_refuseFileAndKeepStock_whenSameNewItemHasDifferentUnitsInSameFile()
            throws IOException {
        String xml = orderXml(
                xmlLine(1, "N-01", "Sabonete", "Unit", "10", null, "1.00", "EUR", "23"),
                xmlLine(2, "N-01", "Sabonete", "Kilogram", "2", null, "5.00", "EUR", "23"));
        String path = file("conflito-ficheiro.xml", xml);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("O item aparece com unidades diferentes no ficheiro.", error.getMessage());
        assertNothingChanged(0);
    }

    @Test
    @Tag("H4Y-196-AC-4")
    void onImportStock_refuseFileAndKeepStock_whenSameNewItemNameHasDifferentUnitsWithOtherCode()
            throws IOException {
        String xml = orderXml(
                xmlLine(1, "N-01", "Sabonete", "Unit", "10", null, "1.00", "EUR", "23"),
                xmlLine(2, "N-02", "sabonete", "Kilogram", "2", null, "5.00", "EUR", "23"));
        String path = file("conflito-nome.xml", xml);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> service.importStock(path, manager()));

        assertEquals("O item aparece com unidades diferentes no ficheiro.", error.getMessage());
        assertNothingChanged(0);
    }
}
