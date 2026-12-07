package hu.rushhour.game;

import hu.rushhour.cli.BoardRenderer;
import hu.rushhour.cli.Command;
import hu.rushhour.cli.CommandParser;
import hu.rushhour.cli.ConsoleUi;
import hu.rushhour.logic.AiPlayer;
import hu.rushhour.logic.InvalidMoveException;
import hu.rushhour.logic.MoveResult;
import hu.rushhour.logic.Rules;
import hu.rushhour.model.BoardSnapshot;
import hu.rushhour.model.GameState;
import hu.rushhour.model.Move;
import hu.rushhour.model.PlayerScore;
import hu.rushhour.model.PlayerType;
import hu.rushhour.persistence.JsonGameStore;
import hu.rushhour.persistence.PersistenceException;
import hu.rushhour.persistence.PlayerRepository;
import hu.rushhour.persistence.TextBoardFile;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A játékmenet vezérlése: név bekérése, körök váltakozása, parancsok végrehajtása,
 * győzelem kezelése és a high score tábla megjelenítése.
 */
public final class Game {

    /** A gépi játékos neve a ranglistán. */
    public static final String AI_NAME = "Számítógép";
    /** A ranglistán megjelenített sorok száma. */
    public static final int HIGH_SCORE_LIMIT = 10;

    private static final Logger LOG = LoggerFactory.getLogger(Game.class);

    private final ConsoleUi ui;
    private final BoardSnapshot initial;
    private final Rules rules;
    private final AiPlayer ai;
    private final PlayerRepository players;
    private final TextBoardFile textFiles;
    private final JsonGameStore jsonStore;
    private final CommandParser parser = new CommandParser();
    private final BoardRenderer renderer = new BoardRenderer();

    private GameState state;
    private boolean quit;

    /**
     * Új játék.
     *
     * @param ui konzolos felület
     * @param initial kezdőállás
     * @param rules szabályok
     * @param ai gépi játékos
     * @param players játékos-tároló (ranglista)
     * @param textFiles pálya szövegfájl kezelő
     * @param jsonStore JSON mentés kezelő
     */
    public Game(ConsoleUi ui, BoardSnapshot initial, Rules rules, AiPlayer ai, PlayerRepository players,
                TextBoardFile textFiles, JsonGameStore jsonStore) {
        this.ui = Objects.requireNonNull(ui, "ui");
        this.initial = Objects.requireNonNull(initial, "initial");
        this.rules = Objects.requireNonNull(rules, "rules");
        this.ai = Objects.requireNonNull(ai, "ai");
        this.players = Objects.requireNonNull(players, "players");
        this.textFiles = Objects.requireNonNull(textFiles, "textFiles");
        this.jsonStore = Objects.requireNonNull(jsonStore, "jsonStore");
    }

    /**
     * A játék indítása; a metódus a játék végéig (győzelem vagy kilépés) fut.
     */
    public void start() {
        ui.println("=== Rush Hour NxM ===");
        Optional<String> name = askName();
        if (name.isEmpty()) {
            ui.println("Nincs bemenet, kilépés.");
            return;
        }
        registerPlayer(name.get());
        state = new GameState(initial.board(), initial.turn(), name.get(), 0, null);
        LOG.info("Új játék indult, játékos: {}", name.get());
        ui.println("Szia, " + name.get() + "! A te céljárműved az A, a gépé a B. Súgó: help");
        show();

        while (!quit && !state.isOver()) {
            if (state.currentPlayer() == PlayerType.HUMAN) {
                humanTurn();
            } else {
                aiTurn();
            }
        }
        if (state.isOver()) {
            finish();
        } else {
            ui.println("Viszlát!");
        }
    }

    /**
     * Az aktuális játékállás (a {@link #start()} előtt {@code null}).
     *
     * @return játékállás
     */
    public GameState state() {
        return state;
    }

    private Optional<String> askName() {
        while (true) {
            Optional<String> line = ui.readLine("Add meg a neved: ");
            if (line.isEmpty()) {
                return Optional.empty();
            }
            String name = line.get().strip();
            if (!name.isEmpty() && name.length() <= 100 && !name.equalsIgnoreCase(AI_NAME)) {
                return Optional.of(name);
            }
            ui.println("Érvénytelen név (1-100 karakter, nem lehet '" + AI_NAME + "').");
        }
    }

    private void registerPlayer(String name) {
        try {
            players.ensurePlayer(name);
        } catch (PersistenceException e) {
            LOG.error("Adatbázis hiba", e);
            ui.println("Figyelem: nem sikerült elérni az adatbázist (" + e.getMessage() + ").");
        }
    }

    private void humanTurn() {
        if (rules.legalMoves(state.board(), PlayerType.HUMAN).isEmpty()) {
            ui.println("Nincs szabályos lépésed, passzolsz.");
            state = state.passTurn();
            return;
        }
        Optional<String> line = ui.readLine(state.humanName() + " (A) lépése> ");
        if (line.isEmpty()) {
            quit = true;
            return;
        }
        execute(parser.parse(line.get()));
    }

