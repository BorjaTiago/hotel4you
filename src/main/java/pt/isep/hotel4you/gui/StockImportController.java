package pt.isep.hotel4you.gui;

import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.service.HotelFacade;

/**
 * Controller of the screen that loads a supplier stock file, XML or JSON (H4Y-127 manager,
 * H4Y-128 receptionist). The screen has no reading rule: the facade reads and checks the file.
 * The screen first shows a preview of the items. Only "Confirmar importação" saves them; "Cancelar"
 * saves nothing (UC-15, teacher feedback of 2026-10-30).
 */
public class StockImportController {

    private final HotelFacade facade;
    private String chosenFile;
    /** The preview that waits for the confirmation, or null. */
    private StockImport preview;
    /** The file that the preview was read from, or null. */
    private String previewFile;

    @FXML
    private Label fileLabel;

    @FXML
    private Label messageLabel;

    @FXML
    private Button confirmButton;

    @FXML
    private Button cancelButton;

    @FXML
    private TableView<StockMovement> resultTable;

    @FXML
    private TableColumn<StockMovement, String> nameColumn;

    @FXML
    private TableColumn<StockMovement, String> unitColumn;

    @FXML
    private TableColumn<StockMovement, String> quantityColumn;

    @FXML
    private TableColumn<StockMovement, String> priceColumn;

    @FXML
    private TableColumn<StockMovement, String> taxColumn;

    @FXML
    private TableColumn<StockMovement, String> stockColumn;

    /**
     * Creates the controller.
     *
     * @param facade the facade that imports the supplier file
     */
    public StockImportController(HotelFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        fileLabel.setText(chosenFileText(null));
        showPreviewButtons(false);
        nameColumn.setCellValueFactory(
                data -> new SimpleStringProperty(data.getValue().getItem().getName()));
        unitColumn.setCellValueFactory(
                data -> new SimpleStringProperty(data.getValue().getItem().getUnit().label()));
        quantityColumn.setCellValueFactory(
                data -> new SimpleStringProperty(String.valueOf(data.getValue().getQuantity())));
        priceColumn.setCellValueFactory(
                data -> new SimpleStringProperty(priceText(data.getValue().getUnitPrice())));
        taxColumn.setCellValueFactory(data -> new SimpleStringProperty(
                taxText(data.getValue().getTaxPercent(), data.getValue().getTaxLocation())));
        stockColumn.setCellValueFactory(data -> new SimpleStringProperty(
                String.valueOf(data.getValue().getItem().getStockQuantity())));
    }

