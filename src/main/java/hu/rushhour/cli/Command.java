package hu.rushhour.cli;

import hu.rushhour.model.Move;
import java.nio.file.Path;
import java.util.Objects;

/**
 * A felhasználótól érkező, értelmezett parancsok.
 */
public sealed interface Command {

    /**
     * Csúsztatás.
     *
     * @param move a lépés
     */
    record MoveCommand(Move move) implements Command {
        /** Ellenőrzés. */
        public MoveCommand {
            Objects.requireNonNull(move, "move");
        }
    }

    /**
     * Egy jármű lehetséges lépéseinek listázása.
     *
     * @param vehicleId jármű azonosító
     */
    record ListMovesCommand(char vehicleId) implements Command {
    }

    /**
     * Folyamatban lévő játék mentése JSON fájlba.
     *
     * @param file cél fájl
     */
    record SaveCommand(Path file) implements Command {
        /** Ellenőrzés. */
        public SaveCommand {
            Objects.requireNonNull(file, "file");
        }
    }

    /**
     * Elmentett játék visszatöltése JSON fájlból.
     *
     * @param file forrás fájl
     */
    record LoadCommand(Path file) implements Command {
        /** Ellenőrzés. */
        public LoadCommand {
            Objects.requireNonNull(file, "file");
        }
    }

    /**
     * Aktuális állás kiírása szövegfájlba (pálya formátum).
     *
     * @param file cél fájl
     */
    record ExportCommand(Path file) implements Command {
        /** Ellenőrzés. */
        public ExportCommand {
            Objects.requireNonNull(file, "file");
        }
    }

    /**
     * Pálya betöltése szövegfájlból.
     *
     * @param file forrás fájl
     */
    record ImportCommand(Path file) implements Command {
        /** Ellenőrzés. */
        public ImportCommand {
            Objects.requireNonNull(file, "file");
        }
    }

    /** High score tábla megjelenítése. */
    record HighScoreCommand() implements Command {
    }

    /** Súgó. */
    record HelpCommand() implements Command {
    }

    /** Tábla újrarajzolása. */
    record ShowCommand() implements Command {
    }

    /** Kilépés. */
    record QuitCommand() implements Command {
    }

    /**
     * Értelmezhetetlen bemenet.
     *
     * @param reason a hiba oka
     */
    record InvalidCommand(String reason) implements Command {
    }
}
