package hu.rushhour.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hu.rushhour.logic.DefaultBoards;
import hu.rushhour.model.Board;
import hu.rushhour.model.BoardSnapshot;
import hu.rushhour.model.Direction;
import hu.rushhour.model.Orientation;
import hu.rushhour.model.PlayerType;
import hu.rushhour.model.Position;
import hu.rushhour.model.Vehicle;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TextBoardFileTest {

    private final TextBoardFile format = new TextBoardFile();

    @TempDir
    Path tempDir;

    @Test
    void parsesBoardWithCommentsBlankLinesAndSpacedGrid() throws BoardFormatException {
        BoardSnapshot snapshot = format.parse(List.of(
                "# comment",
                "",
                "size 3 4",
                "exit A right",
                "exit b LEFT",
                "turn ai",
                "A A . C",
                ". . . C",
                "B B . ."));

        Board board = snapshot.board();
        assertEquals(PlayerType.AI, snapshot.turn());
        assertEquals(3, board.rows());
        assertEquals(4, board.cols());
        assertEquals(new Vehicle('A', new Position(0, 0), 2, Orientation.HORIZONTAL), board.vehicle('A').orElseThrow());
        assertEquals(new Vehicle('C', new Position(0, 3), 2, Orientation.VERTICAL), board.vehicle('C').orElseThrow());
        assertEquals(Direction.LEFT, board.exitOf('B').orElseThrow());
    }

    @Test
    void turnDefaultsToHuman() throws BoardFormatException {
        BoardSnapshot snapshot = format.parse(List.of("size 1 4", "exit A RIGHT", "exit B LEFT", "AABB"));

        assertEquals(PlayerType.HUMAN, snapshot.turn());
    }

    @Test
    void writeAndReadRoundTrip() throws IOException {
        BoardSnapshot original = new BoardSnapshot(DefaultBoards.standard(), PlayerType.AI);
        Path file = tempDir.resolve("sub/board.txt");

        format.write(file, original);

        assertTrue(Files.exists(file));
        assertEquals(original, format.read(file));
    }

    @Test
    void formatProducesReadableGrid() {
        List<String> lines = format.format(new BoardSnapshot(DefaultBoards.standard(), PlayerType.HUMAN));

        assertTrue(lines.contains("size 6 12"));
        assertTrue(lines.contains("exit A RIGHT"));
        assertTrue(lines.contains("AA.G.F..H..."), lines.toString());
    }

    @Test
    void rejectsInvalidFiles() {
        assertError("Hiányzik a 'size", "exit A RIGHT", "AA");
        assertError("helyesen", "size 3", "AA");
        assertError("Egész számot", "size x 3");
        assertError("Pozitív", "size 0 3");
        assertError("sorból áll", "size 2 4", "exit A RIGHT", "exit B LEFT", "AABB");
        assertError("karakter, de", "size 2 4", "exit A RIGHT", "exit B LEFT", "AABB", "...");
        assertError("Érvénytelen karakter", "size 2 4", "exit A RIGHT", "exit B LEFT", "AABB", "..#.");
        assertError("legalább", "size 2 4", "exit A RIGHT", "exit B LEFT", "AABB", "C...");
        assertError("egyenes", "size 2 4", "exit A RIGHT", "exit B LEFT", "AABB", "C.C.");
        assertError("Hiányzik a(z) B céljármű a", "size 1 4", "exit A RIGHT", "exit B LEFT", "AA..");
        assertError("kijárata", "size 1 4", "exit A RIGHT", "AABB");
        assertError("Ismeretlen kijárat", "size 1 4", "exit A sideways", "exit B LEFT", "AABB");
        assertError("Érvénytelen jármű", "size 1 4", "exit AB RIGHT", "exit B LEFT", "AABB");
        assertError("Ismeretlen játékos", "size 1 4", "exit A RIGHT", "exit B LEFT", "turn nobody", "AABB");
        assertError("Érvénytelen pálya", "size 1 4", "exit A UP", "exit B LEFT", "AABB");
    }

    @Test
    void readMissingFileFails() {
        assertThrows(IOException.class, () -> format.read(tempDir.resolve("missing.txt")));
    }

    private void assertError(String fragment, String... lines) {
        BoardFormatException e = assertThrows(BoardFormatException.class, () -> format.parse(List.of(lines)));
        assertTrue(e.getMessage().contains(fragment), fragment + " vs " + e.getMessage());
    }
}
