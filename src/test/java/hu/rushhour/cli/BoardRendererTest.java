package hu.rushhour.cli;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hu.rushhour.TestBoards;
import hu.rushhour.model.Board;
import org.junit.jupiter.api.Test;

class BoardRendererTest {

    private final BoardRenderer renderer = new BoardRenderer();

    @Test
    void rendersCoordinatesVehiclesAndSideExits() {
        Board board = TestBoards.of(
                "size 2 4",
                "exit A RIGHT",
                "exit B LEFT",
                "AA..",
                "..BB");

        String[] lines = renderer.render(board).split("\\R");

        assertEquals("      a b c d", lines[0]);
        assertEquals("    +---------+", lines[1]);
        assertEquals("  1 | A A . . >", lines[2]);
        assertEquals("  2 < . . B B |", lines[3]);
        assertEquals("    +---------+", lines[4]);
        assertEquals("Kijáratok: A -> d1 (jobb szél), B -> a2 (bal szél)", lines[5]);
    }

    @Test
    void rendersTopAndBottomExits() {
        Board board = TestBoards.of(
                "size 3 3",
                "exit A UP",
                "exit B DOWN",
                "A..",
                "A.B",
                "..B");

        String[] lines = renderer.render(board).split("\\R");

        assertEquals("    +-^-----+", lines[1]);
        assertEquals("    +-----v-+", lines[5]);
        assertTrue(lines[6].contains("felső szél") && lines[6].contains("alsó szél"), lines[6]);
    }

    @Test
    void exitOfRemovedHeroIsShownWithoutCoordinate() {
        Board board = TestBoards.of(
                "size 2 4",
                "exit A RIGHT",
                "exit B LEFT",
                "AA..",
                "..BB").withoutVehicle('A');

        assertTrue(renderer.exitLegend(board).contains("A -> -"));
    }
}
