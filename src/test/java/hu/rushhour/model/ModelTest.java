package hu.rushhour.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * A VO osztályok nem igényelnek kötelezően tesztet, de a bennük lévő ellenőrzéseket
 * és az immutabilitást érdemes rögzíteni.
 */
class ModelTest {

    private final Vehicle a = new Vehicle('a', new Position(0, 0), 2, Orientation.HORIZONTAL);
    private final Vehicle c = new Vehicle('C', new Position(0, 3), 3, Orientation.VERTICAL);

    @Test
    void positionNotation() {
        assertEquals("c3", new Position(2, 2).toNotation());
        assertEquals(Optional.of(new Position(2, 2)), Position.fromNotation(" C3 "));
        assertEquals(Optional.empty(), Position.fromNotation("3c"));
        assertEquals(Optional.empty(), Position.fromNotation("a0"));
        assertEquals(Optional.empty(), Position.fromNotation(null));
        assertEquals("(0,30)", new Position(0, 30).toString());
        assertEquals(new Position(1, 4), new Position(1, 1).offset(Direction.RIGHT, 3));
    }

    @Test
    void directionParsing() {
        assertEquals(Optional.of(Direction.UP), Direction.parse("FEL"));
        assertEquals(Optional.of(Direction.DOWN), Direction.parse("d"));
        assertEquals(Optional.of(Direction.LEFT), Direction.parse("bal"));
        assertEquals(Optional.of(Direction.RIGHT), Direction.parse("right"));
        assertEquals(Optional.empty(), Direction.parse("x"));
        assertEquals(Optional.empty(), Direction.parse(null));
        for (Direction d : Direction.values()) {
            assertEquals(d, d.opposite().opposite());
            assertEquals(d.axis(), d.opposite().axis());
        }
    }

    @Test
    void vehicleCellsAndMovement() {
        assertEquals('A', a.id());
        assertEquals(List.of(new Position(0, 0), new Position(0, 1)), a.cells());
        assertEquals(new Position(2, 3), c.front(Direction.DOWN));
        assertEquals(new Position(0, 3), c.front(Direction.UP));
        assertTrue(c.occupies(new Position(1, 3)));
        assertFalse(c.occupies(new Position(1, 2)));
        assertEquals(new Position(0, 2), a.movedBy(Direction.RIGHT, 2).position());
        assertThrows(IllegalArgumentException.class, () -> a.movedBy(Direction.UP, 1));
        assertThrows(UnsupportedOperationException.class, () -> a.cells().clear());
    }

    @Test
    void vehicleValidation() {
        assertThrows(IllegalArgumentException.class,
                () -> new Vehicle('1', new Position(0, 0), 2, Orientation.HORIZONTAL));
        assertThrows(IllegalArgumentException.class,
                () -> new Vehicle('X', new Position(0, 0), 1, Orientation.HORIZONTAL));
        assertThrows(NullPointerException.class, () -> new Vehicle('X', null, 2, Orientation.HORIZONTAL));
    }

    @Test
    void moveValidation() {
        assertEquals('A', new Move('a', Direction.LEFT, 1).vehicleId());
        assertThrows(IllegalArgumentException.class, () -> new Move('A', Direction.LEFT, 0));
        assertThrows(NullPointerException.class, () -> new Move('A', null, 1));
    }

    @Test
    void boardValidation() {
        Map<Character, Direction> noExits = Map.of();
        assertThrows(IllegalArgumentException.class, () -> new Board(0, 3, List.of(), noExits));
        assertThrows(IllegalArgumentException.class, () -> new Board(1, 1, List.of(a), noExits));
        assertThrows(IllegalArgumentException.class, () -> new Board(3, 3, List.of(a, a), noExits));
        Vehicle overlapping = new Vehicle('X', new Position(0, 1), 2, Orientation.VERTICAL);
        assertThrows(IllegalArgumentException.class, () -> new Board(3, 3, List.of(a, overlapping), noExits));
        assertThrows(IllegalArgumentException.class,
                () -> new Board(3, 3, List.of(a), Map.of('A', Direction.UP)));
    }

    @Test
    void boardIsImmutable() {
        List<Vehicle> vehicles = new ArrayList<>(List.of(a));
        Map<Character, Direction> exits = new HashMap<>(Map.of('A', Direction.RIGHT));
        Board board = new Board(3, 5, vehicles, exits);
        vehicles.add(c);
        exits.clear();

        assertEquals(1, board.vehicles().size());
        assertEquals(Optional.of(Direction.RIGHT), board.exitOf('a'));
        assertThrows(UnsupportedOperationException.class, () -> board.exits().clear());

        Board moved = board.withVehicle(a.movedBy(Direction.RIGHT, 1));
        assertNotEquals(board, moved);
        assertEquals(new Position(0, 0), board.vehicle('A').orElseThrow().position());
        assertTrue(board.withoutVehicle('A').vehicle('A').isEmpty());
        assertThrows(IllegalArgumentException.class, () -> board.withoutVehicle('Z'));
        assertThrows(IllegalArgumentException.class, () -> board.withVehicle(c));
    }

    @Test
    void boardQueriesAndEquality() {
        Board board = new Board(3, 5, List.of(a), Map.of('A', Direction.RIGHT, 'B', Direction.LEFT));
        Board same = new Board(3, 5, List.of(a), Map.of('A', Direction.RIGHT, 'B', Direction.LEFT));

        assertEquals(board, same);
        assertEquals(board.hashCode(), same.hashCode());
        assertNotEquals(board, null);
        assertNotEquals(board, "board");
        assertEquals(Optional.of(new Position(0, 4)), board.exitCell('A'));
        assertEquals(Optional.empty(), board.exitCell('B'));
        assertTrue(board.isFree(new Position(1, 1)));
        assertFalse(board.isFree(new Position(0, 1)));
        assertFalse(board.isFree(new Position(5, 5)));
        assertTrue(board.toString().contains("3x5"));
    }

    @Test
    void gameStateTransitions() {
        Board board = new Board(3, 5, List.of(a), Map.of());
        GameState start = GameState.newGame(board, "Bob");

        assertEquals(PlayerType.HUMAN, start.currentPlayer());
        assertFalse(start.isOver());

        GameState afterMove = start.afterMove(board, false);
        assertEquals(PlayerType.AI, afterMove.currentPlayer());
        assertEquals(1, afterMove.moveCount());

        GameState passed = afterMove.passTurn();
        assertEquals(PlayerType.HUMAN, passed.currentPlayer());
        assertEquals(1, passed.moveCount());

        GameState won = passed.afterMove(board, true);
        assertEquals(Optional.of(PlayerType.HUMAN), won.winnerIfAny());
        assertTrue(won.isOver());

        assertThrows(IllegalArgumentException.class, () -> new GameState(board, PlayerType.AI, "x", -1, null));
        assertEquals('B', PlayerType.AI.heroId());
        assertEquals(PlayerType.HUMAN, PlayerType.AI.opponent());
    }

    @Test
    void playerScoreValidation() {
        assertThrows(IllegalArgumentException.class, () -> new PlayerScore("x", -1));
        assertThrows(NullPointerException.class, () -> new BoardSnapshot(null, PlayerType.HUMAN));
    }
}