    @FXML
    private void onChooseFileClicked() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Escolher ficheiro do fornecedor");
        chooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Ficheiros XML ou JSON", "*.xml", "*.json"),
                new FileChooser.ExtensionFilter("Todos os ficheiros", "*.*"));
        File file = chooser.showOpenDialog(fileLabel.getScene().getWindow());
        if (file != null) {
            clearPreview();
            chosenFile = file.getAbsolutePath();
            fileLabel.setText(chosenFileText(chosenFile));
            showMessage("", null);
        }
    }

    @FXML
    private void onImportClicked() {
        showMessage("", null);
        try {
            preview = facade.prepareImport(chosenFile, HotelApp.currentUser);
            previewFile = chosenFile;
            resultTable.getItems().setAll(preview.getMovements());
            stockColumn.setVisible(false);
            showPreviewButtons(true);
            showMessage(previewMessage(preview), "message-info");
        } catch (RuntimeException e) {
            clearPreview();
            showMessage(e.getMessage(), null);
        }
    }

    @FXML
    private void onConfirmClicked() {
        showMessage("", null);
        try {
            StockImport result = facade.confirmImport(
                    previewToConfirm(preview, previewFile, chosenFile), HotelApp.currentUser);
            clearPreview();
            resultTable.getItems().setAll(result.getMovements());
            stockColumn.setVisible(true);
            chosenFile = null;
            fileLabel.setText(chosenFileText(null));
            showMessage(resultMessage(result), "message-success");
        } catch (RuntimeException e) {
            showMessage(e.getMessage(), null);
        }
    }

    @FXML
    private void onCancelClicked() {
        clearPreview();
        showMessage("Importação cancelada. O stock não mudou.", "message-info");
    }

    private void clearPreview() {
        preview = null;
        previewFile = null;
        resultTable.getItems().clear();
        showPreviewButtons(false);
    }

    private void showPreviewButtons(boolean show) {
        confirmButton.setDisable(!show);
        cancelButton.setDisable(!show);
    }

    /**
     * Gives the preview that "Confirmar importação" can save. The preview is valid only for the
     * file that it was read from. When the user chooses another file after "Ler ficheiro", the
     * screen must not save the old file.
     *
     * @param preview the preview that waits for the confirmation, or null
     * @param previewFile the file that the preview was read from, or null
     * @param chosenFile the file that the screen shows now, or null
     * @return the preview, or null when no preview matches the chosen file
     */
    static StockImport previewToConfirm(StockImport preview, String previewFile,
            String chosenFile) {
        if (preview == null || previewFile == null || !previewFile.equals(chosenFile)) {
            return null;
        }
        return preview;
    }

    /**
     * Gives the text of the preview: the format, the supplier and the number of items, with the
     * question to confirm or cancel.
     *
     * @param preview the import that is not saved yet
     * @return the text for the screen
     */
    static String previewMessage(StockImport preview) {
        return "Ficheiro " + preview.getFileFormat().name() + " de " + preview.getSupplierName()
                + " lido: " + preview.getMovements().size() + " itens. "
                + "Confirme para guardar no stock ou cancele.";
    }

    /**
     * Gives the text after a load: the format, the supplier and how many items were accepted
     * and rejected. A valid file imports every item (Q-10), so no item is rejected.
     *
     * @param result the saved import
     * @return the text for the screen
     */
    static String resultMessage(StockImport result) {
        return "Importação concluída: ficheiro " + result.getFileFormat().name() + " de "
                + result.getSupplierName() + ". Itens aceites: " + result.getMovements().size()
                + ". Itens rejeitados: 0.";
    }

    /**
     * Gives the text that shows the chosen file.
     *
     * @param file the path of the chosen file, or null when no file is chosen
     * @return the text for the screen
     */
    static String chosenFileText(String file) {
        return file == null ? "Nenhum ficheiro escolhido." : "Ficheiro escolhido: " + file;
    }

    /**
     * Formats a unit price in EUR with four decimal places, or "-" when absent.
     *
     * @param unitPrice the unit price, or null
     * @return the text for the screen
     */
    static String priceText(BigDecimal unitPrice) {
        if (unitPrice == null) {
            return "-";
        }
        return String.format(Locale.forLanguageTag("pt-PT"), "%.4f €",
                unitPrice.setScale(4, RoundingMode.HALF_UP));
    }

    /**
     * Formats a VAT percentage with its optional location code, for example "20% (FR)", or "-".
     *
     * @param taxPercent the VAT percentage, or null
     * @param taxLocation the tax location code, or null
     * @return the text for the screen
     */
    static String taxText(BigDecimal taxPercent, String taxLocation) {
        if (taxPercent == null) {
            return "-";
        }
        String percent = taxPercent.stripTrailingZeros().toPlainString().replace('.', ',') + "%";
        if (taxLocation == null || taxLocation.isBlank()) {
            return percent;
        }
        return percent + " (" + taxLocation.trim() + ")";
    }

    /**
     * Shows a message. Without a style the message is an error (red).
     *
     * @param message the text
     * @param style "message-success", "message-info" or null for an error
     */
    private void showMessage(String message, String style) {
        messageLabel.setText(message);
        messageLabel.getStyleClass().removeAll("message-success", "message-info");
        if (style != null) {
            messageLabel.getStyleClass().add(style);
        }
    }
}
