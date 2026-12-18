package pt.isep.hotel4you.service;

import java.util.List;
import pt.isep.hotel4you.domain.ExtraService;
import pt.isep.hotel4you.domain.ExtraType;
import pt.isep.hotel4you.domain.ReservationExtra;
import pt.isep.hotel4you.domain.User;

/** Manages paid services included in an active reservation. */
public class ReservationServicesService {
    private final ReservationExtrasService extras;

    /**
     * Creates the service with the common rules for reservation extras.
     * @param extras the shared reservation extras operations
     */
    public ReservationServicesService(ReservationExtrasService extras) {
        this.extras = extras;
    }

    /**
     * Lists the paid service options.
     * @param actor the logged-in user
     * @return the paid services in the catalogue
     */
    public List<ExtraService> listCatalogue(User actor) {
        return extras.listCatalogue(ExtraType.PAID_SERVICE, actor);
    }

    /**
     * Lists the included paid services with their saved prices.
     * @param reservationId the reservation identifier
     * @param actor the logged-in user
     * @return the included paid services
     */
    public List<ReservationExtra> listServices(long reservationId, User actor) {
        return extras.listIncluded(reservationId, ExtraType.PAID_SERVICE, actor);
    }

    /**
     * Adds a paid service at its current price. The reservation state sets the charge frequency.
     * @param reservationId the reservation identifier
     * @param extraPriceId the catalogue identifier
     * @param actor the logged-in user
     */
    public void addService(long reservationId, long extraPriceId, User actor) {
        extras.add(reservationId, extraPriceId, ExtraType.PAID_SERVICE, actor);
    }

    /**
     * Removes a paid service charge from an active reservation.
     * @param reservationId the reservation identifier
     * @param extraPriceId the catalogue identifier
     * @param chargedOnce true for a one-time charge, false for a nightly charge
     * @param actor the logged-in user
     */
    public void removeService(long reservationId, long extraPriceId, boolean chargedOnce, User actor) {
        extras.remove(reservationId, extraPriceId, ExtraType.PAID_SERVICE, chargedOnce, actor);
    }
}
