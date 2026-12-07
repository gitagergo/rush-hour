package hu.rushhour.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hu.rushhour.TestBoards;
import hu.rushhour.model.Board;
import hu.rushhour.model.Direction;
import hu.rushhour.model.Move;
import hu.rushhour.model.PlayerType;
import hu.rushhour.model.Position;
import hu.rushhour.model.Vehicle;
import java.util.List;
import org.junit.jupiter.api.Test;

class RulesTest {

    private final Rules rules = new Rules();

    /*
     *    a b c d e f
     * 1  A A . . C .   A kijárata: jobb
     * 2  . . . . C .
     * 3  . D D D . .
     * 4  . . . . B B   B kijárata: bal
     */
    private final Board board = TestBoards.of(
            "size 4 6",
            "exit A RIGHT",
            "exit B LEFT",
            "AA..C.",
            "....C.",
            ".DDD..",
            "....BB");

    @Test
    void slidesVehicleByOneStep() throws InvalidMoveException {
        MoveResult result = rules.apply(board, new Move('A', Direction.RIGHT, 1), PlayerType.HUMAN);

        assertFalse(result.heroExited());
        assertEquals(new Position(0, 1), result.board().vehicle('A').orElseThrow().position());
    }

    @Test
    void longMoveOverSeveralEmptyCellsIsAllowed() throws InvalidMoveException {
        MoveResult result = rules.apply(board, new Move('A', Direction.RIGHT, 2), PlayerType.HUMAN);

        assertEquals(new Position(0, 2), result.board().vehicle('A').orElseThrow().position());
    }

    @Test
    void originalBoardIsNotModified() throws InvalidMoveException {
        rules.apply(board, new Move('A', Direction.RIGHT, 2), PlayerType.HUMAN);

        assertEquals(new Position(0, 0), board.vehicle('A').orElseThrow().position());
    }

    @Test
    void cannotJumpOverAnotherVehicle() {
        InvalidMoveException e = assertThrows(InvalidMoveException.class,
                () -> rules.apply(board, new Move('A', Direction.RIGHT, 3), PlayerType.HUMAN));

        assertTrue(e.getMessage().contains("C"), e.getMessage());
        assertTrue(e.getMessage().contains("e1"), e.getMessage());
    }

    @Test
    void cannotMoveAcrossItsAxis() {
        InvalidMoveException e = assertThrows(InvalidMoveException.class,
                () -> rules.apply(board, new Move('A', Direction.DOWN, 1), PlayerType.HUMAN));
        assertTrue(e.getMessage().contains("vízszintesen"));

        InvalidMoveException v = assertThrows(InvalidMoveException.class,
                () -> rules.apply(board, new Move('C', Direction.LEFT, 1), PlayerType.HUMAN));
        assertTrue(v.getMessage().contains("függőlegesen"));
    }

    @Test
    void unknownVehicleIsRejected() {
        assertThrows(InvalidMoveException.class,
                () -> rules.apply(board, new Move('Z', Direction.LEFT, 1), PlayerType.HUMAN));
    }

    @Test
    void neutralVehicleCannotLeaveTheBoard() {
        InvalidMoveException e = assertThrows(InvalidMoveException.class,
                () -> rules.apply(board, new Move('C', Direction.UP, 1), PlayerType.HUMAN));
        assertTrue(e.getMessage().contains("nem léphet le"));
    }

    @Test
    void heroCannotLeaveThroughNonExitSide() {
        assertThrows(InvalidMoveException.class,
                () -> rules.apply(board, new Move('A', Direction.LEFT, 1), PlayerType.HUMAN));
    }

    @Test
    void verticalVehicleMovesDown() throws InvalidMoveException {
        MoveResult result = rules.apply(board, new Move('C', Direction.DOWN, 1), PlayerType.AI);

        Vehicle c = result.board().vehicle('C').orElseThrow();
        assertEquals(new Position(1, 4), c.position());
    }

    @Test
    void anyPlayerMayMoveAnyVehicle() throws InvalidMoveException {
        MoveResult byHuman = rules.apply(board, new Move('B', Direction.LEFT, 2), PlayerType.HUMAN);
        MoveResult byAi = rules.apply(board, new Move('A', Direction.RIGHT, 1), PlayerType.AI);

        assertEquals(new Position(3, 2), byHuman.board().vehicle('B').orElseThrow().position());
        assertEquals(new Position(0, 1), byAi.board().vehicle('A').orElseThrow().position());
    }

