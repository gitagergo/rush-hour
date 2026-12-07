package hu.rushhour.persistence;

import java.io.IOException;

/**
 * Hibás pálya- vagy mentésfájl formátum.
 */
public class BoardFormatException extends IOException {

    private static final long serialVersionUID = 1L;

    /**
     * Új kivétel.
     *
     * @param message a hiba leírása
     */
    public BoardFormatException(String message) {
        super(message);
    }

    /**
     * Új kivétel okkal.
     *
     * @param message a hiba leírása
     * @param cause eredeti kivétel
     */
    public BoardFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
