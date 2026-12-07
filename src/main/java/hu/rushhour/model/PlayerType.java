package hu.rushhour.model;

/**
 * A két játékos típusa, a saját céljárművük azonosítójával.
 */
public enum PlayerType {
    /** Humán játékos, az {@code A} céljárművet irányítja. */
    HUMAN('A'),
    /** Gépi játékos, a {@code B} céljárművet irányítja. */
    AI('B');

    private final char heroId;

    PlayerType(char heroId) {
        this.heroId = heroId;
    }

    public char heroId() {
        return heroId;
    }

    /**
     * A másik játékos.
     *
     * @return az ellenfél
     */
    public PlayerType opponent() {
        return this == HUMAN ? AI : HUMAN;
    }
}
