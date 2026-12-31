package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import pt.isep.hotel4you.domain.Manager;
import pt.isep.hotel4you.domain.MovementType;
import pt.isep.hotel4you.domain.StockFileFormat;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockItem;
import pt.isep.hotel4you.domain.StockUnit;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.domain.User;

/** Tests the texts of the screen that loads a supplier stock file (H4Y-127, H4Y-128). */
class StockImportControllerTest {

    private static final User MANAGER = new Manager(1L, "Rui Costa", "rui", "hash");
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 27, 10, 5);

    private static StockMovement entry(String name, int quantity) {
        return new StockMovement(new StockItem(1L, name, StockUnit.UNIT, quantity),
                MovementType.ENTRY, quantity, null, NOW, MANAGER);
    }

    private static StockImport delivery(StockFileFormat format, StockMovement... entries) {
        return new StockImport(7L, "Têxteis do Norte", NOW, format, MANAGER, List.of(entries));
    }

    @Test
    @Tag("H4Y-127-AC-1")
    @Tag("H4Y-127-AC-7")
    @Tag("H4Y-128-AC-5")
    void onResultMessage_showAcceptedAndRejectedCounts_whenXmlFileIsImported() {
        StockImport result = delivery(StockFileFormat.XML, entry("Toalha", 40), entry("Lençol", 15));

        assertEquals("Importação concluída: ficheiro XML de Têxteis do Norte. "
                + "Itens aceites: 2. Itens rejeitados: 0.", StockImportController.resultMessage(result));
    }

    @Test
    @Tag("H4Y-127-AC-5")
    void onResultMessage_showJsonFormat_whenJsonFileIsImported() {
        StockImport result = delivery(StockFileFormat.JSON, entry("Toalha", 7));

        assertEquals("Importação concluída: ficheiro JSON de Têxteis do Norte. "
                + "Itens aceites: 1. Itens rejeitados: 0.", StockImportController.resultMessage(result));
    }

    @Test
    @Tag("H4Y-127-AC-8")
    @Tag("H4Y-128-AC-6")
    void onPreviewMessage_askToConfirmOrCancel_whenFileIsRead() {
        StockImport preview = delivery(StockFileFormat.XML, entry("Toalha", 40), entry("Lençol", 15));

        assertEquals("Ficheiro XML de Têxteis do Norte lido: 2 itens. "
                + "Confirme para guardar no stock ou cancele.",
                StockImportController.previewMessage(preview));
    }

    @Test
    @Tag("H4Y-127-AC-7")
    void onChosenFileText_showFileName_whenFileIsChosen() {
        assertEquals("Ficheiro escolhido: /tmp/entrega.xml",
                StockImportController.chosenFileText("/tmp/entrega.xml"));
    }

    @Test
    @Tag("H4Y-127-AC-7")
    void onChosenFileText_askForFile_whenNoFileIsChosen() {
        assertEquals("Nenhum ficheiro escolhido.", StockImportController.chosenFileText(null));
    }

    @Test
    @Tag("H4Y-127-AC-8")
    @Tag("H4Y-128-AC-6")
    void onPreviewToConfirm_givePreview_whenChosenFileIsTheReadFile() {
        StockImport preview = delivery(StockFileFormat.XML, entry("Toalha", 40));

        assertSame(preview,
                StockImportController.previewToConfirm(preview, "/tmp/a.xml", "/tmp/a.xml"));
    }

    @Test
    @Tag("H4Y-127-AC-8")
    @Tag("H4Y-128-AC-6")
    void onPreviewToConfirm_giveNull_whenOtherFileIsChosenAfterRead() {
        StockImport preview = delivery(StockFileFormat.XML, entry("Toalha", 40));

        assertNull(StockImportController.previewToConfirm(preview, "/tmp/a.xml", "/tmp/b.xml"));
    }

    @Test
    @Tag("H4Y-127-AC-8")
    void onPreviewToConfirm_giveNull_whenNoFileIsRead() {
        assertNull(StockImportController.previewToConfirm(null, null, "/tmp/a.xml"));
    }

    @Test
    @Tag("H4Y-197-AC-1")
    @Tag("H4Y-197-AC-2")
    void onPriceAndTaxText_formatUnitPriceAndVatWithLocation_whenPresent() {
        assertEquals("0,2510 €", StockImportController.priceText(new java.math.BigDecimal("0.2510")));
        assertEquals("-", StockImportController.priceText(null));
        assertEquals("20% (FR)", StockImportController.taxText(new java.math.BigDecimal("20"), "FR"));
        assertEquals("23%", StockImportController.taxText(new java.math.BigDecimal("23.00"), null));
        assertEquals("-", StockImportController.taxText(null, null));
    }
}
