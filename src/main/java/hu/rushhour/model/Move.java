package hu.rushhour.model;

import java.util.Objects;

/**
 * Egy csúsztatási lépés: melyik járművet, merre, hány mezővel.
 *
 * @param vehicleId a jármű azonosítója
 * @param direction irány
 * @param steps lépések száma (legalább 1)
 */
public record Move(char vehicleId, Direction direction, int steps) {

    /**
     * Kanonikus konstruktor ellenőrzésekkel.
     */
    public Move {
        Objects.requireNonNull(direction, "direction");
        if (steps < 1) {
            throw new IllegalArgumentException("A lépésszám legalább 1: " + steps);
        }
        vehicleId = Character.toUpperCase(vehicleId);
    }

    @Override
    public String toString() {
        return vehicleId + " " + direction.hungarianName() + " " + steps;
    }
}
