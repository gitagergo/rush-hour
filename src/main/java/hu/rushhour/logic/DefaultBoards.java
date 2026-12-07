package hu.rushhour.logic;

import hu.rushhour.model.Board;
import hu.rushhour.model.Direction;
import hu.rushhour.model.Orientation;
import hu.rushhour.model.Position;
import hu.rushhour.model.Vehicle;
import java.util.List;
import java.util.Map;

/**
 * Beégetett (alapértelmezett) pálya, ha nincs érvényes bemeneti fájl.
 *
 * <pre>
 *     a b c d e f g h i j k l
 *  1  . . C . . . D D . . E .
 *  2  . . C . . F . . . . E .
 *  3  A A . G . F . . H . . .   → A kijárata: jobb szél (l3)
 *  4  . . . G . . . J H . B B   ← B kijárata: bal szél (a4)
 *  5  . K K K . . . J . . L .
 *  6  M M . . . . . N N N L .
 * </pre>
 */
public final class DefaultBoards {

    /** A kétszemélyes elrendezés tipikus sorainak száma. */
    public static final int ROWS = 6;
    /** A kétszemélyes elrendezés tipikus oszlopainak száma. */
    public static final int COLS = 12;

    private DefaultBoards() {
    }

    /**
     * A beégetett 6x12-es kezdőpálya.
     *
     * @return a tábla
     */
    public static Board standard() {
        List<Vehicle> vehicles = List.of(
                horizontal('A', 2, 0, 2),
                horizontal('B', 3, 10, 2),
                vertical('C', 0, 2, 2),
                horizontal('D', 0, 6, 2),
                vertical('E', 0, 10, 2),
                vertical('F', 1, 5, 2),
                vertical('G', 2, 3, 2),
                vertical('H', 2, 8, 2),
                vertical('J', 3, 7, 2),
                horizontal('K', 4, 1, 3),
                vertical('L', 4, 10, 2),
                horizontal('M', 5, 0, 2),
                horizontal('N', 5, 7, 3));
        return new Board(ROWS, COLS, vehicles, Map.of('A', Direction.RIGHT, 'B', Direction.LEFT));
    }

    private static Vehicle horizontal(char id, int row, int col, int length) {
        return new Vehicle(id, new Position(row, col), length, Orientation.HORIZONTAL);
    }

    private static Vehicle vertical(char id, int row, int col, int length) {
        return new Vehicle(id, new Position(row, col), length, Orientation.VERTICAL);
    }
}
