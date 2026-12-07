package hu.rushhour.persistence;

import com.fasterxml.jackson.core.JacksonException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import hu.rushhour.model.Board;
import hu.rushhour.model.BoardSnapshot;
import hu.rushhour.model.GameState;
import hu.rushhour.model.PlayerType;
import hu.rushhour.persistence.dto.SavedGame;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Folyamatban lévő játék mentése JSON fájlba és visszatöltése.
 */
public final class JsonGameStore {

    private final ObjectMapper mapper;
    private final TextBoardFile boardFormat;

    /**
     * Új JSON tároló.
     *
     * @param boardFormat a rács szöveges formátumáért felelős osztály
     */
    public JsonGameStore(TextBoardFile boardFormat) {
        this.boardFormat = Objects.requireNonNull(boardFormat, "boardFormat");
        this.mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    }

    /**
     * Játékállás mentése.
     *
     * @param file cél fájl
     * @param state játékállás
     * @throws IOException írási hiba esetén
     */
    public void save(Path file, GameState state) throws IOException {
        if (state.isOver()) {
            throw new IOException("Befejezett játék nem menthető.");
        }
        Board board = state.board();
        Map<String, String> exits = new LinkedHashMap<>();
        board.exits().forEach((id, side) -> exits.put(String.valueOf(id), side.name()));
        SavedGame dto = new SavedGame(SavedGame.CURRENT_VERSION, state.humanName(), state.currentPlayer().name(),
                state.moveCount(), board.rows(), board.cols(), exits, boardFormat.gridLines(board));
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        mapper.writeValue(file.toFile(), dto);
    }

    /**
     * Játékállás betöltése.
     *
     * @param file forrás fájl
     * @return a betöltött játékállás
     * @throws IOException olvasási vagy formátum hiba esetén
     */
    public GameState load(Path file) throws IOException {
        SavedGame dto;
        try {
            dto = mapper.readValue(file.toFile(), SavedGame.class);
        } catch (JacksonException e) {
            throw new BoardFormatException("Hibás JSON mentés: " + e.getOriginalMessage(), e);
        }
        if (dto.formatVersion() != SavedGame.CURRENT_VERSION) {
            throw new BoardFormatException("Nem támogatott mentés verzió: " + dto.formatVersion());
        }
        if (dto.humanName() == null || dto.humanName().isBlank()) {
            throw new BoardFormatException("A mentésből hiányzik a játékos neve.");
        }
        if (dto.grid() == null || dto.exits() == null || dto.currentPlayer() == null) {
            throw new BoardFormatException("Hiányos mentés: grid, exits és currentPlayer kötelező.");
        }
        List<String> lines = new ArrayList<>();
        lines.add("size " + dto.rows() + " " + dto.cols());
        dto.exits().forEach((id, side) -> lines.add("exit " + id + " " + side));
        lines.add("turn " + dto.currentPlayer());
        lines.addAll(dto.grid());
        BoardSnapshot snapshot = boardFormat.parse(lines);
        if (dto.moveCount() < 0) {
            throw new BoardFormatException("A lépésszám nem lehet negatív.");
        }
        PlayerType turn = snapshot.turn();
        return new GameState(snapshot.board(), turn, dto.humanName(), dto.moveCount(), null);
    }
}
