package hu.rushhour.model;

import java.util.Objects;

/**
 * Egy játékos neve és megnyert meccseinek száma.
 *
 * @param name a játékos neve
 * @param wins győzelmek száma
 */
public record PlayerScore(String name, int wins) {

    /**
     * Kanonikus konstruktor ellenőrzésekkel.
     */
    public PlayerScore {
        Objects.requireNonNull(name, "name");
        if (wins < 0) {
            throw new IllegalArgumentException("A győzelmek száma nem lehet negatív");
        }
    }
}