    private void execute(Command command) {
        switch (command) {
            case Command.MoveCommand c -> humanMove(c.move());
            case Command.ListMovesCommand c -> listMoves(c.vehicleId());
            case Command.SaveCommand c -> save(c.file());
            case Command.LoadCommand c -> load(c.file());
            case Command.ExportCommand c -> export(c.file());
            case Command.ImportCommand c -> importBoard(c.file());
            case Command.HighScoreCommand c -> showHighScores();
            case Command.HelpCommand c -> ui.println(CommandParser.HELP);
            case Command.ShowCommand c -> show();
            case Command.QuitCommand c -> quit = true;
            case Command.InvalidCommand c -> ui.println(c.reason());
        }
    }

    private void humanMove(Move move) {
        try {
            MoveResult result = rules.apply(state.board(), move, PlayerType.HUMAN);
            state = state.afterMove(result.board(), result.heroExited());
            LOG.debug("Humán lépés: {}", move);
            ui.println("Lépésed: " + move);
            if (!state.isOver()) {
                show();
            }
        } catch (InvalidMoveException e) {
            ui.println("Szabálytalan lépés: " + e.getMessage());
        }
    }

    private void aiTurn() {
        Optional<Move> move = ai.chooseMove(state.board());
        if (move.isEmpty()) {
            ui.println("A gépnek nincs szabályos lépése, passzol.");
            state = state.passTurn();
            return;
        }
        try {
            MoveResult result = rules.apply(state.board(), move.get(), PlayerType.AI);
            state = state.afterMove(result.board(), result.heroExited());
            ui.println("A gép lépése: " + move.get());
            if (!state.isOver()) {
                show();
            }
        } catch (InvalidMoveException e) {
            LOG.error("A gépi játékos szabálytalan lépést választott: {}", move.get(), e);
            ui.println("A gép szabálytalan lépést választott, passzol.");
            state = state.passTurn();
        }
    }

    private void listMoves(char vehicleId) {
        List<Move> moves = rules.legalMoves(state.board(), vehicleId, PlayerType.HUMAN);
        if (moves.isEmpty()) {
            ui.println("A(z) " + vehicleId + " járműnek nincs szabályos lépése (vagy nincs ilyen jármű).");
        } else {
            ui.println("Lehetséges lépések: "
                    + moves.stream().map(Move::toString).collect(Collectors.joining(", ")));
        }
    }

    private void save(Path file) {
        try {
            jsonStore.save(file, state);
            ui.println("Játékállás elmentve: " + file);
        } catch (IOException e) {
            ui.println("Mentés sikertelen: " + e.getMessage());
        }
    }

    private void load(Path file) {
        try {
            state = jsonStore.load(file);
            registerPlayer(state.humanName());
            ui.println("Játékállás betöltve: " + file + " (játékos: " + state.humanName() + ")");
            show();
        } catch (IOException e) {
            ui.println("Betöltés sikertelen: " + e.getMessage());
        }
    }

    private void export(Path file) {
        try {
            textFiles.write(file, new BoardSnapshot(state.board(), state.currentPlayer()));
            ui.println("Aktuális állás kiírva: " + file);
        } catch (IOException e) {
            ui.println("Kiírás sikertelen: " + e.getMessage());
        }
    }

    private void importBoard(Path file) {
        try {
            BoardSnapshot snapshot = textFiles.read(file);
            state = new GameState(snapshot.board(), snapshot.turn(), state.humanName(), 0, null);
            ui.println("Pálya betöltve: " + file);
            show();
        } catch (IOException e) {
            ui.println("Pálya betöltése sikertelen: " + e.getMessage());
        }
    }

    private void show() {
        ui.println(renderer.render(state.board()));
    }

    private void finish() {
        boolean humanWon = state.winner() == PlayerType.HUMAN;
        String winnerName = humanWon ? state.humanName() : AI_NAME;
        ui.println(renderer.render(state.board()));
        ui.println(humanWon
                ? "Gratulálok, " + winnerName + "! Kivezetted az A járművet, nyertél " + state.moveCount()
                        + " lépés után."
                : "A gép kivezette a B járművet. Vesztettél!");
        try {
            players.recordWin(winnerName);
        } catch (PersistenceException e) {
            LOG.error("Nem sikerült rögzíteni a győzelmet", e);
            ui.println("Figyelem: a győzelmet nem sikerült elmenteni.");
        }
        showHighScores();
    }

    private void showHighScores() {
        try {
            List<PlayerScore> top = players.topPlayers(HIGH_SCORE_LIMIT);
            ui.println(HighScoreFormatter.format(top));
        } catch (PersistenceException e) {
            ui.println("A ranglista nem érhető el: " + e.getMessage());
        }
    }
}
