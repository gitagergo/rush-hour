package hu.rushhour.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import hu.rushhour.cli.ConsoleUi;
import hu.rushhour.logic.DefaultBoards;
import hu.rushhour.model.BoardSnapshot;
import hu.rushhour.model.PlayerType;
import hu.rushhour.persistence.PlayerRepository;
import hu.rushhour.persistence.TextBoardFile;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GameFactoryTest {

    private final TextBoardFile textFiles = new TextBoardFile();
    private final List<String> messages = new ArrayList<>();

    @TempDir
    Path tempDir;

    @Test
    void missingFileFallsBackToDefaultBoard() {
        BoardSnapshot snapshot = GameFactory.loadInitialBoard(tempDir.resolve("none.txt"), textFiles, messages::add);

        assertEquals(DefaultBoards.standard(), snapshot.board());
        assertEquals(PlayerType.HUMAN, snapshot.turn());
        assertTrue(messages.get(0).contains("Nem található"));
    }

    @Test
    void invalidFileFallsBackToDefaultBoard() throws IOException {
        Path file = tempDir.resolve("bad.txt");
        Files.writeString(file, "size 2 2\nAA\n..\n", StandardCharsets.UTF_8);

        BoardSnapshot snapshot = GameFactory.loadInitialBoard(file, textFiles, messages::add);

        assertEquals(DefaultBoards.standard(), snapshot.board());
        assertTrue(messages.get(0).contains("Hibás pályafájl"));
    }

    @Test
    void validFileIsLoaded() throws IOException {
        Path file = tempDir.resolve("ok.txt");
        Files.writeString(file, "size 1 4\nexit A RIGHT\nexit B LEFT\nturn AI\nAABB\n", StandardCharsets.UTF_8);

        BoardSnapshot snapshot = GameFactory.loadInitialBoard(file, textFiles, messages::add);

        assertEquals(1, snapshot.board().rows());
        assertEquals(PlayerType.AI, snapshot.turn());
        assertTrue(messages.get(0).contains("Pálya betöltve"));
    }

    @Test
    void createBuildsPlayableGame() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ConsoleUi ui = new ConsoleUi(new ByteArrayInputStream("Bob\nquit\n".getBytes(Charset.defaultCharset())),
                new PrintStream(out, true, Charset.defaultCharset()));

        Game game = GameFactory.create(ui, tempDir.resolve("none.txt"), board -> Optional.empty(),
                mock(PlayerRepository.class));
        game.start();

        assertNotNull(game.state());
        assertEquals(DefaultBoards.standard(), game.state().board());
    }
}
