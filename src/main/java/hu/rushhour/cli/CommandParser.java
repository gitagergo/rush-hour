package hu.rushhour.cli;

import hu.rushhour.model.Direction;
import hu.rushhour.model.Move;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

/**
 * Parancssori bemenet értelmezése.
 *
 * <p>Lépés formátuma: {@code <jármű> <irány> [lépésszám]}, pl. {@code A r 2}, {@code C le},
 * vagy {@code move A right 2}. Irányok: {@code u/up/fel}, {@code d/down/le},
 * {@code l/left/bal}, {@code r/right/jobb}. A lépésszám alapértéke 1.</p>
 */
public final class CommandParser {

    /** A súgó szövege. */
    public static final String HELP = String.join(System.lineSeparator(),
            "Parancsok:",
            "  <jármű> <irány> [lépés]   csúsztatás, pl. 'A r 2', 'C le', 'G fel 1'",
            "                            irányok: u/fel, d/le, l/bal, r/jobb (angolul is: up/down/left/right)",
            "  moves <jármű>             a jármű lehetséges lépései",
            "  show                      tábla kirajzolása",
            "  save <fájl.json>          játékállás mentése (később folytatható)",
            "  load <fájl.json>          mentett játékállás betöltése",
            "  export <fájl.txt>         aktuális állás kiírása szövegfájlba (pálya formátum)",
            "  import <fájl.txt>         pálya betöltése szövegfájlból (új játék)",
            "  highscore                 ranglista",
            "  help                      ez a súgó",
            "  quit                      kilépés");

    /**
     * Egy sor értelmezése.
     *
     * @param line a beolvasott sor
     * @return az értelmezett parancs (hibás bemenetre {@link Command.InvalidCommand})
     */
    public Command parse(String line) {
        if (line == null || line.isBlank()) {
            return new Command.InvalidCommand("Üres parancs. Írd be: help");
        }
        String[] tokens = line.trim().split("\\s+");
        String keyword = tokens[0].toLowerCase(Locale.ROOT);
        return switch (keyword) {
            case "help", "h", "?", "sugo", "súgó" -> new Command.HelpCommand();
            case "show", "board", "tabla", "tábla" -> new Command.ShowCommand();
            case "quit", "exit", "q", "kilep", "kilép" -> new Command.QuitCommand();
            case "highscore", "hs", "top", "ranglista" -> new Command.HighScoreCommand();
            case "save", "mentes", "mentés" -> withFile(tokens, Command.SaveCommand::new);
            case "load", "betolt", "betölt" -> withFile(tokens, Command.LoadCommand::new);
            case "export", "kiir", "kiír" -> withFile(tokens, Command.ExportCommand::new);
            case "import", "beolvas" -> withFile(tokens, Command.ImportCommand::new);
            case "moves", "lepesek", "lépések" -> parseListMoves(tokens);
            case "move", "lep", "lép" -> parseMove(Arrays.copyOfRange(tokens, 1, tokens.length));
            default -> parseMove(tokens);
        };
    }

    private static Command withFile(String[] tokens, Function<Path, Command> factory) {
        if (tokens.length < 2) {
            return new Command.InvalidCommand("Add meg a fájl nevét is, pl.: " + tokens[0] + " mentes.json");
        }
        String fileName = String.join(" ", Arrays.copyOfRange(tokens, 1, tokens.length));
        return factory.apply(Path.of(fileName));
    }

    private static Command parseListMoves(String[] tokens) {
        if (tokens.length != 2) {
            return new Command.InvalidCommand("Használat: moves <jármű>");
        }
        return vehicleId(tokens[1])
                .<Command>map(Command.ListMovesCommand::new)
                .orElseGet(() -> new Command.InvalidCommand("Érvénytelen jármű azonosító: " + tokens[1]));
    }

    private static Command parseMove(String[] tokens) {
        if (tokens.length < 2 || tokens.length > 3) {
            return new Command.InvalidCommand("Ismeretlen parancs. Lépés: <jármű> <irány> [lépés], súgó: help");
        }
        Optional<Character> id = vehicleId(tokens[0]);
        if (id.isEmpty()) {
            return new Command.InvalidCommand("Érvénytelen jármű azonosító: " + tokens[0]);
        }
        Optional<Direction> direction = Direction.parse(tokens[1]);
        if (direction.isEmpty()) {
            return new Command.InvalidCommand("Ismeretlen irány: " + tokens[1] + " (u/d/l/r vagy fel/le/bal/jobb)");
        }
        int steps = 1;
        if (tokens.length == 3) {
            try {
                steps = Integer.parseInt(tokens[2]);
            } catch (NumberFormatException e) {
                return new Command.InvalidCommand("A lépésszám egész szám kell legyen: " + tokens[2]);
            }
            if (steps < 1) {
                return new Command.InvalidCommand("A lépésszám legalább 1 kell legyen.");
            }
        }
        return new Command.MoveCommand(new Move(id.get(), direction.get(), steps));
    }

    private static Optional<Character> vehicleId(String token) {
        if (token.length() == 1 && Character.isLetter(token.charAt(0))) {
            return Optional.of(Character.toUpperCase(token.charAt(0)));
        }
        return Optional.empty();
    }
}
