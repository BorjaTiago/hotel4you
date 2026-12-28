package pt.isep.hotel4you.gui;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPathConstants;
import javax.xml.xpath.XPathFactory;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.w3c.dom.NodeList;
import pt.isep.hotel4you.domain.ExtraType;
import pt.isep.hotel4you.domain.ReservationStatus;
import pt.isep.hotel4you.domain.ReservationSummary;

class ReservationExtrasControllerTest {
    @Test
    @Tag("H4Y-107-AC-6")
    @Tag("H4Y-108-AC-1")
    void onShowExtras_useSeparateLabels_forSubtotalAndNightlyPrice() throws Exception {
        try (var layout = ReservationExtrasController.class.getResourceAsStream("reservation-extras.fxml")) {
            assertNotNull(layout);
            var document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(layout);
            var labels = (NodeList) XPathFactory.newInstance().newXPath().evaluate(
                    "/TitledPane/content/VBox/Label[@*[name()='fx:id']='categorySubtotalLabel'"
                            + " or @*[name()='fx:id']='nightlyPriceLabel']",
                    document, XPathConstants.NODESET);

            assertEquals(2, labels.getLength());
            assertEquals("categorySubtotalLabel", labels.item(0).getAttributes().getNamedItem("fx:id").getNodeValue());
            assertEquals("nightlyPriceLabel", labels.item(1).getAttributes().getNamedItem("fx:id").getNodeValue());
        }
    }

    @Test
    @Tag("H4Y-107-AC-1")
    void onCanEdit_returnTrue_whenReservedRowIsSelected() {
        assertTrue(ReservationExtrasController.canEdit(row(ReservationStatus.RESERVED)));
    }

    @Test
    @Tag("H4Y-107-AC-7")
    @Tag("H4Y-200-AC-1")
    @Tag("H4Y-200-AC-4")
    @Tag("H4Y-200-AC-5")
    void onCanEdit_allowOnlyActiveReservations_whenSelectingRows() {
        assertTrue(ReservationExtrasController.canEdit(row(ReservationStatus.CHECKED_IN)));
        assertFalse(ReservationExtrasController.canEdit(row(ReservationStatus.CANCELLED)));
        assertFalse(ReservationExtrasController.canEdit(row(ReservationStatus.CHECKED_OUT)));
        assertFalse(ReservationExtrasController.canEdit(null));
    }

    @Test
    @Tag("H4Y-214-AC-1")
    void onCanEdit_returnFalse_whenRoomServiceIsSelected() {
        ReservationSummary checkedIn = row(ReservationStatus.CHECKED_IN);

        assertFalse(ReservationExtrasController.canEdit(checkedIn, ExtraType.ROOM_SERVICE));
        assertTrue(ReservationExtrasController.canEdit(checkedIn, ExtraType.ROOM_EXTRA));
        assertTrue(ReservationExtrasController.canEdit(checkedIn, ExtraType.PAID_SERVICE));
        assertFalse(ReservationExtrasController.canEdit(row(ReservationStatus.CHECKED_OUT), ExtraType.ROOM_EXTRA));
    }

    private static ReservationSummary row(ReservationStatus status) {
        LocalDate arrival = LocalDate.of(2026, 12, 1);
        return new ReservationSummary(1L, "Ana", "12345678", 201,
                arrival, arrival.plusDays(3), status, "");
    }

    @Test
    @Tag("H4Y-108-AC-1")
    @Tag("H4Y-214-AC-1")
    void onCataloguePrompt_nameTheSelectedType_whenSwitchingCategories() {
        assertEquals("Escolher extra", ReservationExtrasController.cataloguePrompt(ExtraType.ROOM_EXTRA));
        assertEquals("Escolher serviço", ReservationExtrasController.cataloguePrompt(ExtraType.PAID_SERVICE));
        assertEquals("Registe em Serviço de quarto",
                ReservationExtrasController.cataloguePrompt(ExtraType.ROOM_SERVICE));
    }
}
