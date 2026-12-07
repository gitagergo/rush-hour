package hu.rushhour.logic;

/**
 * Szabálytalan lépés esetén dobott kivétel, a felhasználónak szóló üzenettel.
 */
public class InvalidMoveException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * Új kivétel.
     *
     * @param message a hiba oka
     */
    public InvalidMoveException(String message) {
        super(message);
    }
}
