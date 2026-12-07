package hu.rushhour;

import hu.rushhour.cli.ConsoleUi;
import hu.rushhour.game.GameFactory;
import hu.rushhour.logic.RandomAiPlayer;
import hu.rushhour.logic.Rules;
import hu.rushhour.persistence.JdbcPlayerRepository;
import hu.rushhour.persistence.PersistenceException;
import hu.rushhour.persistence.PlayerRepository;
import java.nio.file.Path;
import java.util.Random;

/**
 * Az alkalmazás belépési pontja.
 *
 * <p>Használat: {@code java -jar rush-hour.jar [palya.txt]}. Ha nincs megadva fájl, a
 * munkakönyvtárbeli {@code board.txt} kerül betöltésre; ha az sem létezik, a beégetett pálya indul.
 * Az adatbázis helye a {@code rushhour.db} rendszertulajdonsággal felülírható.</p>
 */
public final class Main {

    /** Alapértelmezett pályafájl. */
    public static final String DEFAULT_BOARD_FILE = "board.txt";
    /** Alapértelmezett adatbázis URL (beágyazott H2, fájl a munkakönyvtárban). */
    public static final String DEFAULT_DB_URL = "jdbc:h2:./rushhour-db";

    private Main() {
    }

    /**
     * Program indítása.
     *
     * @param args opcionálisan a pályafájl útvonala
     */
    public static void main(String[] args) {
        Path boardFile = Path.of(args.length > 0 ? args[0] : DEFAULT_BOARD_FILE);
        String dbUrl = System.getProperty("rushhour.db", DEFAULT_DB_URL);
        ConsoleUi ui = new ConsoleUi(System.in, System.out);
        PlayerRepository players;
        try {
            players = new JdbcPlayerRepository(dbUrl);
        } catch (PersistenceException e) {
            ui.println("Hiba: " + e.getMessage());
            return;
        }
        GameFactory.create(ui, boardFile, new RandomAiPlayer(new Rules(), new Random()), players).start();
    }
}
