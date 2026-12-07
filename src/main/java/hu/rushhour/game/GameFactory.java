package hu.rushhour.game;

import hu.rushhour.cli.ConsoleUi;
import hu.rushhour.logic.AiPlayer;
import hu.rushhour.logic.DefaultBoards;
import hu.rushhour.logic.Rules;
import hu.rushhour.model.BoardSnapshot;
import hu.rushhour.model.PlayerType;
import hu.rushhour.persistence.JsonGameStore;
import hu.rushhour.persistence.PlayerRepository;
import hu.rushhour.persistence.TextBoardFile;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A játék összeállítása: kezdőpálya betöltése (vagy beégetett alapértelmezés) és a komponensek összekötése.
 */
public final class GameFactory {

    private static final Logger LOG = LoggerFactory.getLogger(GameFactory.class);

    private GameFactory() {
    }

    /**
     * Kezdőállás betöltése fájlból. Ha a fájl nem létezik vagy hibás, a beégetett alapértelmezett pálya indul.
     *
     * @param file a pálya fájl
     * @param textFiles pálya fájl kezelő
     * @param warnings figyelmeztetések a felhasználónak
     * @return a kezdőállás
     */
    public static BoardSnapshot loadInitialBoard(Path file, TextBoardFile textFiles, Consumer<String> warnings) {
        if (file != null && Files.isRegularFile(file)) {
            try {
                BoardSnapshot snapshot = textFiles.read(file);
                LOG.info("Pálya betöltve: {}", file);
                warnings.accept("Pálya betöltve: " + file);
                return snapshot;
            } catch (IOException e) {
                LOG.warn("Hibás pályafájl: {}", file, e);
                warnings.accept("Hibás pályafájl (" + e.getMessage() + "), az alapértelmezett pálya indul.");
            }
        } else {
            LOG.info("Nincs pályafájl ({}), alapértelmezett pálya", file);
            warnings.accept("Nem található pályafájl (" + file + "), az alapértelmezett pálya indul.");
        }
        return new BoardSnapshot(DefaultBoards.standard(), PlayerType.HUMAN);
    }

    /**
     * A teljes játék összeállítása.
     *
     * @param ui konzolos felület
     * @param boardFile kezdőpálya fájl
     * @param ai gépi játékos
     * @param players játékos-tároló
     * @return a játék
     */
    public static Game create(ConsoleUi ui, Path boardFile, AiPlayer ai, PlayerRepository players) {
        TextBoardFile textFiles = new TextBoardFile();
        BoardSnapshot initial = loadInitialBoard(boardFile, textFiles, ui::println);
        return new Game(ui, initial, new Rules(), ai, players, textFiles, new JsonGameStore(textFiles));
    }
}
