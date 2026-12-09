package pt.isep.hotel4you.domain;

/** Kind of extra cost in the hotel catalogue. */
public enum ExtraType {
    /** A special room view, drinks or laundry. */
    ROOM_EXTRA,
    /** Food, cultural events, private pools, spa or conference rooms. */
    PAID_SERVICE,
    /** A service requested for a room during the stay. */
    ROOM_SERVICE
}
