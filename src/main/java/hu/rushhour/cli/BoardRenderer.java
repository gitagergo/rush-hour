package hu.rushhour.cli;

import hu.rushhour.model.Board;
import hu.rushhour.model.Direction;
import hu.rushhour.model.Position;
import hu.rushhour.model.Vehicle;
import java.util.Map;
import java.util.Optional;

/**
 * A tábla szöveges (ASCII) kirajzolása koordinátákkal és kijárat-jelölőkkel.
 *
 * <pre>
 *        a b c d e f g h i j k l
 *      +-------------------------+
 *    1 | . . C . . . D D . . E . |
 *    3 | A A . G . F . . H . . . &gt;
 *    4 &lt; . . . G . . . J H . B B |
 * </pre>
 */
public final class BoardRenderer {

    private static final int LETTERS = 26;
    private static final String MARGIN = "    ";

    /**
     * A tábla szöveges képe.
     *
     * @param board tábla
     * @return többsoros szöveg
     */
    public String render(Board board) {
        String nl = System.lineSeparator();
        StringBuilder sb = new StringBuilder();
        sb.append(MARGIN).append(' ');
        for (int c = 0; c < board.cols(); c++) {
            sb.append(' ').append(columnLabel(c));
        }
        sb.append(nl);
        sb.append(border(board, Direction.UP)).append(nl);
        for (int r = 0; r < board.rows(); r++) {
            sb.append(String.format("%3d ", r + 1));
            sb.append(hasSideExit(board, r, Direction.LEFT) ? '<' : '|');
            for (int c = 0; c < board.cols(); c++) {
                sb.append(' ').append(cell(board, new Position(r, c)));
            }
            sb.append(' ');
            sb.append(hasSideExit(board, r, Direction.RIGHT) ? '>' : '|');
            sb.append(nl);
        }
        sb.append(border(board, Direction.DOWN)).append(nl);
        sb.append(exitLegend(board));
        return sb.toString();
    }

    /**
     * A kijáratok szöveges leírása, pl. {@code Kijáratok: A -> l3 (jobb szél), B -> a4 (bal szél)}.
     *
     * @param board tábla
     * @return leírás
     */
    public String exitLegend(Board board) {
        StringBuilder sb = new StringBuilder("Kijáratok:");
        String separator = " ";
        for (Map.Entry<Character, Direction> e : board.exits().entrySet()) {
            Optional<Position> cell = board.exitCell(e.getKey());
            sb.append(separator).append(e.getKey()).append(" -> ")
                    .append(cell.map(Position::toNotation).orElse("-"))
                    .append(" (").append(sideName(e.getValue())).append(')');
            separator = ", ";
        }
        return sb.toString();
    }

    private static String border(Board board, Direction side) {
        StringBuilder sb = new StringBuilder(MARGIN).append('+');
        char[] line = "-".repeat(2 * board.cols() + 1).toCharArray();
        for (Map.Entry<Character, Direction> e : board.exits().entrySet()) {
            if (e.getValue() == side) {
                board.exitCell(e.getKey()).ifPresent(p -> line[2 * p.col() + 1] = side == Direction.UP ? '^' : 'v');
            }
        }
        return sb.append(line).append('+').toString();
    }

    private static boolean hasSideExit(Board board, int row, Direction side) {
        return board.exits().entrySet().stream()
                .filter(e -> e.getValue() == side)
                .map(e -> board.exitCell(e.getKey()))
                .flatMap(Optional::stream)
                .anyMatch(p -> p.row() == row);
    }

    private static char cell(Board board, Position p) {
        return board.vehicleAt(p).map(Vehicle::id).orElse('.');
    }

    private static char columnLabel(int col) {
        return col < LETTERS ? (char) ('a' + col) : '?';
    }

    private static String sideName(Direction side) {
        return switch (side) {
            case UP -> "felső szél";
            case DOWN -> "alsó szél";
            case LEFT -> "bal szél";
            case RIGHT -> "jobb szél";
        };
    }
}
