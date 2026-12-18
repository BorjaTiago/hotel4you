package pt.isep.hotel4you.domain;

/** The state of a magnetic card in the list of all cards (H4Y-202, G17). */
public enum CardState {
    /** The card works. */
    ACTIVE("Ativo"),
    /** The card was blocked, for example a lost master card. */
    BLOCKED("Bloqueado"),
    /** The card no longer works but was not blocked, for example a client card after the check-out. */
    DISABLED("Desativado");

    private final String displayName;

    CardState(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Returns the name shown on the screen.
     *
     * @return the name in Portuguese
     */
    public String displayName() {
        return displayName;
    }
}
