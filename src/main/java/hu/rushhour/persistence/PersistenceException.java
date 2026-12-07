package hu.rushhour.persistence;

/**
 * Adatbázis-hozzáférési hiba.
 */
public class PersistenceException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /**
     * Új kivétel.
     *
     * @param message a hiba leírása
     * @param cause eredeti kivétel
     */
    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
