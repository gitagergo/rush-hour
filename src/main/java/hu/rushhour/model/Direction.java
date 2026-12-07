package hu.rushhour.model;

import java.util.Locale;
import java.util.Optional;

/**
 * Csúsztatási irány.
 */
public enum Direction {
    UP(-1, 0, Orientation.VERTICAL, "fel"),
    DOWN(1, 0, Orientation.VERTICAL, "le"),
    LEFT(0, -1, Orientation.HORIZONTAL, "balra"),
    RIGHT(0, 1, Orientation.HORIZONTAL, "jobbra");

    private final int rowDelta;
    private final int colDelta;
    private final Orientation axis;
    private final String hungarianName;

    Direction(int rowDelta, int colDelta, Orientation axis, String hungarianName) {
        this.rowDelta = rowDelta;
        this.colDelta = colDelta;
        this.axis = axis;
        this.hungarianName = hungarianName;
    }

    public int rowDelta() {
        return rowDelta;
    }

    public int colDelta() {
        return colDelta;
    }

    /**
     * Az a tengely (tájolás), amely mentén ez az irány értelmezett.
     *
     * @return a tengely
     */
    public Orientation axis() {
        return axis;
    }

    public String hungarianName() {
        return hungarianName;
    }

    /**
     * Ellentétes irány.
     *
     * @return az ellentétes irány
     */
    public Direction opposite() {
        return switch (this) {
            case UP -> DOWN;
            case DOWN -> UP;
            case LEFT -> RIGHT;
            case RIGHT -> LEFT;
        };
    }

    /**
     * Irány értelmezése szövegből. Elfogad angol és magyar rövid és hosszú alakokat
     * (pl. {@code r}, {@code right}, {@code j}, {@code jobb}).
     *
     * @param text a felhasználó által megadott szöveg
     * @return az irány, ha felismerhető
     */
    public static Optional<Direction> parse(String text) {
        if (text == null) {
            return Optional.empty();
        }
        return switch (text.trim().toLowerCase(Locale.ROOT)) {
            case "u", "up", "f", "fel" -> Optional.of(UP);
            case "d", "down", "le" -> Optional.of(DOWN);
            case "l", "left", "b", "bal", "balra" -> Optional.of(LEFT);
            case "r", "right", "j", "jobb", "jobbra" -> Optional.of(RIGHT);
            default -> Optional.empty();
        };
    }
}
