package hu.rushhour.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hu.rushhour.TestBoards;
import hu.rushhour.model.Board;
import hu.rushhour.model.Direction;
import hu.rushhour.model.Move;
import hu.rushhour.model.PlayerType;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class RandomAiPlayerTest {

    private final Rules rules = new Rules();

    @Test
    void alwaysChoosesALegalMove() {
        Board board = DefaultBoards.standard();
        RandomAiPlayer ai = new RandomAiPlayer(rules, new Random(42));

        for (int i = 0; i < 200; i++) {
            Move move = ai.chooseMove(board).orElseThrow();
            assertTrue(rules.isLegal(board, move, PlayerType.AI), move.toString());
        }
    }

    @Test
    void skipsVehiclesWithoutLegalMoves() {
        // Csak a C mozdítható: A, B és D be van szorítva.
        Board board = TestBoards.of(
                "size 4 3",
                "exit A RIGHT",
                "exit B RIGHT",
                "AAC",
                "BBC",
                "D..",
                "D..");
        RandomAiPlayer ai = new RandomAiPlayer(rules, new Random(7));

        for (int i = 0; i < 50; i++) {
            Move move = ai.chooseMove(board).orElseThrow();
            assertEquals('C', move.vehicleId());
        }
    }

    @Test
    void returnsEmptyWhenNoVehicleCanMove() {
        Board board = TestBoards.of(
                "size 2 4",
                "exit A RIGHT",
                "exit B RIGHT",
                "AACC",
                "BBDD");

        assertEquals(Optional.empty(), new RandomAiPlayer(rules, new Random(1)).chooseMove(board));
    }

    @Test
    void returnsEmptyOnEmptyBoard() {
        Board empty = new Board(3, 3, List.of(), Map.of());

        assertEquals(Optional.empty(), new RandomAiPlayer(rules, new Random(1)).chooseMove(empty));
    }

    @Test
    void canChooseItsWinningExitMove() {
        Board board = TestBoards.of(
                "size 2 4",
                "exit A RIGHT",
                "exit B LEFT",
                "AACC",
                "BBDD");

        Move move = new RandomAiPlayer(rules, new Random(3)).chooseMove(board).orElseThrow();

        assertEquals(new Move('B', Direction.LEFT, 2), move);
    }

    @Test
    void rejectsNullDependencies() {
        assertThrows(NullPointerException.class, () -> new RandomAiPlayer(null, new Random()));
        assertThrows(NullPointerException.class, () -> new RandomAiPlayer(rules, null));
    }
}
