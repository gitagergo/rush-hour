package hu.rushhour.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hu.rushhour.model.Board;
import hu.rushhour.model.Direction;
import hu.rushhour.model.PlayerType;
import hu.rushhour.model.Position;
import org.junit.jupiter.api.Test;

class DefaultBoardsTest {

    @Test
    void standardBoardIsSixByTwelveWithBothHeroes() {
        Board board = DefaultBoards.standard();

        assertEquals(6, board.rows());
        assertEquals(12, board.cols());
        assertTrue(board.vehicle('A').isPresent());
        assertTrue(board.vehicle('B').isPresent());
        assertEquals(Direction.RIGHT, board.exitOf('A').orElseThrow());
        assertEquals(Direction.LEFT, board.exitOf('B').orElseThrow());
        assertEquals(new Position(2, 11), board.exitCell('A').orElseThrow());
        assertEquals(new Position(3, 0), board.exitCell('B').orElseThrow());
    }

    @Test
    void heroesCannotWinImmediately() {
        Board board = DefaultBoards.standard();
        Rules rules = new Rules();

        assertFalse(rules.canExit(board, board.vehicle('A').orElseThrow(), Direction.RIGHT, PlayerType.HUMAN));
        assertFalse(rules.canExit(board, board.vehicle('B').orElseThrow(), Direction.LEFT, PlayerType.AI));
        assertFalse(rules.legalMoves(board, PlayerType.HUMAN).isEmpty());
    }
}
