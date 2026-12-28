package pt.isep.hotel4you.data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import pt.isep.hotel4you.domain.ExtraService;
import pt.isep.hotel4you.domain.ExtraType;
import pt.isep.hotel4you.domain.Reservation;
import pt.isep.hotel4you.domain.ReservationExtra;
import pt.isep.hotel4you.domain.ReservationStatus;

/** Stores reservation extras in memory for service tests. */
public class InMemoryReservationExtrasRepository implements ReservationExtrasRepository {
    private final ReservationRepository reservations;
    private final Map<Long, List<SavedExtra>> entries = new HashMap<>();
    private final Map<Long, List<ReservationExtra>> roomServiceRequests = new HashMap<>();
    public boolean checkInBeforeNextEdit;

    public InMemoryReservationExtrasRepository(ReservationRepository reservations) {
        this.reservations = reservations;
    }

    /**
     * Saves a room service request of a reservation.
     * @param reservationId the reservation identifier
     * @param service the requested catalogue entry
     */
    public void addRoomServiceRequest(long reservationId, ExtraService service) {
        roomServiceRequests.computeIfAbsent(reservationId, id -> new ArrayList<>())
                .add(new ReservationExtra(service.getId(), service.getName(), service.getPrice(), true));
    }

    @Override
    public List<ReservationExtra> findByReservation(long reservationId, ExtraType type) {
        if (type == ExtraType.ROOM_SERVICE) {
            return List.copyOf(roomServiceRequests.getOrDefault(reservationId, List.of()));
        }
        return entries.getOrDefault(reservationId, List.of()).stream()
                .filter(saved -> saved.extra().getType() == type)
                .sorted(Comparator.comparing((SavedExtra saved) -> saved.extra().getId())
                        .thenComparing(SavedExtra::chargedOnce))
                .map(saved -> new ReservationExtra(saved.extra().getId(), saved.extra().getName(),
                        saved.extra().getPrice(), saved.chargedOnce()))
                .toList();
    }

    @Override
    public EditResult add(long reservationId, ExtraService extra, Long replacedExtraId) {
        if (checkInBeforeNextEdit) {
            checkInBeforeNextEdit = false;
            reservations.checkIn(reservationId);
        }
        ReservationStatus status = status(reservationId);
        if (status == null || !status.allowsExtraChanges()) {
            return EditResult.INACTIVE;
        }
        List<SavedExtra> selected = entries.computeIfAbsent(reservationId, id -> new ArrayList<>());
        boolean view = replacedExtraId != null;
        boolean checkedIn = status == ReservationStatus.CHECKED_IN;
        boolean chargedOnce = selected.stream().filter(saved -> saved.extra().getId().equals(replacedExtraId))
                .findFirst().map(SavedExtra::chargedOnce).orElse(checkedIn);
        selected.removeIf(value -> value.extra().getId().equals(replacedExtraId));
        if (selected.stream().anyMatch(value -> value.extra().getId().equals(extra.getId())
                && (view || value.chargedOnce() == chargedOnce))) {
            return checkedIn ? EditResult.ALREADY_INCLUDED : EditResult.ACCEPTED;
        }
        selected.add(new SavedExtra(extra, chargedOnce));
        return EditResult.ACCEPTED;
    }

    @Override
    public boolean remove(long reservationId, long extraPriceId, ExtraType type, boolean chargedOnce) {
        ReservationStatus status = status(reservationId);
        if (status == null || !status.allowsExtraChanges()) {
            return false;
        }
        entries.computeIfAbsent(reservationId, id -> new ArrayList<>())
                .removeIf(value -> value.extra().getType() == type && value.extra().getId() == extraPriceId
                        && value.chargedOnce() == chargedOnce);
        return true;
    }

    private ReservationStatus status(long id) {
        return reservations.findById(id).map(Reservation::getStatus).orElse(null);
    }

    private record SavedExtra(ExtraService extra, boolean chargedOnce) {
    }
}
