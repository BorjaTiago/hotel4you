package pt.isep.hotel4you.gui;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.service.HotelFacade;

/**
 * Controller of the screen with the supplier file import reports (H4Y-129). The user chooses
 * an import in the list. The screen reads its saved report and shows the imported items.
 */
public class StockImportReportController {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private final HotelFacade facade;

    @FXML
    private TableView<StockImport> importTable;

    @FXML
    private TableColumn<StockImport, String> dateColumn;

    @FXML
    private TableColumn<StockImport, String> supplierColumn;

    @FXML
    private TableColumn<StockImport, String> formatColumn;

    @FXML
    private TableColumn<StockImport, String> userColumn;

    @FXML
    private TableColumn<StockImport, String> countColumn;

    @FXML
    private Label summaryLabel;

    @FXML
    private TableView<StockMovement> itemTable;

    @FXML
    private TableColumn<StockMovement, String> nameColumn;

    @FXML
    private TableColumn<StockMovement, String> unitColumn;

    @FXML
    private TableColumn<StockMovement, String> quantityColumn;

    @FXML
    private Label messageLabel;

    /**
     * Creates the controller.
     *
     * @param facade the facade that reads the import reports
     */
    public StockImportReportController(HotelFacade facade) {
        this.facade = facade;
    }

    @FXML
    private void initialize() {
        dateColumn.setCellValueFactory(
                data -> new SimpleStringProperty(dateTimeText(data.getValue().getImportedAt())));
        supplierColumn.setCellValueFactory(
                data -> new SimpleStringProperty(data.getValue().getSupplierName()));
        formatColumn.setCellValueFactory(
                data -> new SimpleStringProperty(data.getValue().getFileFormat().name()));
        userColumn.setCellValueFactory(
                data -> new SimpleStringProperty(data.getValue().getUser().getName()));
        countColumn.setCellValueFactory(data -> new SimpleStringProperty(
                String.valueOf(data.getValue().getMovements().size())));
        nameColumn.setCellValueFactory(
                data -> new SimpleStringProperty(data.getValue().getItem().getName()));
        unitColumn.setCellValueFactory(
                data -> new SimpleStringProperty(data.getValue().getItem().getUnit()));
        quantityColumn.setCellValueFactory(
                data -> new SimpleStringProperty(String.valueOf(data.getValue().getQuantity())));
        importTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldImport, newImport) -> showReport(newImport));
        summaryLabel.setText(summaryText(null));
        loadImports();
    }

    @FXML
    private void onRefreshClicked() {
        loadImports();
    }

    private void loadImports() {
        messageLabel.setText("");
        try {
            importTable.getItems().setAll(facade.listImports(HotelApp.currentUser));
        } catch (RuntimeException e) {
            importTable.getItems().clear();
            messageLabel.setText(e.getMessage());
        }
    }

    /** Reads the saved report of the chosen import and shows its items. */
    private void showReport(StockImport chosen) {
        itemTable.getItems().clear();
        if (chosen == null) {
            summaryLabel.setText(summaryText(null));
            return;
        }
        try {
            StockImport report = facade.getImport(chosen.getId(), HotelApp.currentUser);
            itemTable.getItems().setAll(report.getMovements());
            summaryLabel.setText(summaryText(report));
            messageLabel.setText("");
        } catch (RuntimeException e) {
            summaryLabel.setText(summaryText(null));
            messageLabel.setText(e.getMessage());
        }
    }

    /**
     * Gives a date and time as day, month, year, hours and minutes, for example 27/11/2026 09:05.
     *
     * @param dateTime the date and time
     * @return the text for the screen
     */
    static String dateTimeText(LocalDateTime dateTime) {
        return dateTime.format(TIME_FORMAT);
    }

    /**
     * Gives the summary of a report: supplier, time, format, user, number of imported items
     * and the rejected items. A valid file imports every item (Q-10), so none is rejected.
     *
     * @param report the chosen import, or null when no import is chosen
     * @return the text for the screen
     */
    static String summaryText(StockImport report) {
        if (report == null) {
            return "Escolha uma importação na lista.";
        }
        return report.getSupplierName() + ", " + dateTimeText(report.getImportedAt())
                + ", ficheiro " + report.getFileFormat().name() + ", carregado por "
                + report.getUser().getName() + ". Itens importados: "
                + report.getMovements().size() + ". Não há itens rejeitados.";
    }
}