    @Test
    void heroExitsThroughItsOwnExitWhenPathIsClear() throws InvalidMoveException {
        Board clear = TestBoards.of(
                "size 3 5",
                "exit A RIGHT",
                "exit B LEFT",
                "AA...",
                ".....",
                "...BB");

        MoveResult result = rules.apply(clear, new Move('A', Direction.RIGHT, 5), PlayerType.HUMAN);

        assertTrue(result.heroExited());
        assertTrue(result.board().vehicle('A').isEmpty());
    }

    @Test
    void aiHeroExitsThroughLeftEdge() throws InvalidMoveException {
        Board clear = TestBoards.of(
                "size 2 4",
                "exit A RIGHT",
                "exit B LEFT",
                "AA..",
                ".BB.");

        assertTrue(rules.canExit(clear, clear.vehicle('B').orElseThrow(), Direction.LEFT, PlayerType.AI));
        MoveResult result = rules.apply(clear, new Move('B', Direction.LEFT, 3), PlayerType.AI);
        assertTrue(result.heroExited());
    }

    @Test
    void playerCannotDriveOpponentsHeroOut() {
        Board clear = TestBoards.of(
                "size 2 4",
                "exit A RIGHT",
                "exit B LEFT",
                "AA..",
                ".BB.");

        InvalidMoveException e = assertThrows(InvalidMoveException.class,
                () -> rules.apply(clear, new Move('B', Direction.LEFT, 3), PlayerType.HUMAN));
        assertTrue(e.getMessage().contains("saját"));
    }

    @Test
    void heroCannotExitWhenBlocked() {
        assertThrows(InvalidMoveException.class,
                () -> rules.apply(board, new Move('A', Direction.RIGHT, 6), PlayerType.HUMAN));
    }

    @Test
    void freeStepsAndDistanceToEdge() {
        Vehicle c = board.vehicle('C').orElseThrow();
        Vehicle d = board.vehicle('D').orElseThrow();

        assertEquals(0, rules.freeSteps(board, c, Direction.UP));
        assertEquals(1, rules.freeSteps(board, c, Direction.DOWN));
        assertEquals(0, rules.distanceToEdge(board, c, Direction.UP));
        assertEquals(2, rules.distanceToEdge(board, c, Direction.DOWN));
        assertEquals(1, rules.freeSteps(board, d, Direction.LEFT));
        assertEquals(2, rules.freeSteps(board, d, Direction.RIGHT));
        assertEquals(1, rules.distanceToEdge(board, d, Direction.LEFT));
        assertEquals(2, rules.distanceToEdge(board, d, Direction.RIGHT));
    }

    @Test
    void legalMovesOfSingleVehicle() {
        List<Move> moves = rules.legalMoves(board, 'D', PlayerType.HUMAN);

        assertEquals(List.of(
                new Move('D', Direction.LEFT, 1),
                new Move('D', Direction.RIGHT, 1),
                new Move('D', Direction.RIGHT, 2)), moves);
    }

    @Test
    void legalMovesContainExitMoveForOwnHeroOnly() {
        Board clear = TestBoards.of(
                "size 2 4",
                "exit A RIGHT",
                "exit B LEFT",
                "AA..",
                ".BB.");

        List<Move> humanMovesOfA = rules.legalMoves(clear, 'A', PlayerType.HUMAN);
        List<Move> aiMovesOfA = rules.legalMoves(clear, 'A', PlayerType.AI);

        assertTrue(humanMovesOfA.contains(new Move('A', Direction.RIGHT, 4)));
        assertFalse(aiMovesOfA.contains(new Move('A', Direction.RIGHT, 4)));
        for (Move m : humanMovesOfA) {
            assertTrue(rules.isLegal(clear, m, PlayerType.HUMAN), m.toString());
        }
    }

    @Test
    void legalMovesOfUnknownVehicleIsEmpty() {
        assertTrue(rules.legalMoves(board, 'Q', PlayerType.HUMAN).isEmpty());
    }

    @Test
    void allLegalMovesAreLegal() {
        List<Move> all = rules.legalMoves(board, PlayerType.AI);

        assertFalse(all.isEmpty());
        for (Move m : all) {
            assertTrue(rules.isLegal(board, m, PlayerType.AI), m.toString());
        }
        assertFalse(rules.isLegal(board, new Move('A', Direction.LEFT, 1), PlayerType.AI));
    }
}
