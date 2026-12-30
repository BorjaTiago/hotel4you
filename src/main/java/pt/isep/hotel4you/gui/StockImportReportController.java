package pt.isep.hotel4you.gui;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import javafx.beans.property.SimpleStringProperty;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import pt.isep.hotel4you.domain.StockImport;
import pt.isep.hotel4you.domain.StockMovement;
import pt.isep.hotel4you.service.HotelFacade;
import pt.isep.hotel4you.service.ImportSupplier;

/**
 * Controller of the screen with the supplier file import reports (H4Y-129). The user chooses
 * an import in the list. The screen reads its saved report and shows the imported items.
 * A choice box filters the list by supplier, with "Todos" first (H4Y-203).
 */
public class StockImportReportController {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    /** The option of the supplier filter that shows the imports of all suppliers (H4Y-203). */
    static final ImportSupplier ALL = new ImportSupplier(null, "Todos");

    private final HotelFacade facade;

    /** True while the filter options are set, so the change does not load the imports twice. */
    private boolean loadingSuppliers;

    @FXML
    private ComboBox<ImportSupplier> supplierChoice;

    @FXML
    private TableView<StockImport> importTable;

    @FXML
    private TableColumn<StockImport, String> dateColumn;

    @FXML
    private TableColumn<StockImport, String> supplierColumn;

    @FXML
    private TableColumn<StockImport, String> orderColumn;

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
    private TableColumn<StockMovement, String> priceColumn;

    @FXML
    private TableColumn<StockMovement, String> taxColumn;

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
        supplierColumn.setCellValueFactory(data -> new SimpleStringProperty(
                supplierText(data.getValue(), importTable.getItems())));
        orderColumn.setCellValueFactory(
                data -> new SimpleStringProperty(orderText(data.getValue())));
        formatColumn.setCellValueFactory(
                data -> new SimpleStringProperty(data.getValue().getFileFormat().name()));
        userColumn.setCellValueFactory(
                data -> new SimpleStringProperty(data.getValue().getUser().getName()));
        countColumn.setCellValueFactory(data -> new SimpleStringProperty(
                String.valueOf(data.getValue().getMovements().size())));
        nameColumn.setCellValueFactory(
                data -> new SimpleStringProperty(data.getValue().getItem().getName()));
        unitColumn.setCellValueFactory(
                data -> new SimpleStringProperty(data.getValue().getItem().getUnit().label()));
        quantityColumn.setCellValueFactory(
                data -> new SimpleStringProperty(String.valueOf(data.getValue().getQuantity())));
        priceColumn.setCellValueFactory(data -> new SimpleStringProperty(
                StockImportController.priceText(data.getValue().getUnitPrice())));
        taxColumn.setCellValueFactory(data -> new SimpleStringProperty(
                StockImportController.taxText(data.getValue().getTaxPercent(),
                        data.getValue().getTaxLocation())));
        importTable.getSelectionModel().selectedItemProperty().addListener(
                (observable, oldImport, newImport) -> showReport(newImport));
        supplierChoice.valueProperty().addListener((observable, oldSupplier, newSupplier) -> {
            if (!loadingSuppliers) {
                loadImports();
            }
        });
        summaryLabel.setText(summaryText(null));
        loadSuppliersAndImports();
    }

    @FXML
    private void onRefreshClicked() {
        loadSuppliersAndImports();
    }

    /**
     * Reloads the suppliers of the filter, keeps the chosen supplier and reloads its imports
     * (H4Y-203).
     */
    private void loadSuppliersAndImports() {
        messageLabel.setText("");
        try {
            List<ImportSupplier> options =
                    supplierOptions(facade.listImportSuppliers(HotelApp.currentUser));
            ImportSupplier chosen = keepChoice(options, supplierChoice.getValue());
            loadingSuppliers = true;
            supplierChoice.getItems().setAll(options);
            supplierChoice.setValue(chosen);
        } catch (RuntimeException e) {
            importTable.getItems().clear();
            messageLabel.setText(e.getMessage());
            return;
        } finally {
            loadingSuppliers = false;
        }
        loadImports();
    }

    /** Loads the imports of the chosen supplier, or of all suppliers. */
    private void loadImports() {
        messageLabel.setText("");
        ImportSupplier chosen = supplierChoice.getValue();
        String supplierKey = chosen == null ? null : chosen.key();
        try {
            importTable.getItems().setAll(facade.listImports(HotelApp.currentUser, supplierKey));
        } catch (RuntimeException e) {
            importTable.getItems().clear();
            messageLabel.setText(e.getMessage());
        }
    }

    /**
     * Gives the options of the supplier filter: "Todos" first, then the suppliers with imports.
     *
     * @param suppliers the suppliers with imports
     * @return the options for the choice box
     */
    static List<ImportSupplier> supplierOptions(List<ImportSupplier> suppliers) {
        List<ImportSupplier> options = new ArrayList<>();
        options.add(ALL);
        options.addAll(suppliers);
        return options;
    }

    /**
     * Gives the option to choose after a refresh: the same supplier if it is still in the
     * options, else "Todos".
     *
     * @param options the new options of the filter
     * @param chosen the supplier chosen before the refresh, or null
     * @return the option to choose
     */
    static ImportSupplier keepChoice(List<ImportSupplier> options, ImportSupplier chosen) {
        if (chosen == null) {
            return ALL;
        }
        return options.stream()
                .filter(option -> Objects.equals(option.key(), chosen.key()))
                .findFirst()
                .orElse(ALL);
    }

    /**
     * Gives the text of the supplier column (H4Y-203). When an import of another supplier in
     * the list has the same name (case ignored), an import with a party identifier shows the
     * identifier after the name, for example "ProductHero (11PT920)", as in the filter.
     *
     * @param stockImport the import of the row
     * @param shown the imports in the list
     * @return the supplier name, with the party identifier when the name is not unique
     */
    static String supplierText(StockImport stockImport, List<StockImport> shown) {
        String name = stockImport.getSupplierName();
        String key = stockImport.getSupplierKey();
        boolean sameName = shown.stream().anyMatch(other -> !other.getSupplierKey().equals(key)
                && other.getSupplierName().equalsIgnoreCase(name));
        if (!sameName || key.equals(name)) {
            return name;
        }
        return name + " (" + key + ")";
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
     * Formats the order number and order date of an import, or "-" when both are absent.
     *
     * @param report the import
     * @return the text for the screen
     */
    static String orderText(StockImport report) {
        String number = report.getOrderNumber();
        LocalDate date = report.getOrderDate();
        boolean hasNumber = number != null && !number.isBlank();
        if (hasNumber && date != null) {
            return number.trim() + " (" + date.format(DATE_FORMAT) + ")";
        }
        if (hasNumber) {
            return number.trim();
        }
        if (date != null) {
            return date.format(DATE_FORMAT);
        }
        return "-";
    }

    /**
     * Gives the summary of a report: supplier, time, format, optional order data, user, number
     * of imported items and the rejected items. A valid file imports every item (Q-10), so none
     * is rejected.
     *
     * @param report the chosen import, or null when no import is chosen
     * @return the text for the screen
     */
    static String summaryText(StockImport report) {
        if (report == null) {
            return "Escolha uma importação na lista.";
        }
        String order = orderText(report);
        String orderPart = "-".equals(order) ? "" : ", encomenda " + order;
        return report.getSupplierName() + ", " + dateTimeText(report.getImportedAt())
                + ", ficheiro " + report.getFileFormat().name() + orderPart + ", carregado por "
                + report.getUser().getName() + ". Itens importados: "
                + report.getMovements().size() + ". Não há itens rejeitados.";
    }
}
