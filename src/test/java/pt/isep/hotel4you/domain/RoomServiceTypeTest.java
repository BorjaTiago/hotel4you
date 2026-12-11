package pt.isep.hotel4you.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the names of the initial and custom room services. */
class RoomServiceTypeTest {
    @ParameterizedTest
    @CsvSource({"Comida,Comida", "Bebidas,Bebida", "Lavandaria,Lavandaria", "Engomar camisa,Engomar camisa"})
    @Tag("H4Y-110-AC-1")
    @Tag("H4Y-191-AC-4")
    void onDisplayName_keepReadableName_whenServiceIsListed(String catalogueName, String displayName) {
        RoomServiceType type = new RoomServiceType(catalogueName);

        assertEquals(displayName, type.displayName());
        assertEquals(catalogueName, type.catalogueName());
    }
}
