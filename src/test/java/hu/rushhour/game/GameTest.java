package hu.rushhour.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import hu.rushhour.TestBoards;
import hu.rushhour.cli.ConsoleUi;
import hu.rushhour.logic.AiPlayer;
import hu.rushhour.logic.Rules;
import hu.rushhour.model.Board;
import hu.rushhour.model.BoardSnapshot;
import hu.rushhour.model.Direction;
import hu.rushhour.model.GameState;
import hu.rushhour.model.Move;
import hu.rushhour.model.PlayerScore;
import hu.rushhour.model.PlayerType;
import hu.rushhour.persistence.JsonGameStore;
import hu.rushhour.persistence.PersistenceException;
import hu.rushhour.persistence.PlayerRepository;
import hu.rushhour.persistence.TextBoardFile;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GameTest {

    /*
     *    a b c d e
     * 1  A A . . .   A kijárata: jobb (az út szabad, azonnal kivezethető)
     * 2  . . C . .
     * 3  . . C B B   B kijárata: bal (C blokkolja)
     */
    private static final Board OPEN_FOR_HUMAN = TestBoards.of(
            "size 3 5",
            "exit A RIGHT",
            "exit B LEFT",
            "AA...",
            "..C..",
            "..CBB");

    /*
     *    a b c d e f
     * 1  A A C . . .   A-t C blokkolja
     * 2  . . C . . .
     * 3  . . . . B B   B kijárata: bal, szabad úttal
     * 4  D D . . . .
     */
    private static final Board OPEN_FOR_AI = TestBoards.of(
            "size 4 6",
            "exit A RIGHT",
            "exit B LEFT",
            "AAC...",
            "..C...",
            "....BB",
            "DD....");

    private final Rules rules = new Rules();
    private final TextBoardFile textFiles = new TextBoardFile();
    private PlayerRepository players;
    private ByteArrayOutputStream output;

    @TempDir
    Path tempDir;

    @BeforeEach
    void setUp() {
        players = mock(PlayerRepository.class);
        output = new ByteArrayOutputStream();
    }

    @Test
    void humanWinsByDrivingHeroOut() {
        Game game = game(OPEN_FOR_HUMAN, noMoveAi(), "Bob", "A r 5");

        game.start();

        GameState state = game.state();
        assertEquals(PlayerType.HUMAN, state.winner());
        assertEquals(1, state.moveCount());
        verify(players).ensurePlayer("Bob");
        verify(players).recordWin("Bob");
        verify(players).topPlayers(Game.HIGH_SCORE_LIMIT);
        assertTrue(output().contains("Gratulálok, Bob!"));
    }

    @Test
    void aiWinsWhenItDrivesItsHeroOut() {
        AiPlayer exitingAi = board -> Optional.of(new Move('B', Direction.LEFT, 6));
        Game game = game(OPEN_FOR_AI, exitingAi, "Bob", "D r 1");

        game.start();

        assertEquals(PlayerType.AI, game.state().winner());
        assertEquals(2, game.state().moveCount());
        verify(players).recordWin(Game.AI_NAME);
        verify(players, never()).recordWin("Bob");
        assertTrue(output().contains("A gép lépése: B balra 6"));
        assertTrue(output().contains("Vesztettél"));
    }

    @Test
    void handlesInformationalAndInvalidCommands() {
        when(players.topPlayers(Game.HIGH_SCORE_LIMIT)).thenReturn(List.of(new PlayerScore("Bob", 3)));
        Game game = game(OPEN_FOR_HUMAN, noMoveAi(), "", Game.AI_NAME, "Bob",
                "help", "show", "moves A", "moves Z", "xyz", "A u 1", "A l 1", "highscore", "quit");

        game.start();

        String out = output();
        assertTrue(out.contains("Érvénytelen név"));
        assertTrue(out.contains("Parancsok:"));
        assertTrue(out.contains("Lehetséges lépések: A jobbra 1"));
        assertTrue(out.contains("Z járműnek nincs szabályos lépése"));
        assertTrue(out.contains("Ismeretlen parancs"));
        assertTrue(out.contains("Szabálytalan lépés: A(z) A jármű csak vízszintesen mozoghat."));
        assertTrue(out.contains("nem léphet le"));
        assertTrue(out.contains("Bob") && out.contains("3"));
        assertTrue(out.contains("Viszlát!"));
        assertFalse(game.state().isOver());
        assertEquals(0, game.state().moveCount());
        verify(players, never()).recordWin("Bob");
    }

    @Test
    void endOfInputWhileAskingNameEndsGame() {
        Game game = game(OPEN_FOR_HUMAN, noMoveAi());

        game.start();

        assertNull(game.state());
        assertTrue(output().contains("Nincs bemenet"));
    }

    @Test
    void endOfInputDuringPlayQuits() {
        Game game = game(OPEN_FOR_HUMAN, noMoveAi(), "Bob");

        game.start();

        assertFalse(game.state().isOver());
        assertTrue(output().contains("Viszlát!"));
    }

    @Test
    void aiPassesWhenItHasNoMove() {
        Game game = game(OPEN_FOR_AI, noMoveAi(), "Bob", "D r 1", "quit");

        game.start();

        assertTrue(output().contains("A gépnek nincs szabályos lépése"));
        assertEquals(PlayerType.HUMAN, game.state().currentPlayer());
        assertEquals(1, game.state().moveCount());
    }

    @Test
    void aiPassesWhenItChoosesIllegalMove() {
        AiPlayer brokenAi = board -> Optional.of(new Move('D', Direction.UP, 1));
        Game game = game(OPEN_FOR_AI, brokenAi, "Bob", "D r 1", "quit");

        game.start();

        assertTrue(output().contains("A gép szabálytalan lépést választott"));
        assertEquals(PlayerType.HUMAN, game.state().currentPlayer());
    }

    @Test
    void humanPassesWhenNoLegalMoveThenAiWins() {
        Board blocked = TestBoards.of(
                "size 2 4",
                "exit A RIGHT",
                "exit B LEFT",
                "AACC",
                "BBDD");
        AiPlayer firstLegal = board -> rules.legalMoves(board, PlayerType.AI).stream().findFirst();
        Game game = game(blocked, firstLegal, "Bob");

        game.start();

        assertTrue(output().contains("Nincs szabályos lépésed, passzolsz."));
        assertEquals(PlayerType.AI, game.state().winner());
        verify(players).recordWin(Game.AI_NAME);
    }

    @Test
    void aiStartsWhenSnapshotSaysSo() {
        AiPlayer exitingAi = board -> Optional.of(new Move('B', Direction.LEFT, 6));
        Game game = new Game(ui("Bob"), new BoardSnapshot(OPEN_FOR_AI, PlayerType.AI), rules, exitingAi, players,
                textFiles, new JsonGameStore(textFiles));

        game.start();

        assertEquals(PlayerType.AI, game.state().winner());
        assertEquals(1, game.state().moveCount());
    }

    @Test
    void saveLoadExportAndImport() throws Exception {
        Path save = tempDir.resolve("save.json");
        Path export = tempDir.resolve("export.txt");
        AiPlayer neutralAi = board -> Optional.of(new Move('C', Direction.DOWN, 1));
        Game game = game(OPEN_FOR_AI, neutralAi, "Bob",
                "save " + save,
                "D r 1",
                "export " + export,
                "load " + save,
                "import " + export,
                "load " + tempDir.resolve("missing.json"),
                "import " + tempDir.resolve("missing.txt"),
                "export " + tempDir,
                "save " + tempDir,
                "quit");

        game.start();

        String out = output();
        assertTrue(out.contains("Játékállás elmentve"), out);
        assertTrue(out.contains("Aktuális állás kiírva"), out);
        assertTrue(out.contains("Játékállás betöltve"), out);
        assertTrue(out.contains("Pálya betöltve"), out);
        assertTrue(out.contains("Betöltés sikertelen"), out);
        assertTrue(out.contains("Pálya betöltése sikertelen"), out);
        assertTrue(out.contains("Kiírás sikertelen"), out);
        assertTrue(out.contains("Mentés sikertelen"), out);
        assertTrue(Files.exists(save));

        // Az exportált állás: D jobbra 1 (humán), majd C le 1 (gép) után.
        Board expected = rules.apply(rules.apply(OPEN_FOR_AI, new Move('D', Direction.RIGHT, 1), PlayerType.HUMAN)
                .board(), new Move('C', Direction.DOWN, 1), PlayerType.AI).board();
        BoardSnapshot exported = textFiles.read(export);
        assertEquals(expected, exported.board());
        assertEquals(PlayerType.HUMAN, exported.turn());

        // Az import után új játék indul ezzel a táblával.
        assertEquals(expected, game.state().board());
        assertEquals(0, game.state().moveCount());
        verify(players, times(2)).ensurePlayer("Bob");
    }

    @Test
    void databaseErrorsDoNotStopTheGame() {
        doThrow(new PersistenceException("db down", null)).when(players).ensurePlayer("Bob");
        doThrow(new PersistenceException("db down", null)).when(players).recordWin("Bob");
        when(players.topPlayers(Game.HIGH_SCORE_LIMIT)).thenThrow(new PersistenceException("db down", null));
        Game game = game(OPEN_FOR_HUMAN, noMoveAi(), "Bob", "A r 5");

        game.start();

        String out = output();
        assertTrue(out.contains("nem sikerült elérni az adatbázist"));
        assertTrue(out.contains("a győzelmet nem sikerült elmenteni"));
        assertTrue(out.contains("A ranglista nem érhető el"));
        assertEquals(PlayerType.HUMAN, game.state().winner());
    }

    private Game game(Board board, AiPlayer ai, String... lines) {
        return new Game(ui(lines), new BoardSnapshot(board, PlayerType.HUMAN), rules, ai, players, textFiles,
                new JsonGameStore(textFiles));
    }

    private ConsoleUi ui(String... lines) {
        String input = lines.length == 0 ? "" : String.join("\n", lines) + "\n";
        return new ConsoleUi(new ByteArrayInputStream(input.getBytes(Charset.defaultCharset())),
                new PrintStream(output, true, Charset.defaultCharset()));
    }

    private String output() {
        return output.toString(Charset.defaultCharset());
    }

    private static AiPlayer noMoveAi() {
        return board -> Optional.empty();
    }
}
