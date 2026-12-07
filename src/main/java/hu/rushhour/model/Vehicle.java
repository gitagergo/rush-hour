package hu.rushhour.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Egy 1 dimenziós, L hosszú, rögzített tájolású jármű.
 *
 * @param id a jármű egybetűs azonosítója ({@code A} a humán, {@code B} a gépi céljármű)
 * @param position a jármű bal felső (első) cellája
 * @param length a jármű hossza (legalább 2)
 * @param orientation a jármű tájolása
 */
public record Vehicle(char id, Position position, int length, Orientation orientation) {

    /** A legrövidebb megengedett jármű hossza. */
    public static final int MIN_LENGTH = 2;

    /**
     * Kanonikus konstruktor ellenőrzésekkel.
     */
    public Vehicle {
        Objects.requireNonNull(position, "position");
        Objects.requireNonNull(orientation, "orientation");
        if (!Character.isLetter(id)) {
            throw new IllegalArgumentException("A jármű azonosítója betű kell legyen: " + id);
        }
        if (length < MIN_LENGTH) {
            throw new IllegalArgumentException("A jármű hossza legalább " + MIN_LENGTH + ": " + length);
        }
        id = Character.toUpperCase(id);
    }

    /**
     * A jármű által elfoglalt cellák, az elsőtől (bal/felső) az utolsóig.
     *
     * @return cellák listája
     */
    public List<Position> cells() {
        Direction forward = orientation == Orientation.HORIZONTAL ? Direction.RIGHT : Direction.DOWN;
        List<Position> cells = new ArrayList<>(length);
        for (int i = 0; i < length; i++) {
            cells.add(position.offset(forward, i));
        }
        return Collections.unmodifiableList(cells);
    }

    /**
     * Igaz, ha a jármű elfoglalja a megadott mezőt.
     *
     * @param p mező
     * @return elfoglalja-e
     */
    public boolean occupies(Position p) {
        return cells().contains(p);
    }

    /**
     * Mozoghat-e a jármű az adott irányba (a tengelye mentén).
     *
     * @param direction irány
     * @return igaz, ha az irány a jármű tengelyével egyezik
     */
    public boolean canMove(Direction direction) {
        return direction.axis() == orientation;
    }

    /**
     * A jármű vezető (az adott irányban legelső) cellája.
     *
     * @param direction mozgás iránya
     * @return a vezető cella
     */
    public Position front(Direction direction) {
        List<Position> cells = cells();
        return switch (direction) {
            case UP, LEFT -> cells.get(0);
            case DOWN, RIGHT -> cells.get(cells.size() - 1);
        };
    }

    /**
     * Új jármű, amely {@code steps} mezővel el van tolva az adott irányba.
     *
     * @param direction irány
     * @param steps lépések száma
     * @return az eltolt jármű
     */
    public Vehicle movedBy(Direction direction, int steps) {
        if (!canMove(direction)) {
            throw new IllegalArgumentException(
                    "A(z) " + id + " jármű nem mozoghat " + direction.hungarianName() + " irányba");
        }
        return new Vehicle(id, position.offset(direction, steps), length, orientation);
    }
}
